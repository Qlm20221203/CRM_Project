# Spec Delta

## Purpose

提供可在本机启动的 CRM 运行骨架，让后续业务功能有统一的前后端、数据库和接口约定。

## ADDED Requirements

### Requirement: Local runtime ports
系统 SHALL 在后端 `8081`、前端 `5174` 提供本地访问，避免占用已被其他程序使用的 `8080` 和 `5173`。

#### Scenario: Start local services
- **WHEN** 开发者按说明启动后端和前端
- **THEN** 浏览器可通过 `http://localhost:5174` 打开系统登录页

### Requirement: Database bootstrap
系统 SHALL 使用 MySQL 数据库 `glowkid_crm`，并导入基础表、阶段、角色和演示账号。

#### Scenario: First start with empty database
- **WHEN** 管理员首次启动后端且数据库可连接
- **THEN** 系统具备可登录账号和基础字典数据

### Requirement: Unified API envelope
系统 SHALL 对业务接口返回统一结构，包含成功标记、提示信息和数据体。

#### Scenario: Successful query
- **WHEN** 已登录用户请求客户列表
- **THEN** 响应包含成功标记和列表数据
