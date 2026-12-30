# Design

## Context

现有开发能力集中在线索池、模拟画像和序列调度。社媒步骤目前是 `MANUAL_DRAFT`，调度器只自动处理邮件。渠道设置只能改模式标记，没有找客、会话和 Webhook。详见 `proposal.md`。

## Goals / Non-Goals

**Goals:**
- 用适配器隔离模拟发送和官方接口。
- 找客、回调、自动联系、状态回写形成闭环。
- 页面能启动找客、查看聊天和中文状态。

**Non-Goals:**
- 不实现爬虫或个人号自动化。
- 不在无密钥时调用真实 Meta / SMTP。
- 不把 WhatsApp 做成陌生号码搜索引擎。

## Decisions

- 适配器接口统一为找客、发送、解析回调。原因：业务代码不依赖某一家 SDK。备选是直接在 `DevService` 里写 HTTP 调用，后续难切换。
- 默认 `crm.channel-mode=MOCK`。官方模式在密钥为空时回退模拟，避免验收被账号阻塞。
- 找客任务同步执行模拟采集，真实模式预留按关键词检索公共主页和读取广告线索。WhatsApp 找客只处理回调进来的会话，不搜索陌生号码。
- 新增 `dev_finder_job`、`dev_conversation`、`dev_message`。渠道账号表补充 `page_id`、`phone_number_id`、`webhook_secret`。
- Webhook 放在 `/api/public/webhooks/**`，模拟模式允许内部投递；真实模式校验密钥。
- 线索状态扩展为 `CONTACTED`、`REPLIED`、`IN_TALK`。列表继续按现有登录权限访问；会话查询跟随线索可见性。
- 序列在模拟/官方模式下把社媒步骤改为 `AUTO`；个人号模式保持 `MANUAL_DRAFT`。
- 前端线索池 5 秒刷新一次，用于看到状态变化。

## Risks / Trade-offs

- [官方接口能力被误解成全网搜客] → 页面和文档写明 Facebook 以主页/广告线索为主，WhatsApp 以会话回调为主。
- [已有库表不会因 `CREATE TABLE IF NOT EXISTS` 自动加列] → 启动时执行兼容性补列。
- [模拟回复与真实回调并存] → 统一走同一套入库和状态机。

## Migration Plan

1. 启动后端时自动建新表并补列。
2. 默认模拟模式，无需改账号即可试用。
3. 回滚时切回个人号模式，旧的人工发送清单仍可用。

## Open Questions

- 真实 Meta 应用编号、主页令牌和 WhatsApp 电话号码 ID 待用户后续提供。
