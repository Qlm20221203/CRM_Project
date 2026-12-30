package com.glowkid.crm.channel;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 邮件模拟发送，不连接真实 SMTP。
 */
@Component
public class MockMailAdapter implements ChannelAdapter {
    @Override
    public String channel() { return "EMAIL"; }

    @Override
    public boolean mock() { return true; }

    @Override
    public List<Map<String, Object>> findLeads(String keyword) {
        return List.of();
    }

    @Override
    public SendResult send(SendRequest request) {
        return SendResult.mockOk("模拟邮件已发送给 " + request.getTo());
    }
}
