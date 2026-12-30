package com.glowkid.crm.channel;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Facebook 模拟适配器：按关键词生成演示主页线索，并模拟发送私信。
 */
@Component
public class MockFacebookAdapter implements ChannelAdapter {
    @Override
    public String channel() { return "FACEBOOK"; }

    @Override
    public boolean mock() { return true; }

    @Override
    public List<Map<String, Object>> findLeads(String keyword) {
        String key = keyword == null || keyword.isBlank() ? "toy importer" : keyword.trim();
        return List.of(
                Map.of("company", key + " Facebook Buyer Ltd", "contactName", "Mia Chen", "country", "美国",
                        "email", "mia@" + slug(key) + ".example", "channel", "FACEBOOK",
                        "rawContent", "模拟采集到的 Facebook 公共主页潜客"),
                Map.of("company", key + " Page Wholesale", "contactName", "Owen Park", "country", "英国",
                        "email", "owen@" + slug(key) + ".example", "channel", "FACEBOOK",
                        "rawContent", "模拟广告线索表单")
        );
    }

    @Override
    public SendResult send(SendRequest request) {
        return SendResult.mockOk("模拟 Facebook 官方私信已发送");
    }

    private String slug(String text) {
        String slug = text.replaceAll("[^A-Za-z0-9]", "").toLowerCase();
        return slug.isBlank() ? "lead" + Math.abs(text.hashCode()) : slug;
    }
}
