package com.glowkid.crm.service;

import com.glowkid.crm.channel.ChannelGateway;
import com.glowkid.crm.channel.SendResult;
import com.glowkid.crm.common.BizException;
import com.glowkid.crm.common.UserContext;
import org.springframework.context.annotation.Lazy;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

/**
 * P2-P4：线索、模拟画像、模拟邮件、自动化序列和效果看板。
 */
@Service
public class DevService {
    private final JdbcTemplate jdbc;
    private final DataScopeService dataScope;
    private final AuditService auditService;
    private final CrmService crmService;
    private final ChannelGateway channelGateway;
    private final OutreachService outreachService;

    public DevService(JdbcTemplate jdbc, DataScopeService dataScope, AuditService auditService, CrmService crmService,
                      ChannelGateway channelGateway, @Lazy OutreachService outreachService) {
        this.jdbc = jdbc;
        this.dataScope = dataScope;
        this.auditService = auditService;
        this.crmService = crmService;
        this.channelGateway = channelGateway;
        this.outreachService = outreachService;
    }

    public List<Map<String, Object>> listLeads(String channel, String status) {
        StringBuilder sql = new StringBuilder("SELECT l.*, p.summary, p.score, (SELECT m.content FROM dev_message m JOIN dev_conversation cv ON m.conversation_id=cv.id WHERE cv.lead_id=l.id ORDER BY m.created_at DESC LIMIT 1) last_message FROM dev_lead l LEFT JOIN dev_social_profile p ON p.lead_id = l.id WHERE 1=1 ");
        if (channel != null && !channel.isBlank()) {
            sql.append(" AND l.channel='").append(channel.replace("'", "")).append("'");
        }
        if (status != null && !status.isBlank()) {
            sql.append(" AND l.status='").append(status.replace("'", "")).append("'");
        }
        sql.append(" ORDER BY l.captured_at DESC");
        return jdbc.queryForList(sql.toString());
    }

    public Long createLead(Map<String, Object> body) {
        String company = str(body.get("company"));
        if (company.isBlank()) {
            throw new BizException("公司名称不能为空");
        }
        String hash = md5(company + "|" + str(body.get("email")) + "|" + str(body.get("whatsapp")));
        Integer exists = jdbc.queryForObject("SELECT COUNT(*) FROM dev_lead WHERE dedup_hash=?", Integer.class, hash);
        if (exists != null && exists > 0) {
            throw new BizException("线索已存在，已自动去重");
        }
        Long id = IdGenerator.nextId();
        jdbc.update("INSERT INTO dev_lead(id, channel, company, contact_name, country, email, whatsapp, raw_content, status, owner_id, dedup_hash) VALUES (?,?,?,?,?,?,?,?, 'NEW', ?, ?)",
                id, defaultStr(body.get("channel"), "EMAIL"), company, str(body.get("contactName")), str(body.get("country")),
                str(body.get("email")), str(body.get("whatsapp")), str(body.get("rawContent")), UserContext.userId(), hash);
        return id;
    }

    public int importLeads(MultipartFile file) throws Exception {
        String[] lines = new String(file.getBytes(), StandardCharsets.UTF_8).split("\\r?\\n");
        int count = 0;
        for (int i = 1; i < lines.length; i++) {
            if (lines[i].isBlank()) continue;
            String[] cols = lines[i].split(",", -1);
            Map<String, Object> body = new HashMap<>();
            body.put("company", cols[0]);
            if (cols.length > 1) body.put("channel", cols[1]);
            if (cols.length > 2) body.put("country", cols[2]);
            if (cols.length > 3) body.put("email", cols[3]);
            try {
                createLead(body);
                count++;
            } catch (BizException ignored) {
            }
        }
        return count;
    }

    public Map<String, Object> analyzeLead(Long leadId) {
        Map<String, Object> lead = jdbc.queryForMap("SELECT * FROM dev_lead WHERE id=?", leadId);
        int score = 60 + Math.abs(str(lead.get("company")).hashCode() % 35);
        String summary = str(lead.get("company")) + " 位于 " + str(lead.get("country")) + "，来源渠道 " + str(lead.get("channel"))
                + "。模拟画像：具备采购潜力，建议先邮件触达，社媒仅生成草稿由人工发送。";
        Long profileId = IdGenerator.nextId();
        jdbc.update("INSERT INTO dev_social_profile(id, lead_id, channel, summary, score, recommend_strategy, model_version) VALUES (?,?,?,?,?,?,?)",
                profileId, leadId, lead.get("channel"), summary, score, "邮件自动 + WhatsApp 人工草稿", "MOCK-1.0");
        jdbc.update("INSERT INTO dev_profile_tag(id, profile_id, tag_key, tag_value) VALUES (?,?,?,?)", IdGenerator.nextId(), profileId, "intent", score >= 70 ? "高意向" : "中意向");
        jdbc.update("UPDATE dev_lead SET status='ANALYZED' WHERE id=?", leadId);
        Map<String, Object> data = new HashMap<>();
        data.put("profileId", profileId);
        data.put("score", score);
        data.put("summary", summary);
        return data;
    }

    public void assignLead(Long leadId, Long ownerId) {
        jdbc.update("UPDATE dev_lead SET owner_id=?, status='ASSIGNED' WHERE id=?", ownerId, leadId);
    }

    public Long convertLead(Long leadId) {
        Map<String, Object> lead = jdbc.queryForMap("SELECT * FROM dev_lead WHERE id=?", leadId);
        Map<String, Object> customer = new HashMap<>();
        customer.put("company", lead.get("company"));
        customer.put("country", lead.get("country"));
        customer.put("contactName", lead.get("contact_name"));
        customer.put("email", lead.get("email"));
        customer.put("whatsapp", lead.get("whatsapp"));
        customer.put("sourceChannel", lead.get("channel"));
        customer.put("ownerId", lead.get("owner_id") == null ? UserContext.userId() : lead.get("owner_id"));
        Long customerId = crmService.saveCustomer(customer);
        jdbc.update("UPDATE dev_lead SET customer_id=?, status='CONVERTED' WHERE id=?", customerId, leadId);
        jdbc.update("UPDATE dev_social_profile SET customer_id=? WHERE lead_id=?", customerId, leadId);
        return customerId;
    }

    public Map<String, Object> profile(Long customerId) {
        List<Map<String, Object>> list = jdbc.queryForList("SELECT * FROM dev_social_profile WHERE customer_id=? ORDER BY analyzed_at DESC LIMIT 1", customerId);
        Map<String, Object> data = new HashMap<>();
        data.put("customer", jdbc.queryForMap("SELECT * FROM crm_customer WHERE id=?", customerId));
        if (list.isEmpty()) {
            data.put("profile", Map.of("summary", "尚未分析，请先执行画像分析", "score", 0));
            data.put("tags", List.of());
        } else {
            data.put("profile", list.get(0));
            data.put("tags", jdbc.queryForList("SELECT * FROM dev_profile_tag WHERE profile_id=?", list.get(0).get("id")));
        }
        data.put("timeline", jdbc.queryForList("SELECT * FROM crm_follow_up WHERE customer_id=? ORDER BY created_at DESC", customerId));
        return data;
    }

    public Map<String, Object> analyzeCustomer(Long customerId) {
        Map<String, Object> customer = jdbc.queryForMap("SELECT * FROM crm_customer WHERE id=?", customerId);
        int score = 55 + Math.abs(str(customer.get("company")).hashCode() % 40);
        String summary = customer.get("company") + " 的模拟画像摘要，意向分 " + score + "。当前为大模型本地模拟，不会产生调用费用。";
        Long profileId = IdGenerator.nextId();
        jdbc.update("INSERT INTO dev_social_profile(id, customer_id, channel, summary, score, recommend_strategy, model_version) VALUES (?,?,?,?,?,?,?)",
                profileId, customerId, customer.get("source_channel"), summary, score, "优先邮件，社媒人工发送", "MOCK-1.0");
        jdbc.update("UPDATE crm_customer SET score=? WHERE id=?", score, customerId);
        return profile(customerId);
    }

    public String generateDraft(Long customerId, String channel) {
        Map<String, Object> customer = jdbc.queryForMap("SELECT * FROM crm_customer WHERE id=?", customerId);
        return "Hi " + str(customer.get("contact_name")) + ",\n\nThis is GlowKid sales team. We would like to introduce our products to "
                + customer.get("company") + ". Channel: " + channel + ".\nPlease reply if you are interested.\n\nUnsubscribe: https://localhost/unsubscribe\n";
    }

    public List<Map<String, Object>> listSequences() {
        return jdbc.queryForList("SELECT * FROM dev_sequence ORDER BY created_at DESC");
    }

    public Long createSequence(Map<String, Object> body) {
        Long id = IdGenerator.nextId();
        jdbc.update("INSERT INTO dev_sequence(id, name, target_rule, status, owner_id) VALUES (?,?,CAST(? AS JSON),'ACTIVE',?)",
                id, str(body.get("name")), defaultStr(body.get("targetRule"), "{}"), UserContext.userId());
        String socialMode = channelGateway.autoSocialEnabled() ? "AUTO" : "MANUAL_DRAFT";
        jdbc.update("INSERT INTO dev_sequence_step(id, sequence_id, step_no, offset_days, channel, exec_mode, send_hour) VALUES (?,?,1,0,'EMAIL','AUTO',9)",
                IdGenerator.nextId(), id);
        jdbc.update("INSERT INTO dev_sequence_step(id, sequence_id, step_no, offset_days, channel, exec_mode, send_hour) VALUES (?,?,2,2,'WHATSAPP',?,9)",
                IdGenerator.nextId(), id, socialMode);
        jdbc.update("INSERT INTO dev_sequence_step(id, sequence_id, step_no, offset_days, channel, exec_mode, send_hour) VALUES (?,?,3,5,'EMAIL','AUTO',9)",
                IdGenerator.nextId(), id);
        jdbc.update("INSERT INTO dev_sequence_step(id, sequence_id, step_no, offset_days, channel, exec_mode, send_hour) VALUES (?,?,4,7,'INTERNAL_REMIND','MANUAL_DRAFT',9)",
                IdGenerator.nextId(), id);
        return id;
    }

    public void enroll(Long sequenceId, Long customerId) {
        List<Map<String, Object>> steps = jdbc.queryForList("SELECT * FROM dev_sequence_step WHERE sequence_id=? ORDER BY step_no", sequenceId);
        for (Map<String, Object> step : steps) {
            String key = sequenceId + "-" + step.get("id") + "-" + customerId;
            Integer exists = jdbc.queryForObject("SELECT COUNT(*) FROM dev_outreach_task WHERE idempotent_key=?", Integer.class, key);
            if (exists != null && exists > 0) {
                continue;
            }
            int offset = ((Number) step.get("offset_days")).intValue();
            jdbc.update("INSERT INTO dev_outreach_task(id, sequence_id, step_id, customer_id, channel, exec_mode, content, scheduled_at, status, idempotent_key) VALUES (?,?,?,?,?,?,?, DATE_ADD(NOW(), INTERVAL ? DAY), 'PENDING', ?)",
                    IdGenerator.nextId(), sequenceId, step.get("id"), customerId, step.get("channel"), step.get("exec_mode"),
                    generateDraft(customerId, String.valueOf(step.get("channel"))), offset, key);
        }
        jdbc.update("UPDATE dev_lead SET status='ENROLLED' WHERE customer_id=?", customerId);
        dispatchDueTasks();
    }

    public List<Map<String, Object>> pendingManual() {
        return jdbc.queryForList("SELECT t.*, c.company FROM dev_outreach_task t JOIN crm_customer c ON t.customer_id=c.id WHERE t.exec_mode='MANUAL_DRAFT' AND t.status='PENDING' ORDER BY t.scheduled_at");
    }

    public void markManualSent(Long taskId) {
        jdbc.update("UPDATE dev_outreach_task SET status='MANUAL_SENT' WHERE id=?", taskId);
        Map<String, Object> task = jdbc.queryForMap("SELECT * FROM dev_outreach_task WHERE id=?", taskId);
        jdbc.update("INSERT INTO dev_outreach_log(id, task_id, customer_id, event) VALUES (?,?,?,'SENT')",
                IdGenerator.nextId(), taskId, task.get("customer_id"));
    }

    public void mockReply(Long taskId) {
        Map<String, Object> task = jdbc.queryForMap("SELECT * FROM dev_outreach_task WHERE id=?", taskId);
        jdbc.update("INSERT INTO dev_outreach_log(id, task_id, customer_id, event) VALUES (?,?,?,'REPLIED')",
                IdGenerator.nextId(), taskId, task.get("customer_id"));
        jdbc.update("UPDATE dev_outreach_task SET status='STOPPED' WHERE customer_id=? AND status='PENDING'", task.get("customer_id"));
        jdbc.update("INSERT INTO sys_notice(id, user_id, title, content) VALUES (?,?,?,?)",
                IdGenerator.nextId(), UserContext.userId(), "客户已回复", "序列已自动停止，请人工跟进");
        List<Map<String, Object>> leads = jdbc.queryForList("SELECT id FROM dev_lead WHERE customer_id=? LIMIT 1", task.get("customer_id"));
        if (!leads.isEmpty()) {
            outreachService.mockInbound(((Number) leads.get(0).get("id")).longValue(), "Thanks, please send your catalog.");
        }
    }

    public Map<String, Object> funnel() {
        Map<String, Object> data = new HashMap<>();
        data.put("leadCount", jdbc.queryForObject("SELECT COUNT(*) FROM dev_lead", Integer.class));
        data.put("analyzed", jdbc.queryForObject("SELECT COUNT(*) FROM dev_lead WHERE status IN ('ANALYZED','ASSIGNED','ENROLLED','CONVERTED','CONTACTED','REPLIED','IN_TALK')", Integer.class));
        data.put("reached", jdbc.queryForObject("SELECT COUNT(*) FROM dev_outreach_task WHERE status IN ('SENT','MANUAL_SENT')", Integer.class));
        data.put("replied", jdbc.queryForObject("SELECT COUNT(*) FROM dev_outreach_log WHERE event='REPLIED'", Integer.class));
        data.put("intent", jdbc.queryForObject("SELECT COUNT(*) FROM crm_customer WHERE stage IN ('INTENT','QUOTED','SAMPLE','WON')", Integer.class));
        data.put("won", jdbc.queryForObject("SELECT COUNT(*) FROM crm_customer WHERE stage='WON'", Integer.class));
        data.put("channels", jdbc.queryForList(
                "SELECT l.channel, COUNT(*) cnt, SUM(CASE WHEN r.customer_id IS NULL THEN 0 ELSE 1 END) replied FROM dev_lead l LEFT JOIN (SELECT DISTINCT customer_id FROM dev_outreach_log WHERE event='REPLIED') r ON r.customer_id = l.customer_id GROUP BY l.channel"));
        Integer reached = (Integer) data.get("reached");
        Integer replied = (Integer) data.get("replied");
        data.put("replyRate", reached == null || reached == 0 ? 0 : Math.round(replied * 1000.0 / reached) / 10.0);
        return data;
    }

    public String exportReport() {
        Map<String, Object> stats = funnel();
        StringBuilder csv = new StringBuilder("metric,value\n");
        csv.append("leadCount,").append(stats.get("leadCount")).append('\n');
        csv.append("analyzed,").append(stats.get("analyzed")).append('\n');
        csv.append("reached,").append(stats.get("reached")).append('\n');
        csv.append("replied,").append(stats.get("replied")).append('\n');
        csv.append("intent,").append(stats.get("intent")).append('\n');
        csv.append("won,").append(stats.get("won")).append('\n');
        csv.append("replyRate,").append(stats.get("replyRate")).append('\n');
        return csv.toString();
    }

    public List<Map<String, Object>> similarCustomers(Long customerId) {
        List<Object> args = new ArrayList<>();
        args.add(customerId);
        String owner = dataScope.ownerSql("owner_id", args);
        List<Map<String, Object>> current = jdbc.queryForList("SELECT * FROM crm_customer WHERE id=? AND " + owner, args.toArray());
        if (current.isEmpty()) {
            throw new BizException("客户不存在或无权查看");
        }
        Map<String, Object> customer = current.get(0);
        List<Object> similarArgs = new ArrayList<>();
        similarArgs.add(customerId);
        similarArgs.add(customer.get("country"));
        similarArgs.add(customer.get("industry"));
        String similarOwner = dataScope.ownerSql("owner_id", similarArgs);
        return jdbc.queryForList(
                "SELECT id, company, country, industry, stage, score FROM crm_customer WHERE id <> ? AND (country = ? OR industry = ?) AND "
                        + similarOwner + " ORDER BY score DESC LIMIT 8",
                similarArgs.toArray());
    }

    /**
     * 频控：同一客户每天最多 1 封，全局每天最多 200 封。
     */
    private boolean allowSend(Object customerId) {
        Integer perCustomer = jdbc.queryForObject(
                "SELECT COUNT(*) FROM dev_outreach_log l JOIN dev_outreach_task t ON l.task_id=t.id WHERE t.customer_id=? AND l.event='SENT' AND DATE(l.event_at)=CURDATE()",
                Integer.class, customerId);
        Integer global = jdbc.queryForObject(
                "SELECT COUNT(*) FROM dev_outreach_log WHERE event='SENT' AND DATE(event_at)=CURDATE()",
                Integer.class);
        int perLimit = settingInt("daily_per_customer", 1);
        int globalLimit = settingInt("daily_global_limit", 200);
        return (perCustomer == null || perCustomer < perLimit) && (global == null || global < globalLimit);
    }

    private int settingInt(String key, int fallback) {
        try {
            String value = jdbc.queryForObject("SELECT setting_value FROM sys_setting WHERE setting_key=?", String.class, key);
            return value == null ? fallback : Integer.parseInt(value);
        } catch (Exception e) {
            return fallback;
        }
    }

    public void saveChannelMode(String mode) {
        if (!dataScope.isAdmin()) {
            throw new BizException("只有管理员可以切换渠道模式");
        }
        String normalized = "OFFICIAL_API".equals(mode) ? "OFFICIAL_API" : "PERSONAL".equals(mode) ? "PERSONAL" : "MOCK";
        jdbc.update("UPDATE sys_setting SET setting_value=? WHERE setting_key='channel_mode'", normalized);
        jdbc.update("UPDATE dev_channel_account SET mode=? WHERE channel IN ('WHATSAPP','FACEBOOK','EMAIL')", normalized);
    }

    /**
     * 扫描到期任务：模拟/官方模式下邮件和社媒自动发送，个人号模式下社媒保留草稿。
     */
    @Scheduled(fixedDelay = 60000)
    public void dispatchDueTasks() {
        List<Map<String, Object>> tasks = jdbc.queryForList("SELECT * FROM dev_outreach_task WHERE status='PENDING' AND scheduled_at <= NOW()");
        for (Map<String, Object> task : tasks) {
            String email = jdbc.queryForObject("SELECT email FROM crm_customer WHERE id=?", String.class, task.get("customer_id"));
            Integer blocked = email == null ? 0 : jdbc.queryForObject("SELECT COUNT(*) FROM dev_blacklist WHERE email=?", Integer.class, email);
            if (blocked != null && blocked > 0) {
                jdbc.update("UPDATE dev_outreach_task SET status='STOPPED' WHERE id=?", task.get("id"));
                continue;
            }
            String channel = String.valueOf(task.get("channel"));
            boolean social = "WHATSAPP".equals(channel) || "FACEBOOK".equals(channel);
            boolean auto = "AUTO".equals(String.valueOf(task.get("exec_mode")))
                    && ("EMAIL".equals(channel) || (social && channelGateway.autoSocialEnabled()));
            if (auto) {
                if (!allowSend(task.get("customer_id"))) {
                    continue;
                }
                String to = email;
                if ("WHATSAPP".equals(channel)) {
                    to = jdbc.queryForObject("SELECT whatsapp FROM crm_customer WHERE id=?", String.class, task.get("customer_id"));
                }
                boolean template = "WHATSAPP".equals(channel);
                SendResult result = outreachService.sendNow(channel, to, String.valueOf(task.get("content")), template);
                jdbc.update("UPDATE dev_outreach_task SET status='SENT' WHERE id=?", task.get("id"));
                jdbc.update("INSERT INTO dev_outreach_log(id, task_id, customer_id, event, detail) VALUES (?,?,?,'SENT', JSON_OBJECT('mode',?,'detail',?))",
                        IdGenerator.nextId(), task.get("id"), task.get("customer_id"), result.isMocked() ? "MOCK" : "OFFICIAL", result.getDetail());
                outreachService.recordOutbound(((Number) task.get("customer_id")).longValue(), channel, String.valueOf(task.get("content")), result);
            }
        }
    }

    public void unsubscribe(String email) {
        jdbc.update("INSERT INTO dev_blacklist(id, email, reason) VALUES (?,?, 'UNSUBSCRIBED')", IdGenerator.nextId(), email);
        outreachService.markInvalidByEmail(email);
    }

    private String md5(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            return HexFormat.of().formatHex(digest.digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return String.valueOf(text.hashCode());
        }
    }

    private String str(Object v) { return v == null ? "" : String.valueOf(v); }
    private String defaultStr(Object v, String d) { String s = str(v); return s.isBlank() ? d : s; }
}
