# Spec Delta

## Purpose

让用户登录后立刻看到客户、订单、待收款和待跟进情况，便于安排当天工作。

## ADDED Requirements

### Requirement: Overview metrics
系统 SHALL 在概览页展示客户总数、进行中订单、待收款金额和到期待跟进客户，且统计结果遵循当前用户数据权限。

#### Scenario: Sales dashboard is scoped
- **WHEN** 业务员打开概览
- **THEN** 统计数字只基于该业务员可见的客户和订单

### Requirement: Follow-up and payment reminders
系统 SHALL 列出今日到期跟进客户和待收款/逾期款项。

#### Scenario: Due follow-up appears
- **WHEN** 某可见客户的下次跟进日期为今天
- **THEN** 该客户出现在“该跟的客户”列表中
