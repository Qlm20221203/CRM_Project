# Proposal

## Why

当前只有设计文档、建表脚本和前端原型，业务数据无法多人共用，也无法登录和控权。需要先落地可本地运行的 CRM 核心，让团队能完成“登录 → 客户跟进 → PI → 订单收款 → 单证”闭环。

参考资料：`CRM产品文档澄清/外贸B2BCRM客户管理系统开发设计文档.docx`、`CRM产品文档澄清/schema.sql（数据库建表脚本）`、`CRM产品文档澄清/index.html（系统原型图）`。

## What Changes

- 新增本地可运行的前后端工程骨架，后端端口 8081，前端端口 5174。
- 新增登录、JWT 鉴权、三角色数据权限和操作审计。
- 新增概览、客户管理、跟进、订单收款、单证生成和系统设置中的用户/字段/阶段/公司单证。
- 按已确认默认值扩展数据库：补公司抬头、编号规则、附件、通知、备份等表。
- 本次不做线索池、画像、自动化序列、真实 SMTP、真实大模型、Meta 官方 API。

## Capabilities

### New Capabilities

- `runtime-scaffold`: 本地运行环境、工程骨架、数据库初始化与统一接口约定。
- `user-auth`: 登录、角色权限、数据范围和审计。
- `dashboard`: 业务概览统计与待办提醒。
- `customer-management`: 客户档案、动态字段、阶段、关注、导入导出和跟进。
- `order-payment`: 订单生命周期、收款登记、ETA 调整、发货审批和逾期提醒。
- `document-center`: PI 确认、客户文件夹包、CI/PL 导出和编号规则。
- `system-admin`: 用户权限、字段阶段、公司抬头和基础设置。

### Modified Capabilities

- （无，当前尚无正式规格）

## Impact

- 新增 `backend/`、`frontend/`、扩展后的 SQL 脚本和模块文档。
- 依赖 JDK 17、MySQL 8；Redis 用于登录缓存，若本机暂不可用则降级为内存缓存并在文档中说明。
- 默认账号：`admin/admin123`、`manager/admin123`、`sales/admin123`、`sales2/admin123`。
