# Design

## Context

项目目前只有澄清资料，没有业务代码。P1 需要同时建立运行骨架和核心业务。详见 `proposal.md`。本机 Java 为 11，需使用 JDK 17；MySQL 服务已安装但可能未启动；Redis 可能缺失。

## Goals / Non-Goals

**Goals:**
- 前后端分离，页面结构对齐原型的概览、客户、订单、单证、设置。
- 数据权限在服务端强制过滤，不依赖前端隐藏。
- 表结构以现有 SQL 为基础，补齐原型需要但 SQL 缺失的表。

**Non-Goals:**
- 不在 P1 实现线索池、画像、序列、真实邮件和大模型。
- 不强制本机安装 RabbitMQ、XXL-JOB、MinIO、Kubernetes。

## Decisions

- 后端使用 Java 17 + Spring Boot 3.2 + MyBatis-Plus + Spring Security JWT。原因：与设计文档一致。备选 Node 后端会偏离已确认技术栈。
- 前端使用 Vue 3 + Vite + TypeScript + Element Plus。页面布局参考原型的侧栏和卡片，不直接复用原型里的演示脚本。
- 主键由后端生成雪花风格长整型，兼容现有 `BIGINT` 主键设计。
- 文件先存本地 `data/files`，通过统一存储接口预留以后切换 MinIO。
- Redis 可用则缓存登录令牌；不可用时降级内存缓存，保证单机可运行。
- 跟进方式取 SQL 与原型并集：EMAIL/WHATSAPP/FACEBOOK/PHONE/MEETING/EXHIBITION。
- 订单状态以 SQL 为准；延误不单独落库，按 ETA 过期计算。
- 主管数据范围按“本部门”执行。
- 接口前缀 `/api`，登录 `POST /api/auth/login`，客户 `/api/crm/customers`，订单 `/api/crm/orders`，单证 `/api/crm/documents`。

## Risks / Trade-offs

- [本机缺少 JDK 17 或 MySQL 未启动] → 启动前检查并给出明确安装/启动步骤。
- [Redis 未安装] → 内存降级，单机可用，重启后需重新登录。
- [一次交付页面较多] → 先保证主流程可走通，列表和表单对照原型字段。

## Migration Plan

1. 安装或启用 JDK 17，启动 MySQL，创建数据库。
2. 执行扩展后的初始化 SQL。
3. 启动后端 8081、前端 5174。
4. 回滚时停止服务并保留数据库备份文件。

## Open Questions

- 真实 SMTP、大模型账号待 P2 以后再配置，不影响 P1。
