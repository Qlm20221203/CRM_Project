# Spec Delta

## Purpose

提供统一客户档案，支持阶段流转、动态字段、关注、导入导出和跟进记录，作为后续订单与开发的基础。

## ADDED Requirements

### Requirement: Customer CRUD and filters
系统 SHALL 允许有权限的用户新建、编辑、筛选客户，筛选条件包括阶段、来源渠道和负责人。

#### Scenario: Create customer
- **WHEN** 用户填写公司名称并保存
- **THEN** 客户出现在列表中，默认阶段为线索

### Requirement: Follow-up records
系统 SHALL 允许为客户新增跟进，跟进方式包括邮件、WhatsApp、Facebook、电话、会议和展会。

#### Scenario: Add follow-up
- **WHEN** 用户为客户保存一条跟进并填写下次跟进日期
- **THEN** 客户详情可见该记录，且客户的下次跟进日期被更新

### Requirement: Import and export
系统 SHALL 支持按当前可见范围导出客户，并支持 CSV 导入客户。

#### Scenario: Export visible customers
- **WHEN** 业务员点击导出
- **THEN** 下载文件只包含该业务员可见客户

### Requirement: Favorite and dynamic fields
系统 SHALL 支持关注/取消关注客户，并保存行业动态字段。

#### Scenario: Toggle favorite
- **WHEN** 用户点击客户列表中的关注标记
- **THEN** 该客户关注状态切换并被保存
