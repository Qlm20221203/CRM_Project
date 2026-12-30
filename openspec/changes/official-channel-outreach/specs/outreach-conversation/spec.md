# Spec Delta

## Purpose

在官方接口或模拟模式下自动联系客户，保存聊天记录，并按发送、回复、退订进度更新线索状态。

## ADDED Requirements

### Requirement: Auto contact
系统 SHALL 在模拟或官方接口模式下，对到期的邮件、WhatsApp、Facebook 任务自动发送开发消息，并写入会话。个人号模式下社媒任务仍进入人工发送清单。

#### Scenario: Sequence auto send
- **WHEN** 客户被加入序列且首条邮件或社媒任务到期
- **THEN** 系统自动发出模拟开发消息，线索状态变为已联系

### Requirement: Conversation driven status
系统 SHALL 根据聊天进度更新线索状态：发出首条消息后为已联系，客户首次回复为已回复，继续往来为沟通中，退订或明确拒绝为无效。页面 SHALL 展示中文状态和最近聊天。

#### Scenario: Mock reply updates status
- **WHEN** 用户对已联系线索触发模拟客户回复
- **THEN** 线索状态变为已回复或沟通中，后续未执行任务停止，并通知业务员

### Requirement: Stop rules remain
系统 SHALL 继续执行频控、退订停止和回复停止。同一客户每天自动联系次数和全局每日上限保持可配置。

#### Scenario: Unsubscribe stops outreach
- **WHEN** 客户邮箱进入退订黑名单后仍有待发送任务
- **THEN** 这些任务被停止，不再自动联系
