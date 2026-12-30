package com.glowkid.crm.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.glowkid.crm.common.BizException;
import com.glowkid.crm.common.LoginUser;
import com.glowkid.crm.common.UserContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * P1 核心业务：客户、跟进、订单、收款、单证、概览和系统设置。
 */
@Service
public class CrmService {
    private final JdbcTemplate jdbc;
    private final DataScopeService dataScope;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;
    private final Path fileDir;

    public CrmService(JdbcTemplate jdbc, DataScopeService dataScope, AuditService auditService,
                      ObjectMapper objectMapper, @Value("${crm.file-dir}") String fileDir) {
        this.jdbc = jdbc;
        this.dataScope = dataScope;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
        this.fileDir = Path.of(fileDir).toAbsolutePath().normalize();
    }

    public Map<String, Object> dashboard() {
        List<Object> args = new ArrayList<>();
        String owner = dataScope.ownerSql("owner_id", args);
        Integer customers = jdbc.queryForObject("SELECT COUNT(*) FROM crm_customer WHERE " + owner, Integer.class, args.toArray());
        List<Object> orderArgs = new ArrayList<>();
        String orderOwner = dataScope.ownerSql("owner_id", orderArgs);
        Integer orders = jdbc.queryForObject("SELECT COUNT(*) FROM crm_order WHERE status <> 'COMPLETED' AND " + orderOwner, Integer.class, orderArgs.toArray());
        BigDecimal pending = jdbc.queryForObject(
                "SELECT COALESCE(SUM(o.total_amount - IFNULL(p.paid,0)),0) FROM crm_order o LEFT JOIN (SELECT order_id, SUM(paid_amount) paid FROM crm_payment GROUP BY order_id) p ON o.id = p.order_id WHERE "
                        + orderOwner, BigDecimal.class, orderArgs.toArray());
        List<Object> followArgs = new ArrayList<>();
        String followOwner = dataScope.ownerSql("c.owner_id", followArgs);
        followArgs.add(LocalDate.now());
        List<Map<String, Object>> follows = jdbc.queryForList(
                "SELECT c.id, c.company, c.next_follow_at, c.remark FROM crm_customer c WHERE " + followOwner + " AND c.next_follow_at <= ? ORDER BY c.next_follow_at",
                followArgs.toArray());
        List<Map<String, Object>> stages = jdbc.queryForList(
                "SELECT stage, COUNT(*) cnt FROM crm_customer WHERE " + owner + " GROUP BY stage", args.toArray());
        List<Object> payArgs = new ArrayList<>();
        String payOwner = dataScope.ownerSql("o.owner_id", payArgs);
        List<Map<String, Object>> payments = jdbc.queryForList(
                "SELECT o.order_no, c.company, p.invoice_no, p.due_date, (o.total_amount - IFNULL(paid.paid,0)) pending_amount FROM crm_order o JOIN crm_customer c ON o.customer_id = c.id LEFT JOIN crm_payment p ON p.order_id = o.id LEFT JOIN (SELECT order_id, SUM(paid_amount) paid FROM crm_payment GROUP BY order_id) paid ON paid.order_id = o.id WHERE "
                        + payOwner + " AND (o.total_amount - IFNULL(paid.paid,0)) > 0 ORDER BY p.due_date IS NULL, p.due_date",
                payArgs.toArray());
        Map<String, Object> data = new HashMap<>();
        data.put("customerCount", customers);
        data.put("openOrders", orders);
        data.put("pendingAmount", pending);
        data.put("todayFollows", follows);
        data.put("stageDist", stages);
        data.put("pendingPayments", payments);
        return data;
    }

    public Map<String, Object> listCustomers(String stage, String source, Long ownerId, String keyword, int page, int size) {
        List<Object> args = new ArrayList<>();
        StringBuilder where = new StringBuilder(" WHERE ").append(dataScope.ownerSql("c.owner_id", args));
        if (stage != null && !stage.isBlank()) {
            where.append(" AND c.stage = ? ");
            args.add(stage);
        }
        if (source != null && !source.isBlank()) {
            where.append(" AND c.source_channel = ? ");
            args.add(source);
        }
        if (ownerId != null) {
            where.append(" AND c.owner_id = ? ");
            args.add(ownerId);
        }
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (c.company LIKE ? OR c.country LIKE ? OR c.contact_name LIKE ?) ");
            String like = "%" + keyword + "%";
            args.add(like);
            args.add(like);
            args.add(like);
        }
        Integer total = jdbc.queryForObject("SELECT COUNT(*) FROM crm_customer c " + where, Integer.class, args.toArray());
        args.add(size);
        args.add((page - 1) * size);
        List<Map<String, Object>> records = jdbc.queryForList(
                "SELECT c.*, u.real_name owner_name FROM crm_customer c LEFT JOIN sys_user u ON c.owner_id = u.id "
                        + where + " ORDER BY c.updated_at DESC LIMIT ? OFFSET ?",
                args.toArray());
        Map<String, Object> data = new HashMap<>();
        data.put("total", total);
        data.put("records", records);
        return data;
    }

    public Map<String, Object> getCustomer(Long id) {
        Map<String, Object> customer = requireCustomer(id);
        customer.put("followUps", jdbc.queryForList("SELECT * FROM crm_follow_up WHERE customer_id = ? ORDER BY created_at DESC", id));
        return customer;
    }

    public Long saveCustomer(Map<String, Object> body) {
        LoginUser user = dataScope.requireUser();
        Long id = asLong(body.get("id"));
        String company = str(body.get("company"));
        if (company.isBlank()) {
            throw new BizException("公司名称不能为空");
        }
        String dynamic = toJson(body.get("dynamicFields"));
        if (id == null) {
            id = IdGenerator.nextId();
            Long ownerId = body.get("ownerId") == null ? user.getId() : asLong(body.get("ownerId"));
            jdbc.update("INSERT INTO crm_customer(id, company, company_en, country, city, website, industry, contact_name, contact_title, email, whatsapp, facebook, stage, source_channel, score, favorite, dynamic_fields, owner_id, next_follow_at, remark) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    id, company, str(body.get("companyEn")), str(body.get("country")), str(body.get("city")), str(body.get("website")),
                    str(body.get("industry")), str(body.get("contactName")), str(body.get("contactTitle")), str(body.get("email")),
                    str(body.get("whatsapp")), str(body.get("facebook")), defaultStr(body.get("stage"), "LEAD"),
                    str(body.get("sourceChannel")), asInt(body.get("score"), 0), asInt(body.get("favorite"), 0),
                    dynamic, ownerId, asDate(body.get("nextFollowAt")), str(body.get("remark")));
            auditService.log(user.getId(), "customer", "create", String.valueOf(id), company);
        } else {
            requireCustomer(id);
            jdbc.update("UPDATE crm_customer SET company=?, company_en=?, country=?, city=?, website=?, industry=?, contact_name=?, contact_title=?, email=?, whatsapp=?, facebook=?, stage=?, source_channel=?, score=?, dynamic_fields=?, next_follow_at=?, remark=? WHERE id=?",
                    company, str(body.get("companyEn")), str(body.get("country")), str(body.get("city")), str(body.get("website")),
                    str(body.get("industry")), str(body.get("contactName")), str(body.get("contactTitle")), str(body.get("email")),
                    str(body.get("whatsapp")), str(body.get("facebook")), defaultStr(body.get("stage"), "LEAD"),
                    str(body.get("sourceChannel")), asInt(body.get("score"), 0), dynamic, asDate(body.get("nextFollowAt")),
                    str(body.get("remark")), id);
            auditService.log(user.getId(), "customer", "update", String.valueOf(id), company);
        }
        return id;
    }

    public void toggleFavorite(Long id) {
        requireCustomer(id);
        jdbc.update("UPDATE crm_customer SET favorite = IF(favorite=1,0,1) WHERE id=?", id);
    }

    public void addFollowUp(Long customerId, Map<String, Object> body) {
        requireCustomer(customerId);
        String content = str(body.get("content"));
        if (content.isBlank()) {
            throw new BizException("跟进内容不能为空");
        }
        LocalDate next = asDate(body.get("nextFollowAt"));
        jdbc.update("INSERT INTO crm_follow_up(id, customer_id, channel, content, next_follow_at, operator_id) VALUES (?,?,?,?,?,?)",
                IdGenerator.nextId(), customerId, defaultStr(body.get("channel"), "EMAIL"), content, next, UserContext.userId());
        jdbc.update("UPDATE crm_customer SET last_contact_at=?, next_follow_at=? WHERE id=?", LocalDateTime.now(), next, customerId);
        auditService.log(UserContext.userId(), "customer", "follow", String.valueOf(customerId), content);
    }

    public String exportCustomers() {
        List<Object> args = new ArrayList<>();
        String owner = dataScope.ownerSql("owner_id", args);
        List<Map<String, Object>> rows = jdbc.queryForList("SELECT company, country, contact_name, email, stage, source_channel, score FROM crm_customer WHERE " + owner, args.toArray());
        StringBuilder csv = new StringBuilder("company,country,contact,email,stage,source,score\n");
        for (Map<String, Object> row : rows) {
            csv.append(nvl(row.get("company"))).append(',').append(nvl(row.get("country"))).append(',')
                    .append(nvl(row.get("contact_name"))).append(',').append(nvl(row.get("email"))).append(',')
                    .append(nvl(row.get("stage"))).append(',').append(nvl(row.get("source_channel"))).append(',')
                    .append(nvl(row.get("score"))).append('\n');
        }
        return csv.toString();
    }

    public int importCustomers(MultipartFile file) throws Exception {
        String text = new String(file.getBytes(), StandardCharsets.UTF_8);
        String[] lines = text.split("\\r?\\n");
        int count = 0;
        for (int i = 1; i < lines.length; i++) {
            if (lines[i].isBlank()) {
                continue;
            }
            String[] cols = lines[i].split(",", -1);
            Map<String, Object> body = new HashMap<>();
            body.put("company", cols[0]);
            if (cols.length > 1) body.put("country", cols[1]);
            if (cols.length > 2) body.put("contactName", cols[2]);
            if (cols.length > 3) body.put("email", cols[3]);
            saveCustomer(body);
            count++;
        }
        return count;
    }

    public List<Map<String, Object>> listOrders() {
        List<Object> args = new ArrayList<>();
        String owner = dataScope.ownerSql("o.owner_id", args);
        return jdbc.queryForList(
                "SELECT o.*, c.company, IFNULL(p.paid,0) paid_amount, (o.total_amount - IFNULL(p.paid,0)) pending_amount, CASE WHEN o.eta < CURDATE() AND o.status NOT IN ('RECEIVED','COMPLETED') THEN 1 ELSE 0 END AS is_delayed FROM crm_order o JOIN crm_customer c ON o.customer_id=c.id LEFT JOIN (SELECT order_id, SUM(paid_amount) paid FROM crm_payment GROUP BY order_id) p ON p.order_id=o.id WHERE "
                        + owner + " ORDER BY o.created_at DESC",
                args.toArray());
    }

    public Long saveOrder(Map<String, Object> body) {
        Long customerId = asLong(body.get("customerId"));
        Map<String, Object> customer = requireCustomer(customerId);
        Long id = IdGenerator.nextId();
        String orderNo = "SO-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + (id % 1000);
        BigDecimal amount = asDecimal(body.get("totalAmount"));
        jdbc.update("INSERT INTO crm_order(id, order_no, pi_id, customer_id, status, currency, total_amount, eta, owner_id) VALUES (?,?,?,?, 'PRODUCING', 'USD', ?, ?, ?)",
                id, orderNo, asLong(body.get("piId")), customerId, amount, asDate(body.get("eta")), customer.get("owner_id"));
        Object items = body.get("items");
        if (items instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> map) {
                    jdbc.update("INSERT INTO crm_order_item(id, order_id, product_name, model, qty, unit_price) VALUES (?,?,?,?,?,?)",
                            IdGenerator.nextId(), id, str(map.get("productName")), str(map.get("model")), asInt(map.get("qty"), 0), asDecimal(map.get("unitPrice")));
                }
            }
        } else if (body.get("productName") != null) {
            jdbc.update("INSERT INTO crm_order_item(id, order_id, product_name, model, qty, unit_price) VALUES (?,?,?,?,?,?)",
                    IdGenerator.nextId(), id, str(body.get("productName")), str(body.get("model")), asInt(body.get("qty"), 1), amount);
        }
        auditService.log(UserContext.userId(), "order", "create", String.valueOf(id), orderNo);
        return id;
    }

    public void updateEta(Long orderId, Map<String, Object> body) {
        requireOrder(orderId);
        jdbc.update("UPDATE crm_order SET eta=? WHERE id=?", asDate(body.get("eta")), orderId);
    }

    public void applyShip(Long orderId) {
        requireOrder(orderId);
        jdbc.update("UPDATE crm_order SET status='READY' WHERE id=?", orderId);
        auditService.log(UserContext.userId(), "order", "applyShip", String.valueOf(orderId), "申请发货");
    }

    public void approveShip(Long orderId) {
        if (!dataScope.isManagerOrAdmin()) {
            throw new BizException("只有主管或管理员可以审批发货");
        }
        requireOrder(orderId);
        jdbc.update("UPDATE crm_order SET status='APPROVED', ship_approved_by=?, ship_approved_at=? WHERE id=?",
                UserContext.userId(), LocalDateTime.now(), orderId);
        auditService.log(UserContext.userId(), "order", "approveShip", String.valueOf(orderId), "审批发货");
    }

    public void addPayment(Map<String, Object> body) {
        Long orderId = asLong(body.get("orderId"));
        requireOrder(orderId);
        jdbc.update("INSERT INTO crm_payment(id, order_id, invoice_no, due_date, paid_amount, paid_at, method) VALUES (?,?,?,?,?,?,?)",
                IdGenerator.nextId(), orderId, str(body.get("invoiceNo")), asDate(body.get("dueDate")),
                asDecimal(body.get("paidAmount")), asDate(body.get("paidAt")) == null ? LocalDate.now() : asDate(body.get("paidAt")),
                defaultStr(body.get("method"), "T/T"));
        auditService.log(UserContext.userId(), "payment", "create", String.valueOf(orderId), str(body.get("paidAmount")));
    }

    public List<Map<String, Object>> listPayments() {
        List<Object> args = new ArrayList<>();
        String owner = dataScope.ownerSql("o.owner_id", args);
        return jdbc.queryForList(
                "SELECT p.*, o.order_no, c.company FROM crm_payment p JOIN crm_order o ON p.order_id=o.id JOIN crm_customer c ON o.customer_id=c.id WHERE "
                        + owner + " ORDER BY p.created_at DESC", args.toArray());
    }

    public List<Map<String, Object>> listPi() {
        List<Object> args = new ArrayList<>();
        String owner = dataScope.ownerSql("c.owner_id", args);
        return jdbc.queryForList("SELECT p.*, c.company FROM crm_pi p JOIN crm_customer c ON p.customer_id=c.id WHERE " + owner + " ORDER BY p.created_at DESC", args.toArray());
    }

    public Long createPi(Map<String, Object> body) {
        Long customerId = asLong(body.get("customerId"));
        requireCustomer(customerId);
        Long id = IdGenerator.nextId();
        String piNo = nextDocNo("PI", customerId);
        BigDecimal total = asDecimal(body.get("totalAmount"));
        jdbc.update("INSERT INTO crm_pi(id, pi_no, customer_id, status, pi_date, total_amount, creator_id) VALUES (?,?,?,'DRAFT',?,?,?)",
                id, piNo, customerId, LocalDate.now(), total, UserContext.userId());
        jdbc.update("INSERT INTO crm_pi_item(id, pi_id, product_name, model, qty, unit_price) VALUES (?,?,?,?,?,?)",
                IdGenerator.nextId(), id, defaultStr(body.get("productName"), "MODEL-A2"), str(body.get("model")), asInt(body.get("qty"), 1), total);
        auditService.log(UserContext.userId(), "pi", "create", String.valueOf(id), piNo);
        return id;
    }

    public void confirmPi(Long id) {
        Map<String, Object> pi = requirePi(id);
        if (!"DRAFT".equals(String.valueOf(pi.get("status")))) {
            throw new BizException("只有草稿 PI 可以确认");
        }
        jdbc.update("UPDATE crm_pi SET status='CONFIRMED' WHERE id=?", id);
    }

    public byte[] archivePi(Long id) throws Exception {
        Map<String, Object> pi = requirePi(id);
        if ("DRAFT".equals(String.valueOf(pi.get("status")))) {
            throw new BizException("请先确认 PI 再归档");
        }
        Map<String, Object> customer = requireCustomer(asLong(pi.get("customer_id")));
        String folder = customer.get("company") + "_" + nvl(customer.get("country")) + "_" + pi.get("pi_no");
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(bos)) {
            for (String sub : List.of("01_合同/", "02_客户资料/", "03_技术文档/", "04_产品图片与视频/", "05_收款凭证/", "06_其他/")) {
                zos.putNextEntry(new ZipEntry(folder + "/" + sub));
                zos.closeEntry();
            }
            zos.putNextEntry(new ZipEntry(folder + "/README.txt"));
            zos.write(("PI " + pi.get("pi_no") + " archive package").getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        Files.createDirectories(fileDir);
        Path zip = fileDir.resolve(pi.get("pi_no") + ".zip");
        Files.write(zip, bos.toByteArray());
        jdbc.update("UPDATE crm_pi SET status='ARCHIVED', archive_zip=?, archived_at=? WHERE id=?", zip.toString(), LocalDateTime.now(), id);
        return bos.toByteArray();
    }

    public Map<String, Object> generateDoc(Long piId, String type) throws Exception {
        Map<String, Object> pi = requirePi(piId);
        if (!"ARCHIVED".equals(String.valueOf(pi.get("status")))) {
            throw new BizException("请先下载客户文件夹包完成归档");
        }
        Long customerId = asLong(pi.get("customer_id"));
        String docNo = nextDocNo(type, customerId);
        Files.createDirectories(fileDir);
        Path file = fileDir.resolve(docNo + ".txt");
        Map<String, Object> company = jdbc.queryForMap("SELECT * FROM sys_company WHERE id=1");
        String content = type + " " + docNo + "\nSeller: " + company.get("name") + "\nPI: " + pi.get("pi_no") + "\nAmount: " + pi.get("total_amount");
        Files.writeString(file, content, StandardCharsets.UTF_8);
        Long id = IdGenerator.nextId();
        jdbc.update("INSERT INTO crm_document(id, doc_no, doc_type, customer_id, file_path) VALUES (?,?,?,?,?)",
                id, docNo, type, customerId, file.toString());
        Map<String, Object> data = new HashMap<>();
        data.put("id", id);
        data.put("docNo", docNo);
        data.put("content", content);
        return data;
    }

    public List<Map<String, Object>> listDocs() {
        List<Object> args = new ArrayList<>();
        String owner = dataScope.ownerSql("c.owner_id", args);
        return jdbc.queryForList("SELECT d.*, c.company FROM crm_document d JOIN crm_customer c ON d.customer_id=c.id WHERE " + owner + " ORDER BY d.generated_at DESC", args.toArray());
    }

    public Map<String, Object> settings() {
        Map<String, Object> data = new HashMap<>();
        data.put("company", jdbc.queryForMap("SELECT * FROM sys_company WHERE id=1"));
        data.put("docRule", jdbc.queryForMap("SELECT * FROM sys_doc_rule WHERE id=1"));
        data.put("fields", jdbc.queryForList("SELECT * FROM crm_customer_field ORDER BY sort"));
        data.put("stages", jdbc.queryForList("SELECT * FROM crm_stage ORDER BY sort"));
        data.put("users", dataScope.isAdmin() ? jdbc.queryForList("SELECT u.id, u.username, u.real_name, u.dept_id, u.status, r.code role_code FROM sys_user u LEFT JOIN sys_user_role ur ON u.id=ur.user_id LEFT JOIN sys_role r ON ur.role_id=r.id") : List.of());
        data.put("channels", jdbc.queryForList("SELECT * FROM dev_channel_account"));
        data.put("settings", jdbc.queryForList("SELECT * FROM sys_setting"));
        return data;
    }

    public void saveCompany(Map<String, Object> body) {
        requireAdmin();
        jdbc.update("UPDATE sys_company SET name=?, name_en=?, address=?, phone=?, email=?, bank_info=? WHERE id=1",
                str(body.get("name")), str(body.get("nameEn")), str(body.get("address")), str(body.get("phone")), str(body.get("email")), str(body.get("bankInfo")));
    }

    public void saveDocRule(Map<String, Object> body) {
        requireAdmin();
        jdbc.update("UPDATE sys_doc_rule SET pi_template=?, ci_template=?, pl_template=? WHERE id=1",
                str(body.get("piTemplate")), str(body.get("ciTemplate")), str(body.get("plTemplate")));
    }

    public void saveField(Map<String, Object> body) {
        requireAdmin();
        jdbc.update("INSERT INTO crm_customer_field(id, field_key, label, field_type, options, required, enabled, sort) VALUES (?,?,?,?,?,?,1,?)",
                IdGenerator.nextId(), str(body.get("fieldKey")), str(body.get("label")), defaultStr(body.get("fieldType"), "text"),
                toJson(body.get("options")), asInt(body.get("required"), 0), asInt(body.get("sort"), 99));
    }

    public void saveUser(Map<String, Object> body) {
        requireAdmin();
        Long id = IdGenerator.nextId();
        jdbc.update("INSERT INTO sys_user(id, username, password_hash, real_name, dept_id, status) VALUES (?,?,?,?,?,1)",
                id, str(body.get("username")), new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode(defaultStr(body.get("password"), "admin123")),
                str(body.get("realName")), asLong(body.get("deptId")));
        Long roleId = "MANAGER".equals(str(body.get("roleCode"))) ? 2L : "ADMIN".equals(str(body.get("roleCode"))) ? 1L : 3L;
        jdbc.update("INSERT INTO sys_user_role(user_id, role_id) VALUES (?,?)", id, roleId);
    }

    public List<Map<String, Object>> notices() {
        return jdbc.queryForList("SELECT * FROM sys_notice WHERE user_id IS NULL OR user_id=? ORDER BY created_at DESC LIMIT 20", UserContext.userId());
    }

    public List<Map<String, Object>> usersLite() {
        List<Object> args = new ArrayList<>();
        String owner = dataScope.ownerSql("id", args);
        return jdbc.queryForList("SELECT id, real_name, dept_id FROM sys_user WHERE status=1 AND " + owner, args.toArray());
    }

    private Map<String, Object> requireCustomer(Long id) {
        List<Object> args = new ArrayList<>();
        args.add(id);
        String owner = dataScope.ownerSql("owner_id", args);
        List<Map<String, Object>> list = jdbc.queryForList("SELECT * FROM crm_customer WHERE id=? AND " + owner, args.toArray());
        if (list.isEmpty()) {
            throw new BizException("客户不存在或无权查看");
        }
        return list.get(0);
    }

    private Map<String, Object> requireOrder(Long id) {
        List<Object> args = new ArrayList<>();
        args.add(id);
        String owner = dataScope.ownerSql("owner_id", args);
        List<Map<String, Object>> list = jdbc.queryForList("SELECT * FROM crm_order WHERE id=? AND " + owner, args.toArray());
        if (list.isEmpty()) {
            throw new BizException("订单不存在或无权查看");
        }
        return list.get(0);
    }

    private Map<String, Object> requirePi(Long id) {
        Map<String, Object> pi = jdbc.queryForMap("SELECT * FROM crm_pi WHERE id=?", id);
        requireCustomer(asLong(pi.get("customer_id")));
        return pi;
    }

    private void requireAdmin() {
        if (!dataScope.isAdmin()) {
            throw new BizException("只有管理员可以执行该操作");
        }
    }

    private String nextDocNo(String type, Long customerId) {
        Map<String, Object> rule = jdbc.queryForMap("SELECT * FROM sys_doc_rule WHERE id=1");
        String template = "PI".equals(type) ? str(rule.get("pi_template")) : "CI".equals(type) ? str(rule.get("ci_template")) : str(rule.get("pl_template"));
        String company = jdbc.queryForObject("SELECT company FROM crm_customer WHERE id=?", String.class, customerId);
        String abbr = company == null ? "XX" : company.replaceAll("[^A-Za-z]", "").toUpperCase();
        if (abbr.length() > 2) {
            abbr = abbr.substring(0, 2);
        }
        String date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String seq = String.valueOf(System.currentTimeMillis() % 100).replace(" ", "");
        return template.replace("{yyyyMMdd}", date).replace("{seq}", seq).replace("{abbr}", abbr.isBlank() ? "GK" : abbr);
    }

    private String toJson(Object value) {
        try {
            if (value == null) {
                return "{}";
            }
            if (value instanceof String s) {
                return s.isBlank() ? "{}" : s;
            }
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{}";
        }
    }

    private String str(Object v) { return v == null ? "" : String.valueOf(v); }
    private String defaultStr(Object v, String d) { String s = str(v); return s.isBlank() ? d : s; }
    private String nvl(Object v) { return v == null ? "" : String.valueOf(v).replace(",", " "); }
    private Long asLong(Object v) { return v == null || String.valueOf(v).isBlank() ? null : Long.valueOf(String.valueOf(v)); }
    private int asInt(Object v, int d) { try { return v == null ? d : Integer.parseInt(String.valueOf(v)); } catch (Exception e) { return d; } }
    private BigDecimal asDecimal(Object v) { try { return v == null || String.valueOf(v).isBlank() ? BigDecimal.ZERO : new BigDecimal(String.valueOf(v)); } catch (Exception e) { return BigDecimal.ZERO; } }
    private LocalDate asDate(Object v) { try { return v == null || String.valueOf(v).isBlank() ? null : LocalDate.parse(String.valueOf(v).substring(0, 10)); } catch (Exception e) { return null; } }
}
