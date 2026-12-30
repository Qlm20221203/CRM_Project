# GlowKid 外贸 B2B CRM 客户管理系统

这是一个**还没开始写代码**的 CRM 项目。目前只有设计文档、数据库脚本和原型图。后续用 AI 开发时，统一按 **OpenSpec（规格驱动开发）** 来做：先把要做的事写成说明书，你看过同意后，再让 AI 写代码。

官方项目：[Fission-AI/OpenSpec](https://github.com/Fission-AI/OpenSpec)

---

## 一、这个项目现在有什么

| 文件 | 用途 |
| --- | --- |
| `外贸B2BCRM客户管理系统开发设计文档.docx` | 整体方案、技术栈、模块设计 |
| `schema.sql（数据库建表脚本）` | MySQL 建表脚本 |
| `index.html（系统原型图）` | 可在浏览器打开的页面原型 |
| `CRM产品文档澄清.zip` | 产品澄清材料 |
| `openspec/` | OpenSpec 规格与变更计划（开发过程中会逐渐充实） |
| `.agents/skills/` | 给 Cursor 等 AI 使用的 OpenSpec 工作流技能 |
| `.grok/skills/` | 给 Grok Build 使用的同一套技能 |

技术栈（来自设计文档）：Java 17 + Spring Boot 3.2 + Vue 3 + MySQL 8。

---

## 二、OpenSpec 是干什么的

可以把它理解成：**先写清楚要做什么，再动手做。**

如果直接跟 AI 说“帮我做客户管理”，AI 可能理解错、漏功能、或一次改太多。OpenSpec 要求每次改动都走这 5 步：

1. **想清楚**（explore）：先讨论，不写代码  
2. **写计划**（propose）：AI 生成提案、需求、设计、任务清单  
3. **你审核**：看计划对不对，不对就改计划  
4. **按计划开发**（apply）：AI 按任务清单写代码  
5. **归档**（archive）：做完后把结果记入正式规格，方便下次接着做  

这样做的好处：需求不会只留在聊天记录里，换一次对话、换一个 AI，也能接着按同一套说明书开发。

---

## 三、本机已经装好的内容

- 命令行工具：`openspec`（版本 2.4.2）
- 项目配置：`openspec/config.yaml`（已写入本 CRM 的资料位置、技术栈、合规要求和中文产出要求）
- AI 技能：已安装到本项目，Cursor / Grok 都能读到

如果新开的终端提示找不到 `openspec`，先**关掉终端再开一次**。仍不行时，把下面这个目录加到系统 PATH：

`C:\Users\aosom\AppData\Local\Programs\openspec`

安装或更新技能后，请**重启 Cursor**，让 AI 重新加载技能。

---

## 四、你怎么用（给不懂代码的人）

在 Cursor 对话框里，用中文直接说你想做什么即可。也可以输入斜杠命令。

### 1. 还没想清楚要做什么

对 AI 说：

```text
/openspec-explore 我想先做客户管理，但不确定第一期做到哪一步
```

这时 AI 只讨论、只看现有文档和原型，**不会写业务代码**。

### 2. 已经知道要做哪一块

```text
/openspec-propose 先做客户列表和客户详情
```

AI 会在 `openspec/changes/` 下新建一个文件夹，里面通常有：

- `proposal.md`：为什么做、做什么、不做什么  
- `specs/`：做成什么样才算完成  
- `design.md`：准备怎么做  
- `tasks.md`：一步一步的开发清单  

**这一步仍然不写业务代码。** 你先看这些文件，觉得不对就告诉 AI 改。

### 3. 计划确认后，再让 AI 开发

建议新开一个对话，再说：

```text
/openspec-apply-change
```

AI 会按 `tasks.md` 一项一项做，做完一项勾一项。

### 4. 全部做完后归档

```text
/openspec-archive-change
```

归档后，正式规格会更新到 `openspec/specs/`，这次的计划会移到 `openspec/changes/archive/`。

### 5. 不知道下一步干什么

```text
/openspec 我现在该做什么
```

---

## 五、建议的开发顺序

项目还没开工，建议按设计文档的节奏，一次只推进一小块：

1. 先搭项目骨架（后端、前端、数据库能跑起来）  
2. 登录、用户、角色权限  
3. 客户管理（对照原型里的“客户管理”）  
4. 跟进、订单与收款、单证  
5. 多渠道线索、画像、自动化序列  

每一块都单独走一遍：propose → 你确认 → apply → archive。

---

## 六、常用命令（可选）

在项目根目录打开终端：

```text
openspec --version          查看是否安装成功
openspec list               查看正在进行的变更
openspec list --specs       查看已经归档的正式规格
openspec doctor             检查本项目 OpenSpec 是否正常
```

---

## 七、注意事项

- 没有你确认的计划，不要让 AI 直接写一大堆业务代码。  
- 需求有冲突时，以你确认后的规格为准；规格应对照设计文档、SQL 和原型图。  
- WhatsApp / Facebook 前期只做“生成文案 + 人工发送”，不要做自动群发。  
- 本仓库目前还不是 Git 仓库。以后如果要用 Git 管理，把 `openspec/`、`.agents/skills/`、`.grok/skills/` 一起纳入版本管理，换电脑也能继续按同一套规范开发。  
- 升级 OpenSpec 后，在本项目根目录执行 `openspec update`，刷新技能文件。

---

## 八、修改记录

- 2026-12-22：安装 OpenSpec 2.4.2，并完成本地项目配置（Cursor + Grok Build，技能保存在项目内）。
