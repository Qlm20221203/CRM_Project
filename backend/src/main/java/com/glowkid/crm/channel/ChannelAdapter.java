package com.glowkid.crm.channel;

import java.util.List;
import java.util.Map;

/**
 * 渠道适配器：找客、发送和回调解析。真实实现不得在无密钥时外呼。
 */
public interface ChannelAdapter {
    String channel();

    boolean mock();

    List<Map<String, Object>> findLeads(String keyword);

    SendResult send(SendRequest request);
}
