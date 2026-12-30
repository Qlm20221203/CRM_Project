# OpenSpec 工作流说明

## 功能说明

OpenSpec 用来约束本 CRM 项目的 AI 开发过程：先写规格，再写代码。当前已完成 P1 核心变更计划 `p1-crm-core`，并落地了可运行的前后端。后续新功能仍应先形成一次 change，确认后再实现。

官方仓库：https://github.com/Fission-AI/OpenSpec

## 使用方法

1. 在 Cursor 中打开本项目。
2. 对 AI 说要做的功能，或使用技能：
   - `/openspec-explore`：先讨论，不写代码
   - `/openspec-propose`：生成变更计划
   - `/openspec-apply-change`：按任务清单实现
   - `/openspec-archive-change`：完成后归档
3. 计划文件在 `openspec/changes/<变更名>/`。
4. 完成后的正式规格在 `openspec/specs/`。

## 参数说明

| 项目 | 说明 |
| --- | --- |
| `openspec/config.yaml` | 项目级配置：语言、技术栈、合规约束、各文档规则 |
| `schema: spec-driven` | 默认流程：proposal → specs → design → tasks |
| `skillsScope: project` | 技能保存在本项目，便于一起带走 |
| `--tools cursor,grok` | 已为本机使用的 Cursor 和 Grok Build 完成配置 |
| `--language Chinese (zh-CN)` | 产出物使用简体中文，结构标题和 SHALL/MUST 保持英文 |

## 返回值说明

- `openspec --version`：打印 CLI 版本
- `openspec list`：列出进行中的变更；没有变更时提示为空
- `openspec doctor`：检查 OpenSpec 根目录是否正常
- propose 成功后：生成变更目录和 4 类计划文件，不修改业务代码
- apply 成功后：按 tasks 实现，并勾选已完成任务
- archive 成功后：规格合并进 `openspec/specs/`，变更移入 `openspec/changes/archive/`

## 注意事项

- 规划阶段禁止直接改业务代码。
- 必须先阅读设计文档、SQL、原型图，再写规格。
- WhatsApp / Facebook 遵守设计文档中的合规红线。
- 更新 CLI 后在项目根目录执行 `openspec update`。
- 安装或更新技能后需重启 Cursor。

## 修改历史

- 2026-12-22：首次安装并完成本地配置。
- 2026-12-22：完成 GlowKid CRM 本地实现，并补充启动与模块说明。
