# Spec Delta

## Purpose

把邮件、Facebook、WhatsApp 的发送和找客能力封装成可切换通道，默认本地模拟，并为官方接口预留配置。

## ADDED Requirements

### Requirement: Switchable channel mode
系统 SHALL 支持 `MOCK`、`PERSONAL` 和 `OFFICIAL_API` 三种渠道模式。默认使用模拟模式。只有管理员可以切换模式或保存渠道配置。

#### Scenario: Default mock mode
- **WHEN** 系统首次启动且未配置真实密钥
- **THEN** 渠道模式为模拟，页面提示当前不会调用真实 Meta 或 SMTP

#### Scenario: Sales cannot switch mode
- **WHEN** 业务员尝试切换渠道模式
- **THEN** 系统拒绝该操作

### Requirement: Official API reservation
系统 SHALL 允许管理员保存 Facebook、WhatsApp 和企业邮箱的官方接口配置。未填写密钥时，官方模式仍回退到模拟发送，不得发起真实外部调用。

#### Scenario: Save reserved credentials
- **WHEN** 管理员在设置页保存空的官方接口配置
- **THEN** 配置被保存，系统继续以模拟方式完成发送

### Requirement: Compliance boundary
系统 MUST 只通过官方接口或本地模拟完成自动联系。系统 MUST NOT 使用爬虫、个人号协议或自动点击发送 WhatsApp / Facebook 消息。

#### Scenario: Personal mode fallback
- **WHEN** 渠道模式为个人号
- **THEN** WhatsApp / Facebook 任务只生成草稿，由业务员人工发送
