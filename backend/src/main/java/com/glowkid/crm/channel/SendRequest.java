package com.glowkid.crm.channel;

/**
 * 一次渠道发送请求。
 */
public class SendRequest {
    private String to;
    private String content;
    private boolean template;
    private String customerName;

    public String getTo() { return to; }
    public void setTo(String to) { this.to = to; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public boolean isTemplate() { return template; }
    public void setTemplate(boolean template) { this.template = template; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
}
