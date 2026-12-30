package com.glowkid.crm;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * GlowKid CRM 启动入口。
 */
@SpringBootApplication
@EnableScheduling
@MapperScan("com.glowkid.crm.mapper")
public class GlowkidCrmApplication {
    public static void main(String[] args) {
        SpringApplication.run(GlowkidCrmApplication.class, args);
    }
}
