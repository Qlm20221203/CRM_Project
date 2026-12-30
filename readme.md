# GlowKid CRM 客户管理系统

这是一套给外贸公司用的客户管理系统。你可以在电脑上登录后，管理客户、跟进、报价单、订单收款和出口单证，也可以处理线索、客户画像和自动化开发序列。

当前大模型、邮件和 Facebook / WhatsApp 官方接口都默认本地模拟，不会产生真实发送费用。没有真实密钥时，系统不会调用外部接口。

## 你能做什么

- 登录后按角色看数据：业务员只看自己的客户，主管看本部门，管理员看全部
- 管理客户档案、跟进记录、关注和 CSV 导入导出
- 生成 PI、确认后下载客户文件夹包，再导出 CI / PL
- 登记订单和分期收款，调整预计完工日期，申请发货并由主管审批
- 手工或 CSV 导入线索，也可以启动找客任务自动写入线索池
- 把客户加入培育序列：模拟/官方模式下自动发开发消息，并按聊天进度更新线索状态
- 个人号模式仍保留，社媒可改回人工发送
- 查看效果看板并导出报表
- 切换中英文菜单，窄屏下也能打开主要页面

## 默认账号

| 账号 | 密码 | 角色 | 能看到的数据 |
| --- | --- | --- | --- |
| admin | admin123 | 管理员 | 全部 |
| manager | admin123 | 业务主管 | 本部门 |
| sales | admin123 | 业务员 | 仅本人 |
| sales2 | admin123 | 业务员 | 仅本人 |

## 本机环境

- JDK 17（本机已安装 Temurin 17）
- Maven 3.8+
- Node.js 18+
- MySQL 8，库名 `glowkid_crm`
- Redis 可选。本机没有 Redis 时，系统仍可单机运行，重启后需要重新登录

本项目使用：

- 后端：http://localhost:8081
- 前端：http://localhost:5174

## 启动方法

### 1. 启动 MySQL

如果系统服务里的 MySQL 起不来，可以用项目自带数据目录启动：

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysqld.exe" --datadir="D:\CRM_Project\data\mysql" --port=3306
```

首次使用时，如果还没有初始化过数据目录：

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysqld.exe" --initialize-insecure --datadir="D:\CRM_Project\data\mysql"
```

然后创建数据库：

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe" -uroot -e "CREATE DATABASE IF NOT EXISTS glowkid_crm DEFAULT CHARACTER SET utf8mb4;"
```

后端启动时会自动建表并写入演示账号。

### 2. 启动后端

```powershell
cd backend
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot"
$env:Path = "$env:JAVA_HOME\bin;" + $env:Path
mvn -DskipTests spring-boot:run
```

看到 `Started GlowkidCrmApplication` 后，打开 http://localhost:8081/api/health ，应返回成功。

### 3. 启动前端

```powershell
cd frontend
npm install
npm run dev
```

浏览器打开 http://localhost:5174 ，用上面的默认账号登录。

## 推荐试用流程

1. 用 `admin / admin123` 登录
2. 打开“客户管理”，新建客户并写一条跟进
3. 打开“单证生成”，生成并确认 PI，下载归档包，再生成 CI / PL
4. 打开“订单与收款”，新建订单并登记收款
5. 打开“多渠道线索池”，可手工录入，也可点“启动找客”
6. 把线索转成客户后，打开“自动化序列”加入客户，系统会自动发出模拟开发消息
7. 在线索池点“回复”，确认状态变为已回复或沟通中
8. 用 `sales / admin123` 再登录一次，确认只能看到自己的客户

## 主要页面

| 页面 | 作用 |
| --- | --- |
| 概览 | 客户数、进行中订单、待收款、待跟进 |
| 客户管理 | 建档、筛选、关注、跟进、导入导出 |
| 订单与收款 | 下单、改 ETA、收款、发货申请和审批 |
| 单证生成 | PI 确认、客户文件夹包、CI / PL |
| 多渠道线索池 | 录入、导入、找客、分析、分配、转客户、查看聊天 |
| 客户画像 | 模拟摘要、标签、意向分、开发信草稿、相似客户 |
| 自动化序列 | 加入序列、自动联系、模拟回复 |
| 效果看板 | 漏斗、渠道回复、报表导出 |
| 系统设置 | 公司抬头、编号规则、字段、用户、渠道模式 |

## 接口说明

所有业务接口前缀为 `/api`，成功时返回：

```json
{ "success": true, "message": "ok", "data": {} }
```

登录：`POST /api/auth/login`，参数 `username`、`password`，返回 `token` 和用户信息。之后请求头带 `Authorization: Bearer <token>`。

常用接口：

- `GET /api/crm/dashboard` 概览
- `GET/POST /api/crm/customers` 客户列表和保存
- `POST /api/crm/customers/{id}/follow-ups` 跟进
- `GET/POST /api/crm/orders` 订单
- `POST /api/crm/payments` 收款
- `POST /api/crm/pis` 生成 PI
- `GET /api/dev/leads` 线索
- `POST /api/dev/finder` 启动找客
- `GET /api/dev/leads/{id}/messages` 查看聊天
- `POST /api/dev/leads/{id}/mock-inbound` 模拟客户回复
- `GET /api/dev/stats/funnel` 效果看板
- `GET /api/dev/stats/export` 导出报表

更细的模块说明在 `doc/` 目录。

## 注意事项

- 不要把真实邮箱密码、Meta 密钥或大模型密钥写进代码。当前默认是模拟模式
- 只走官方接口或本地模拟，不使用爬虫或个人号自动群发
- WhatsApp 官方接口不能搜索陌生个人号；Facebook 找客以公共主页和广告线索为主
- 开发信带退订说明；客户退订后进入黑名单，序列会停止
- 同一客户每天最多自动联系 1 次，全局每天最多 200 次
- 文件保存在 `data/files`
- 资料原文在 `CRM产品文档澄清/`

## 修改记录

- 2026-12-22：完成本地可运行的 GlowKid CRM，覆盖登录权限、客户订单单证、线索画像、自动化序列和报表导出
- 2026-12-22：增加模拟官方接口找客、自动联系、聊天记录和线索状态回写
