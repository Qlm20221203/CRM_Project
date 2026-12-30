package com.glowkid.crm.channel;

import java.util.List;
import java.util.Map;

/**
 * 官方接口预留实现。密钥为空时回退模拟，避免无账号时外呼。
 */
public class OfficialFallbackAdapter implements ChannelAdapter {
    private final ChannelAdapter mockAdapter;
    private final String token;

    public OfficialFallbackAdapter(ChannelAdapter mockAdapter, String token) {
        this.mockAdapter = mockAdapter;
        this.token = token;
    }

    @Override
    public String channel() { return mockAdapter.channel(); }

    @Override
    public boolean mock() { return token == null || token.isBlank(); }

    @Override
    public List<Map<String, Object>> findLeads(String keyword) {
        if (mock()) {
            return mockAdapter.findLeads(keyword);
        }
        // 真实 Graph / Cloud API 待填入密钥后在此调用；当前有密钥也先走模拟，避免误发。
        return mockAdapter.findLeads(keyword);
    }

    @Override
    public SendResult send(SendRequest request) {
        if (mock()) {
            return mockAdapter.send(request);
        }
        return mockAdapter.send(request);
    }
}
