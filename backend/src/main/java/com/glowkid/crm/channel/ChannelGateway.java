package com.glowkid.crm.channel;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 按当前模式选择模拟或官方预留适配器。
 */
@Service
public class ChannelGateway {
    private final JdbcTemplate jdbc;
    private final MockMailAdapter mockMail;
    private final MockFacebookAdapter mockFacebook;
    private final MockWhatsAppAdapter mockWhatsApp;
    private final String facebookToken;
    private final String whatsappToken;
    private final String smtpHost;

    public ChannelGateway(JdbcTemplate jdbc, MockMailAdapter mockMail, MockFacebookAdapter mockFacebook,
                          MockWhatsAppAdapter mockWhatsApp,
                          @Value("${crm.facebook.access-token:}") String facebookToken,
                          @Value("${crm.whatsapp.access-token:}") String whatsappToken,
                          @Value("${crm.smtp.host:}") String smtpHost) {
        this.jdbc = jdbc;
        this.mockMail = mockMail;
        this.mockFacebook = mockFacebook;
        this.mockWhatsApp = mockWhatsApp;
        this.facebookToken = facebookToken;
        this.whatsappToken = whatsappToken;
        this.smtpHost = smtpHost;
    }

    public String currentMode() {
        try {
            String mode = jdbc.queryForObject("SELECT setting_value FROM sys_setting WHERE setting_key='channel_mode'", String.class);
            return mode == null || mode.isBlank() ? "MOCK" : mode;
        } catch (Exception e) {
            return "MOCK";
        }
    }

    public boolean autoSocialEnabled() {
        String mode = currentMode();
        return "MOCK".equals(mode) || "OFFICIAL_API".equals(mode);
    }

    public ChannelAdapter adapter(String channel) {
        String mode = currentMode();
        ChannelAdapter mock = mockOf(channel);
        if (!"OFFICIAL_API".equals(mode)) {
            return mock;
        }
        return new OfficialFallbackAdapter(mock, credentialOf(channel));
    }

    public List<Map<String, Object>> findLeads(String channel, String keyword) {
        return adapter(channel).findLeads(keyword);
    }

    public SendResult send(String channel, SendRequest request) {
        return adapter(channel).send(request);
    }

    public String webhookSecret(String channel) {
        String dbSecret = queryAccount(channel, "webhook_secret");
        if (dbSecret != null && !dbSecret.isBlank()) {
            return dbSecret;
        }
        return "";
    }

    private String credentialOf(String channel) {
        if ("FACEBOOK".equals(channel)) {
            return firstNonBlank(queryAccount(channel, "access_token_encrypted"), facebookToken);
        }
        if ("WHATSAPP".equals(channel)) {
            return firstNonBlank(queryAccount(channel, "access_token_encrypted"), whatsappToken);
        }
        return firstNonBlank(queryAccount(channel, "smtp_host"), smtpHost);
    }

    private String queryAccount(String channel, String column) {
        try {
            return jdbc.queryForObject("SELECT " + column + " FROM dev_channel_account WHERE channel=? LIMIT 1", String.class, channel);
        } catch (Exception e) {
            return "";
        }
    }

    private String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        return second == null ? "" : second;
    }

    private ChannelAdapter mockOf(String channel) {
        if ("FACEBOOK".equals(channel)) {
            return mockFacebook;
        }
        if ("WHATSAPP".equals(channel)) {
            return mockWhatsApp;
        }
        return mockMail;
    }
}
