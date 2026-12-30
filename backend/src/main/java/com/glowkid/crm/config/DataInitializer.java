package com.glowkid.crm.config;

import com.glowkid.crm.service.IdGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

/**
 * 启动时初始化库表、演示账号和演示客户。
 */
@Component
public class DataInitializer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(DataSource dataSource, JdbcTemplate jdbcTemplate, PasswordEncoder passwordEncoder) {
        this.dataSource = dataSource;
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) throws Exception {
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator(new ClassPathResource("db/schema.sql"));
        populator.setContinueOnError(true);
        populator.execute(dataSource);
        ensureColumn("dev_channel_account", "page_id", "ALTER TABLE dev_channel_account ADD COLUMN page_id VARCHAR(64) NULL");
        ensureColumn("dev_channel_account", "phone_number_id", "ALTER TABLE dev_channel_account ADD COLUMN phone_number_id VARCHAR(64) NULL");
        ensureColumn("dev_channel_account", "webhook_secret", "ALTER TABLE dev_channel_account ADD COLUMN webhook_secret VARCHAR(128) NULL");
        Integer modeCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM sys_setting WHERE setting_key='channel_mode'", Integer.class);
        if (modeCount == null || modeCount == 0) {
            jdbcTemplate.update("INSERT INTO sys_setting(setting_key, setting_value) VALUES ('channel_mode','MOCK')");
        }
        Files.createDirectories(Path.of("../data/files"));
        ensureUser(1L, "admin", "系统管理员", 1L, 1L);
        ensureUser(2L, "manager", "张主管", 1L, 2L);
        ensureUser(3L, "sales", "张伟", 1L, 3L);
        ensureUser(4L, "sales2", "李娜", 2L, 3L);
        Integer customerCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM crm_customer", Integer.class);
        if (customerCount != null && customerCount == 0) {
            insertCustomer(101L, "Global Trade Co.", "美国", "EMAIL", "QUOTED", 82, 3L, LocalDate.now());
            insertCustomer(102L, "Nordic Supply AB", "瑞典", "FACEBOOK", "QUOTED", 76, 3L, LocalDate.now());
            insertCustomer(103L, "Emirates General Trading LLC", "阿联酋", "WHATSAPP", "QUOTED", 71, 4L, LocalDate.now());
            insertCustomer(104L, "Sample Trading GmbH", "德国", "EXHIBITION", "SAMPLE", 88, 3L, LocalDate.now().plusDays(2));
            log.info("已写入演示客户数据");
        }
        log.info("GlowKid CRM 初始化完成");
    }

    private void ensureUser(Long id, String username, String realName, Long deptId, Long roleId) {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM sys_user WHERE username = ?", Integer.class, username);
        if (count != null && count > 0) {
            return;
        }
        jdbcTemplate.update(
                "INSERT INTO sys_user(id, username, password_hash, real_name, dept_id, status) VALUES (?,?,?,?,?,1)",
                id, username, passwordEncoder.encode("admin123"), realName, deptId);
        jdbcTemplate.update("INSERT INTO sys_user_role(user_id, role_id) VALUES (?,?)", id, roleId);
    }

    private void ensureColumn(String table, String column, String ddl) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME=? AND COLUMN_NAME=?",
                Integer.class, table, column);
        if (count != null && count == 0) {
            jdbcTemplate.execute(ddl);
        }
    }

    private void insertCustomer(Long id, String company, String country, String source, String stage, int score, Long ownerId, LocalDate nextFollow) {
        jdbcTemplate.update(
                "INSERT INTO crm_customer(id, company, country, source_channel, stage, score, owner_id, next_follow_at, contact_name, email) VALUES (?,?,?,?,?,?,?,?,?,?)",
                id, company, country, source, stage, score, ownerId, nextFollow, "Contact", "buyer@example.com");
    }
}
