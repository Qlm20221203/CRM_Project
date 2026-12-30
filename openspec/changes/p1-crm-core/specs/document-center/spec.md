# Spec Delta

## Purpose

支持外贸单证从 PI 确认、客户资料归档到 CI/PL 导出的流程，保证编号规则可配置。

## ADDED Requirements

### Requirement: PI confirm and archive
系统 SHALL 允许创建 PI 草稿；确认 PI 时锁定 PI 号；下载客户文件夹包 ZIP 后视为归档完成，此后才可分配 CI/PL 编号。

#### Scenario: Confirm PI locks number
- **WHEN** 用户确认一份草稿 PI
- **THEN** 该 PI 状态变为已确认，PI 号不可再改

#### Scenario: Download archive package
- **WHEN** 用户下载已确认 PI 的客户文件夹包
- **THEN** 系统提供包含约定目录结构的 ZIP，并将该 PI 标记为已归档

### Requirement: CI and PL export
系统 SHALL 在 PI 归档后允许生成并导出 CI、PL 的 PDF 或表格文件。

#### Scenario: Export CI after archive
- **WHEN** 用户对已归档 PI 生成 CI
- **THEN** 系统分配 CI 编号并允许下载文件

### Requirement: Numbering rules
系统 SHALL 允许管理员保存 PI、CI 编号模板。

#### Scenario: Save numbering rule
- **WHEN** 管理员修改 PI 命名模板并保存
- **THEN** 后续新建 PI 按新模板生成编号
