package com.glowkid.crm.channel;

/**
 * 渠道发送结果。
 */
public class SendResult {
    private final boolean success;
    private final boolean mocked;
    private final String providerMessageId;
    private final String detail;

    public SendResult(boolean success, boolean mocked, String providerMessageId, String detail) {
        this.success = success;
        this.mocked = mocked;
        this.providerMessageId = providerMessageId;
        this.detail = detail;
    }

    public static SendResult mockOk(String detail) {
        return new SendResult(true, true, "MOCK-" + System.currentTimeMillis(), detail);
    }

    public boolean isSuccess() { return success; }
    public boolean isMocked() { return mocked; }
    public String getProviderMessageId() { return providerMessageId; }
    public String getDetail() { return detail; }
}
