# Spec Delta

## Purpose

让管理员维护用户、角色、客户字段、销售阶段和公司单证抬头，保证系统可配置而不必改代码。

## ADDED Requirements

### Requirement: User and role management
系统 SHALL 允许管理员创建、停用用户并分配角色；业务员和主管 MUST NOT 管理用户。

#### Scenario: Admin creates sales user
- **WHEN** 管理员新建业务员账号
- **THEN** 该账号可登录且只能看到自己的客户

#### Scenario: Sales cannot open user admin
- **WHEN** 业务员访问用户管理
- **THEN** 系统拒绝该操作

### Requirement: Field and stage settings
系统 SHALL 允许管理员启用或调整客户动态字段和销售阶段显示名。

#### Scenario: Add dynamic field
- **WHEN** 管理员新增一个客户动态字段
- **THEN** 新建客户表单出现该字段

### Requirement: Company letterhead
系统 SHALL 允许管理员维护公司抬头信息，供单证导出使用。

#### Scenario: Save letterhead
- **WHEN** 管理员保存公司名称和地址
- **THEN** 之后导出的 PI 使用该抬头
