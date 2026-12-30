# Spec Delta

## Purpose

在手工导入之外，通过找客任务和官方回调把潜在客户写入线索池，并按现有规则去重。

## ADDED Requirements

### Requirement: Keep manual import
系统 SHALL 继续支持手工录入和 CSV 导入线索。

#### Scenario: Manual lead still works
- **WHEN** 用户在线索池手工保存一条新线索
- **THEN** 该线索出现在列表中，状态为新线索

### Requirement: Finder task
系统 SHALL 允许已登录用户按关键词和渠道启动找客任务。模拟模式下，任务完成后写入演示线索。业务员、主管、管理员都可以启动找客，但只能看到自己权限范围内的后续客户数据。

#### Scenario: Mock finder creates leads
- **WHEN** 用户启动一次关键词为玩具进口商的模拟找客
- **THEN** 线索池新增来自 Facebook 或 WhatsApp 的演示线索

### Requirement: Webhook ingest
系统 SHALL 接收 Facebook / WhatsApp 回调。模拟模式下可由系统投递演示来信或广告线索。真实模式下必须校验回调后再入库。重复线索 MUST 被去重。

#### Scenario: Inbound message creates or updates lead
- **WHEN** 系统收到一条新的模拟客户来信
- **THEN** 对应线索被创建或更新，并留下会话记录
