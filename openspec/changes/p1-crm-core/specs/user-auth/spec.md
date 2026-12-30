# Spec Delta

## Purpose

保证只有登录用户能进入系统，并按管理员、业务主管、业务员限制可见数据和可执行操作。

## ADDED Requirements

### Requirement: Login with username and password
系统 SHALL 允许启用状态的用户使用账号密码登录，并在成功后进入业务页面。

#### Scenario: Valid login
- **WHEN** 用户输入正确的 `admin` 和 `admin123`
- **THEN** 系统进入概览页并显示当前用户姓名

#### Scenario: Invalid login
- **WHEN** 用户输入错误密码
- **THEN** 系统拒绝登录并提示账号或密码不正确

### Requirement: Role based data scope
系统 SHALL 按角色过滤业务数据：业务员仅本人，主管本部门，管理员全部。

#### Scenario: Sales sees own customers
- **WHEN** 业务员打开客户管理
- **THEN** 列表只包含负责人为自己的客户

#### Scenario: Manager sees department customers
- **WHEN** 业务主管打开客户管理
- **THEN** 列表包含本部门业务员负责的客户

#### Scenario: Admin sees all customers
- **WHEN** 管理员打开客户管理
- **THEN** 列表包含全部客户

### Requirement: Audit key operations
系统 SHALL 记录登录及客户、订单、单证等关键写操作。

#### Scenario: Create customer is audited
- **WHEN** 已登录用户新建客户成功
- **THEN** 审计记录中出现该操作人和客户标识
