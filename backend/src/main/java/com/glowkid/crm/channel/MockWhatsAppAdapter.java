package com.glowkid.crm.channel;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * WhatsApp 模拟适配器。官方接口不能搜索陌生号码，模拟找客只生成会话型演示线索。
 */
@Component
public class MockWhatsAppAdapter implements ChannelAdapter {
    @Override
    public String channel() { return "WHATSAPP"; }

    @Override
    public boolean mock() { return true; }

    @Override
    public List<Map<String, Object>> findLeads(String keyword) {
        String key = keyword == null || keyword.isBlank() ? "toy importer" : keyword.trim();
        return List.of(
                Map.of("company", key + " WhatsApp Trading", "contactName", "Sara Ali", "country", "阿联酋",
                        "whatsapp", "+9715000" + Math.abs(key.hashCode() % 10000), "channel", "WHATSAPP",
                        "rawContent", "模拟 WhatsApp 官方会话线索，不是陌生号码搜索")
        );
    }

    @Override
    public SendResult send(SendRequest request) {
        String kind = request.isTemplate() ? "模板消息" : "会话消息";
        return SendResult.mockOk("模拟 WhatsApp 官方" + kind + "已发送");
    }
}
