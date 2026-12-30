package com.glowkid.crm.controller;

import com.glowkid.crm.common.ApiResponse;
import com.glowkid.crm.common.UserContext;
import com.glowkid.crm.service.AuthService;
import com.glowkid.crm.service.CrmService;
import com.glowkid.crm.service.DevService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * CRM 统一接口入口。
 */
@RestController
@RequestMapping("/api")
public class ApiController {
    private final AuthService authService;
    private final CrmService crmService;
    private final DevService devService;
    private final com.glowkid.crm.service.OutreachService outreachService;

    public ApiController(AuthService authService, CrmService crmService, DevService devService,
                         com.glowkid.crm.service.OutreachService outreachService) {
        this.authService = authService;
        this.crmService = crmService;
        this.devService = devService;
        this.outreachService = outreachService;
    }

    @GetMapping("/health")
    public ApiResponse<Map<String, String>> health() {
        return ApiResponse.ok(Map.of("status", "UP"));
    }

    @PostMapping("/auth/login")
    public ApiResponse<Map<String, Object>> login(@RequestBody Map<String, String> body) {
        return ApiResponse.ok(authService.login(body.get("username"), body.get("password")));
    }

    @GetMapping("/auth/me")
    public ApiResponse<?> me() {
        return ApiResponse.ok(authService.loadLoginUser(UserContext.userId()));
    }

    @GetMapping("/crm/dashboard")
    public ApiResponse<?> dashboard() {
        return ApiResponse.ok(crmService.dashboard());
    }

    @GetMapping("/crm/customers")
    public ApiResponse<?> customers(@RequestParam(required = false) String stage,
                                    @RequestParam(required = false) String source,
                                    @RequestParam(required = false) Long ownerId,
                                    @RequestParam(required = false) String keyword,
                                    @RequestParam(defaultValue = "1") int page,
                                    @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(crmService.listCustomers(stage, source, ownerId, keyword, page, size));
    }

    @GetMapping("/crm/customers/{id}")
    public ApiResponse<?> customer(@PathVariable Long id) {
        return ApiResponse.ok(crmService.getCustomer(id));
    }

    @PostMapping("/crm/customers")
    public ApiResponse<?> saveCustomer(@RequestBody Map<String, Object> body) {
        return ApiResponse.ok(crmService.saveCustomer(body));
    }

    @PostMapping("/crm/customers/{id}/favorite")
    public ApiResponse<?> favorite(@PathVariable Long id) {
        crmService.toggleFavorite(id);
        return ApiResponse.ok(true);
    }

    @PostMapping("/crm/customers/{id}/follow-ups")
    public ApiResponse<?> follow(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        crmService.addFollowUp(id, body);
        return ApiResponse.ok(true);
    }

    @GetMapping("/crm/customers/export")
    public ResponseEntity<byte[]> exportCustomers() {
        byte[] bytes = crmService.exportCustomers().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=customers.csv")
                .contentType(MediaType.TEXT_PLAIN)
                .body(bytes);
    }

    @PostMapping("/crm/customers/import")
    public ApiResponse<?> importCustomers(@RequestParam("file") MultipartFile file) throws Exception {
        return ApiResponse.ok(crmService.importCustomers(file));
    }

    @GetMapping("/crm/orders")
    public ApiResponse<?> orders() {
        return ApiResponse.ok(crmService.listOrders());
    }

    @PostMapping("/crm/orders")
    public ApiResponse<?> saveOrder(@RequestBody Map<String, Object> body) {
        return ApiResponse.ok(crmService.saveOrder(body));
    }

    @PostMapping("/crm/orders/{id}/eta")
    public ApiResponse<?> eta(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        crmService.updateEta(id, body);
        return ApiResponse.ok(true);
    }

    @PostMapping("/crm/orders/{id}/ship-apply")
    public ApiResponse<?> shipApply(@PathVariable Long id) {
        crmService.applyShip(id);
        return ApiResponse.ok(true);
    }

    @PostMapping("/crm/orders/{id}/ship-approve")
    public ApiResponse<?> shipApprove(@PathVariable Long id) {
        crmService.approveShip(id);
        return ApiResponse.ok(true);
    }

    @GetMapping("/crm/payments")
    public ApiResponse<?> payments() {
        return ApiResponse.ok(crmService.listPayments());
    }

    @PostMapping("/crm/payments")
    public ApiResponse<?> addPayment(@RequestBody Map<String, Object> body) {
        crmService.addPayment(body);
        return ApiResponse.ok(true);
    }

    @GetMapping("/crm/pis")
    public ApiResponse<?> pis() {
        return ApiResponse.ok(crmService.listPi());
    }

    @PostMapping("/crm/pis")
    public ApiResponse<?> createPi(@RequestBody Map<String, Object> body) {
        return ApiResponse.ok(crmService.createPi(body));
    }

    @PostMapping("/crm/pis/{id}/confirm")
    public ApiResponse<?> confirmPi(@PathVariable Long id) {
        crmService.confirmPi(id);
        return ApiResponse.ok(true);
    }

    @PostMapping("/crm/pis/{id}/archive")
    public ResponseEntity<byte[]> archivePi(@PathVariable Long id) throws Exception {
        byte[] zip = crmService.archivePi(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=customer-pack.zip")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(zip);
    }

    @PostMapping("/crm/pis/{id}/docs/{type}")
    public ApiResponse<?> genDoc(@PathVariable Long id, @PathVariable String type) throws Exception {
        return ApiResponse.ok(crmService.generateDoc(id, type.toUpperCase()));
    }

    @GetMapping("/crm/documents")
    public ApiResponse<?> documents() {
        return ApiResponse.ok(crmService.listDocs());
    }

    @GetMapping("/sys/settings")
    public ApiResponse<?> settings() {
        return ApiResponse.ok(crmService.settings());
    }

    @PostMapping("/sys/company")
    public ApiResponse<?> company(@RequestBody Map<String, Object> body) {
        crmService.saveCompany(body);
        return ApiResponse.ok(true);
    }

    @PostMapping("/sys/doc-rule")
    public ApiResponse<?> docRule(@RequestBody Map<String, Object> body) {
        crmService.saveDocRule(body);
        return ApiResponse.ok(true);
    }

    @PostMapping("/sys/fields")
    public ApiResponse<?> fields(@RequestBody Map<String, Object> body) {
        crmService.saveField(body);
        return ApiResponse.ok(true);
    }

    @PostMapping("/sys/users")
    public ApiResponse<?> users(@RequestBody Map<String, Object> body) {
        crmService.saveUser(body);
        return ApiResponse.ok(true);
    }

    @GetMapping("/sys/notices")
    public ApiResponse<?> notices() {
        return ApiResponse.ok(crmService.notices());
    }

    @GetMapping("/sys/users-lite")
    public ApiResponse<?> usersLite() {
        return ApiResponse.ok(crmService.usersLite());
    }

    @GetMapping("/dev/leads")
    public ApiResponse<?> leads(@RequestParam(required = false) String channel, @RequestParam(required = false) String status) {
        return ApiResponse.ok(devService.listLeads(channel, status));
    }

    @PostMapping("/dev/leads")
    public ApiResponse<?> createLead(@RequestBody Map<String, Object> body) {
        return ApiResponse.ok(devService.createLead(body));
    }

    @PostMapping("/dev/leads/import")
    public ApiResponse<?> importLeads(@RequestParam("file") MultipartFile file) throws Exception {
        return ApiResponse.ok(devService.importLeads(file));
    }

    @PostMapping("/dev/leads/{id}/analyze")
    public ApiResponse<?> analyzeLead(@PathVariable Long id) {
        return ApiResponse.ok(devService.analyzeLead(id));
    }

    @PostMapping("/dev/leads/{id}/assign")
    public ApiResponse<?> assign(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        devService.assignLead(id, Long.valueOf(String.valueOf(body.get("ownerId"))));
        return ApiResponse.ok(true);
    }

    @PostMapping("/dev/leads/{id}/convert")
    public ApiResponse<?> convert(@PathVariable Long id) {
        return ApiResponse.ok(devService.convertLead(id));
    }

    @GetMapping("/dev/profiles/{customerId}")
    public ApiResponse<?> profile(@PathVariable Long customerId) {
        return ApiResponse.ok(devService.profile(customerId));
    }

    @PostMapping("/dev/profiles/{customerId}/analyze")
    public ApiResponse<?> analyzeCustomer(@PathVariable Long customerId) {
        return ApiResponse.ok(devService.analyzeCustomer(customerId));
    }

    @GetMapping("/dev/drafts/{customerId}")
    public ApiResponse<?> draft(@PathVariable Long customerId, @RequestParam(defaultValue = "EMAIL") String channel) {
        return ApiResponse.ok(devService.generateDraft(customerId, channel));
    }

    @GetMapping("/dev/sequences")
    public ApiResponse<?> sequences() {
        return ApiResponse.ok(devService.listSequences());
    }

    @PostMapping("/dev/sequences")
    public ApiResponse<?> createSeq(@RequestBody Map<String, Object> body) {
        return ApiResponse.ok(devService.createSequence(body));
    }

    @PostMapping("/dev/sequences/{id}/enroll")
    public ApiResponse<?> enroll(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        devService.enroll(id, Long.valueOf(String.valueOf(body.get("customerId"))));
        return ApiResponse.ok(true);
    }

    @GetMapping("/dev/outreach/manual")
    public ApiResponse<?> manual() {
        return ApiResponse.ok(devService.pendingManual());
    }

    @PostMapping("/dev/outreach/{id}/manual-sent")
    public ApiResponse<?> manualSent(@PathVariable Long id) {
        devService.markManualSent(id);
        return ApiResponse.ok(true);
    }

    @PostMapping("/dev/outreach/{id}/mock-reply")
    public ApiResponse<?> mockReply(@PathVariable Long id) {
        devService.mockReply(id);
        return ApiResponse.ok(true);
    }

    @GetMapping("/dev/stats/funnel")
    public ApiResponse<?> funnel() {
        return ApiResponse.ok(devService.funnel());
    }

    @GetMapping("/dev/stats/export")
    public ResponseEntity<byte[]> exportReport() {
        byte[] bytes = devService.exportReport().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=crm-report.csv")
                .contentType(MediaType.TEXT_PLAIN)
                .body(bytes);
    }

    @GetMapping("/dev/profiles/{customerId}/similar")
    public ApiResponse<?> similar(@PathVariable Long customerId) {
        return ApiResponse.ok(devService.similarCustomers(customerId));
    }

    @PostMapping("/dev/channels/mode")
    public ApiResponse<?> mode(@RequestBody Map<String, String> body) {
        devService.saveChannelMode(body.get("mode"));
        return ApiResponse.ok(true);
    }

    @GetMapping("/dev/channels/runtime")
    public ApiResponse<?> channelRuntime() {
        return ApiResponse.ok(outreachService.channelRuntime());
    }

    @PostMapping("/dev/channels/config")
    public ApiResponse<?> channelConfig(@RequestBody Map<String, Object> body) {
        outreachService.saveChannelConfig(body);
        return ApiResponse.ok(true);
    }

    @PostMapping("/dev/finder")
    public ApiResponse<?> finder(@RequestBody Map<String, Object> body) {
        return ApiResponse.ok(outreachService.runFinder(body));
    }

    @GetMapping("/dev/finder")
    public ApiResponse<?> finderJobs() {
        return ApiResponse.ok(outreachService.listJobs());
    }

    @GetMapping("/dev/leads/{id}/messages")
    public ApiResponse<?> leadMessages(@PathVariable Long id) {
        return ApiResponse.ok(outreachService.listMessages(id));
    }

    @PostMapping("/dev/leads/{id}/mock-inbound")
    public ApiResponse<?> mockInbound(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        String content = body == null ? null : body.get("content");
        return ApiResponse.ok(outreachService.mockInbound(id, content));
    }

    @PostMapping("/public/unsubscribe")
    public ApiResponse<?> unsubscribe(@RequestBody Map<String, String> body) {
        devService.unsubscribe(body.get("email"));
        return ApiResponse.ok(true);
    }

    @GetMapping("/public/webhooks/{channel}")
    public String verifyWebhook(@PathVariable String channel,
                                @RequestParam(name = "hub.challenge", required = false) String challenge,
                                @RequestParam(name = "hub.verify_token", required = false) String verifyToken) {
        outreachService.assertWebhookAllowed(channel.toUpperCase(), verifyToken);
        return challenge == null ? "ok" : challenge;
    }

    @PostMapping("/public/webhooks/{channel}")
    public ApiResponse<?> webhook(@PathVariable String channel,
                                  @RequestHeader(name = "X-Webhook-Secret", required = false) String secret,
                                  @RequestBody Map<String, Object> body) {
        outreachService.assertWebhookAllowed(channel.toUpperCase(), secret);
        return ApiResponse.ok(outreachService.ingestInbound(channel.toUpperCase(), body));
    }
}
