# 运行骨架说明

## 功能说明

本模块负责让 GlowKid CRM 在本机跑起来：后端提供接口，前端提供页面，数据库保存业务数据。

## 使用方法

1. 启动 MySQL，确保能连接 `glowkid_crm`
2. 在 `backend` 目录执行 `mvn -DskipTests spring-boot:run`
3. 在 `frontend` 目录执行 `npm run dev`
4. 打开 http://localhost:5174

## 参数说明

| 配置 | 位置 | 默认值 | 说明 |
| --- | --- | --- | --- |
| 后端端口 | `backend/src/main/resources/application.yml` | 8081 | 避免占用 8080 |
| 前端端口 | `frontend/vite.config.ts` | 5174 | 避免占用 5173 |
| 数据库 | 同上 | `glowkid_crm`，用户 root，空密码 | 本机开发库 |
| 文件目录 | `crm.file-dir` | `../data/files` | 单证和归档包 |
| 邮件模式 | `crm.mail-mode` | MOCK | 不真实发信 |
| 画像模式 | `crm.ai-mode` | MOCK | 不调用大模型 |

## 返回值说明

- `GET /api/health` 返回 `{ "success": true, "data": { "status": "UP" } }`
- 业务接口统一返回 `success`、`message`、`data`

## 注意事项

- 必须使用 JDK 17，不能用系统默认的 Java 11
- Redis 未安装时系统仍可运行
- 启动脚本里的路径请按本机实际 JDK 和 MySQL 安装位置调整

## 修改历史

- 2026-12-22：建立前后端工程、数据库初始化和本地启动说明
