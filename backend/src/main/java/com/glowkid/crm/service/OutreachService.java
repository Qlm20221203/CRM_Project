package com.glowkid.crm.service;

import com.glowkid.crm.channel.ChannelGateway;
import com.glowkid.crm.channel.SendRequest;
import com.glowkid.crm.channel.SendResult;
import com.glowkid.crm.common.BizException;
import com.glowkid.crm.common.UserContext;
import org.springframework.context.annotation.Lazy;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 找客、会话入库、自动联系回写和线索状态机。
 */
@Service
public class OutreachService {
    private final JdbcTemplate jdbc;
    private final ChannelGateway gateway;
    private final DevService devService;
    private final DataScopeService dataScope;

    public OutreachService(JdbcTemplate jdbc, ChannelGateway gateway, @Lazy DevService devService, DataScopeService dataScope) {
        this.jdbc = jdbc;
        this.gateway = gateway;
        this.devService = devService;
        this.dataScope = dataScope;
    }

    public Map<String, Object> runFinder(Map<String, Object> body) {
        String keyword = str(body.get("keyword"));
        String channel = defaultStr(body.get("channel"), "FACEBOOK");
        if (keyword.isBlank()) {
            throw new BizException("请填写找客关键词");
        }
        if ("WHATSAPP".equals(channel)) {
            // WhatsApp 官方接口不能搜索陌生号码，模拟结果按会话线索入库。
        }
        List<Map<String, Object>> found = gateway.findLeads(channel, keyword);
        int created = 0;
        for (Map<String, Object> item : found) {
            try {
                Long leadId = devService.createLead(item);
                created++;
                ensureConversation(leadId, null, channel);
            } catch (BizException ignored) {
            }
        }
        Long jobId = IdGenerator.nextId();
        jdbc.update("INSERT INTO dev_finder_job(id, keyword, channel, status, result_count, owner_id) VALUES (?,?,?,'DONE',?,?)",
                jobId, keyword, channel, created, UserContext.userId());
        Map<String, Object> data = new HashMap<>();
        data.put("jobId", jobId);
        data.put("created", created);
        data.put("mode", gateway.currentMode());
        return data;
    }

    public List<Map<String, Object>> listJobs() {
        return jdbc.queryForList("SELECT * FROM dev_finder_job ORDER BY created_at DESC LIMIT 20");
    }

    public List<Map<String, Object>> listMessages(Long leadId) {
        return jdbc.queryForList(
                "SELECT m.* FROM dev_message m JOIN dev_conversation c ON m.conversation_id=c.id WHERE c.lead_id=? ORDER BY m.created_at",
                leadId);
    }

    public void recordOutbound(Long customerId, String channel, String content, SendResult result) {
        Long leadId = findLeadIdByCustomer(customerId);
        Long conversationId = ensureConversation(leadId, customerId, channel);
        jdbc.update("INSERT INTO dev_message(id, conversation_id, direction, content, send_status) VALUES (?,?, 'OUT', ?, ?)",
                IdGenerator.nextId(), conversationId, content, result.isSuccess() ? "SENT" : "FAILED");
        jdbc.update("UPDATE dev_conversation SET last_message_at=? WHERE id=?", LocalDateTime.now(), conversationId);
        if (leadId != null) {
            bumpLeadAfterOutbound(leadId);
        }
    }

    public Map<String, Object> ingestInbound(String channel, Map<String, Object> body) {
        String company = defaultStr(body.get("company"), defaultStr(body.get("from"), "未知客户"));
        String content = defaultStr(body.get("content"), "客户发来一条消息");
        Long leadId = findLead(channel, body);
        if (leadId == null) {
            Map<String, Object> lead = new HashMap<>();
            lead.put("company", company);
            lead.put("channel", channel);
            lead.put("contactName", body.get("contactName"));
            lead.put("country", body.get("country"));
            lead.put("email", body.get("email"));
            lead.put("whatsapp", body.get("whatsapp"));
            lead.put("rawContent", content);
            leadId = devService.createLead(lead);
        }
        List<Map<String, Object>> leadRows = jdbc.queryForList("SELECT customer_id FROM dev_lead WHERE id=?", leadId);
        Long customerId = leadRows.isEmpty() || leadRows.get(0).get("customer_id") == null
                ? null : ((Number) leadRows.get(0).get("customer_id")).longValue();
        Long conversationId = ensureConversation(leadId, customerId, channel);
        jdbc.update("INSERT INTO dev_message(id, conversation_id, direction, content, send_status) VALUES (?,?, 'IN', ?, 'RECEIVED')",
                IdGenerator.nextId(), conversationId, content);
        jdbc.update("UPDATE dev_conversation SET last_message_at=?, unread_count=unread_count+1 WHERE id=?", LocalDateTime.now(), conversationId);
        bumpLeadAfterInbound(leadId, customerId);
        Map<String, Object> data = new HashMap<>();
        data.put("leadId", leadId);
        data.put("conversationId", conversationId);
        return data;
    }

    public Map<String, Object> mockInbound(Long leadId, String content) {
        Map<String, Object> lead = jdbc.queryForMap("SELECT * FROM dev_lead WHERE id=?", leadId);
        Map<String, Object> body = new HashMap<>();
        body.put("company", lead.get("company"));
        body.put("contactName", lead.get("contact_name"));
        body.put("email", lead.get("email"));
        body.put("whatsapp", lead.get("whatsapp"));
        body.put("content", content == null || content.isBlank() ? "We are interested, please send catalog." : content);
        return ingestInbound(String.valueOf(lead.get("channel")), body);
    }

    public void markInvalidByEmail(String email) {
        if (email == null || email.isBlank()) {
            return;
        }
        jdbc.update("UPDATE dev_lead SET status='INVALID' WHERE email=?", email);
        jdbc.update("UPDATE dev_outreach_task t JOIN crm_customer c ON t.customer_id=c.id SET t.status='STOPPED' WHERE c.email=? AND t.status='PENDING'", email);
    }

    public void saveChannelConfig(Map<String, Object> body) {
        if (!dataScope.isAdmin()) {
            throw new BizException("只有管理员可以保存渠道配置");
        }
        String channel = defaultStr(body.get("channel"), "FACEBOOK");
        jdbc.update("UPDATE dev_channel_account SET account_name=?, access_token_encrypted=?, smtp_host=?, smtp_port=?, page_id=?, phone_number_id=?, webhook_secret=? WHERE channel=?",
                str(body.get("accountName")), str(body.get("accessToken")), str(body.get("smtpHost")),
                body.get("smtpPort"), str(body.get("pageId")), str(body.get("phoneNumberId")), str(body.get("webhookSecret")), channel);
    }

    public void assertWebhookAllowed(String channel, String providedSecret) {
        if (!"OFFICIAL_API".equals(gateway.currentMode())) {
            return;
        }
        String expected = gateway.webhookSecret(channel);
        if (expected == null || expected.isBlank()) {
            return;
        }
        if (providedSecret == null || !expected.equals(providedSecret)) {
            throw new BizException("Webhook 校验失败");
        }
    }

    public Map<String, Object> channelRuntime() {
        Map<String, Object> data = new HashMap<>();
        data.put("mode", gateway.currentMode());
        data.put("autoSocial", gateway.autoSocialEnabled());
        data.put("mock", !"OFFICIAL_API".equals(gateway.currentMode()) || gateway.adapter("FACEBOOK").mock());
        return data;
    }

    public SendResult sendNow(String channel, String to, String content, boolean template) {
        SendRequest request = new SendRequest();
        request.setTo(to);
        request.setContent(content);
        request.setTemplate(template);
        return gateway.send(channel, request);
    }

    private void bumpLeadAfterOutbound(Long leadId) {
        String status = jdbc.queryForObject("SELECT status FROM dev_lead WHERE id=?", String.class, leadId);
        if (status == null || List.of("NEW", "ANALYZED", "ASSIGNED", "ENROLLED", "CONVERTED").contains(status)) {
            jdbc.update("UPDATE dev_lead SET status='CONTACTED' WHERE id=?", leadId);
        } else if ("REPLIED".equals(status) || "CONTACTED".equals(status)) {
            jdbc.update("UPDATE dev_lead SET status='IN_TALK' WHERE id=?", leadId);
        }
    }

    private void bumpLeadAfterInbound(Long leadId, Long customerId) {
        String status = jdbc.queryForObject("SELECT status FROM dev_lead WHERE id=?", String.class, leadId);
        if ("REPLIED".equals(status) || "IN_TALK".equals(status)) {
            jdbc.update("UPDATE dev_lead SET status='IN_TALK' WHERE id=?", leadId);
        } else {
            jdbc.update("UPDATE dev_lead SET status='REPLIED' WHERE id=?", leadId);
        }
        if (customerId != null) {
            jdbc.update("UPDATE dev_outreach_task SET status='STOPPED' WHERE customer_id=? AND status='PENDING'", customerId);
            jdbc.update("INSERT INTO sys_notice(id, user_id, title, content) VALUES (?,?,?,?)",
                    IdGenerator.nextId(), UserContext.userId() == null ? 1L : UserContext.userId(), "客户已回复", "线索状态已更新，请人工跟进");
        }
    }

    private Long ensureConversation(Long leadId, Long customerId, String channel) {
        List<Map<String, Object>> list;
        if (leadId != null) {
            list = jdbc.queryForList("SELECT id FROM dev_conversation WHERE lead_id=? AND channel=? LIMIT 1", leadId, channel);
        } else {
            list = jdbc.queryForList("SELECT id FROM dev_conversation WHERE customer_id=? AND channel=? LIMIT 1", customerId, channel);
        }
        if (!list.isEmpty()) {
            return ((Number) list.get(0).get("id")).longValue();
        }
        Long id = IdGenerator.nextId();
        jdbc.update("INSERT INTO dev_conversation(id, lead_id, customer_id, channel, last_message_at, unread_count) VALUES (?,?,?,?,?,0)",
                id, leadId, customerId, channel, LocalDateTime.now());
        return id;
    }

    private Long findLeadIdByCustomer(Long customerId) {
        List<Map<String, Object>> list = jdbc.queryForList("SELECT id FROM dev_lead WHERE customer_id=? ORDER BY captured_at DESC LIMIT 1", customerId);
        return list.isEmpty() ? null : ((Number) list.get(0).get("id")).longValue();
    }

    private Long findLead(String channel, Map<String, Object> body) {
        String email = str(body.get("email"));
        String whatsapp = str(body.get("whatsapp"));
        String company = str(body.get("company"));
        List<Map<String, Object>> list;
        if (!email.isBlank()) {
            list = jdbc.queryForList("SELECT id FROM dev_lead WHERE email=? LIMIT 1", email);
        } else if (!whatsapp.isBlank()) {
            list = jdbc.queryForList("SELECT id FROM dev_lead WHERE whatsapp=? LIMIT 1", whatsapp);
        } else {
            list = jdbc.queryForList("SELECT id FROM dev_lead WHERE company=? AND channel=? LIMIT 1", company, channel);
        }
        return list.isEmpty() ? null : ((Number) list.get(0).get("id")).longValue();
    }

    private String str(Object v) { return v == null ? "" : String.valueOf(v); }
    private String defaultStr(Object v, String d) { String s = str(v); return s.isBlank() ? d : s; }
}
