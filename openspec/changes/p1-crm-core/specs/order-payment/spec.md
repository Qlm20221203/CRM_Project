# Spec Delta

## Purpose

管理订单从生产到收款的过程，让业务员登记收款、主管审批发货，并及时发现逾期款项。

## ADDED Requirements

### Requirement: Order lifecycle
系统 SHALL 支持新建订单、维护明细、调整预计完工日期，并按生产中、待发货、发货中、已审批、已收货、已完成流转。预计完工日期已过且仍未完成时，页面 SHALL 显示延误提示。

#### Scenario: Create order
- **WHEN** 用户选择客户并填写金额和明细后保存
- **THEN** 订单出现在订单列表，状态为生产中

### Requirement: Payment records
系统 SHALL 支持登记收款，并计算已收、待收和逾期笔数。

#### Scenario: Register payment
- **WHEN** 用户为订单登记一笔收款
- **THEN** 该订单已收金额增加，待收金额相应减少

### Requirement: Shipping approval
系统 SHALL 允许业务员申请发货，业务主管或管理员审批通过后订单进入可发货后续状态。

#### Scenario: Sales cannot self-approve
- **WHEN** 业务员尝试审批自己提交的发货申请
- **THEN** 系统拒绝该操作

#### Scenario: Manager approves shipment
- **WHEN** 主管审批通过发货申请
- **THEN** 订单发货状态更新并留下审批人和时间
