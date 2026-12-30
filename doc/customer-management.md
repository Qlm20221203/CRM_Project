# 客户管理说明

## 功能说明

客户管理用于保存海外客户档案，记录跟进，并按角色控制谁能看到哪些客户。

## 使用方法

1. 登录后打开“客户管理”
2. 可按阶段、来源、关键词筛选
3. 点击“新建客户”填写公司、国家、来源、联系人和邮箱
4. 点击“跟进”记录本次沟通，并填写下次跟进日期
5. 可导入或导出 CSV

## 参数说明

| 字段 | 说明 |
| --- | --- |
| company | 公司名称，必填 |
| country | 国家 |
| sourceChannel | 来源：EMAIL / WHATSAPP / FACEBOOK / EXHIBITION |
| stage | 阶段：LEAD / INTENT / QUOTED / SAMPLE / WON / LOST，新建默认 LEAD |
| contactName / email | 主联系人 |
| nextFollowAt | 下次跟进日期 |
| channel | 跟进方式：EMAIL / WHATSAPP / FACEBOOK / PHONE / MEETING / EXHIBITION |
| content | 跟进内容，必填 |

## 返回值说明

- 列表返回 `total` 和 `records`
- 保存客户返回客户编号
- 导出返回 CSV 文件，范围与当前账号可见客户一致

## 权限说明

- 业务员只能看自己负责的客户
- 主管可以看本部门客户
- 管理员可以看全部客户

## 注意事项

- 一个客户目前只保存一个主联系人
- 新建客户后会写入操作审计
- 保存跟进后，客户的下次跟进日期会一起更新

## 修改历史

- 2026-12-22：完成客户档案、筛选、关注、跟进和导入导出
