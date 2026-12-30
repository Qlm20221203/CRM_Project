package com.glowkid.crm.common;

/**
 * 业务异常，由全局处理器转换成统一失败响应。
 */
public class BizException extends RuntimeException {
    public BizException(String message) {
        super(message);
    }
}
