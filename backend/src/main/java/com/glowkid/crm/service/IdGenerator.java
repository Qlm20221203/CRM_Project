package com.glowkid.crm.service;

import java.util.concurrent.atomic.AtomicLong;

/**
 * 简单雪花风格 ID 生成器，满足单机 BIGINT 主键。
 */
public final class IdGenerator {
    private static final AtomicLong SEQ = new AtomicLong(System.currentTimeMillis());

    private IdGenerator() {
    }

    public static long nextId() {
        return SEQ.incrementAndGet();
    }
}
