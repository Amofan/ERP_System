# 销售订单成品选择决策

## 决策

- 日期：2026-08-28
- 决策人：项目负责人（用户）
- 结果：采用 2026-08-28 收口计划 Task 2 的分支 A；销售订单仅允许选择可销售的成品。
- 明确排除：原材料、零部件、辅料与耗材、包装材料、其他物料均不得出现在销售订单的产品选择器中，也不得作为销售订单明细提交。

## 与原总计划的文字偏离

2026-08-14 总计划 Task 5 Step 2 的原文要求为：

> 挂载 `RecordDrawer`，打开新增销售订单时断言调用 `customers` 和 `products`；请求失败时显示字段级错误和重试按钮，不提交空 ID。

当前契约将该销售明细查询键从通用 `products` 明确收窄为 `finished-products`。这是已确认的领域规则调整，不修改历史总计划或其复选框。

## 代码与接口依据

- `erp-web/src/components/common/RecordDrawer.vue` 在销售订单有明细时加载 `customers` 与 `finished-products`，选择器展示“仅显示可销售的成品”。
- `GET /api/lookups/finished-products` 由 `LookupController.finishedProducts` 提供；`LookupServiceImpl.finishedProducts` 只返回 `item_type = 'FINISHED_GOOD'` 且未停用的库存项。
- `SalesOrderServiceImpl.validate` 在服务端再次拒绝非 `FINISHED_GOOD` 或已停用的明细，返回“销售订单只能选择启用的成品”。因此即使绕过前端，原材料和其他生产物料也不能形成有效销售订单。

## 兼容性影响与验证

此前依赖通用 `products` 选择原材料或其他生产物料的前端调用不再符合销售订单契约；应使用采购、生产或 BOM 流程处理这些物料。`erp-web/tests/record-drawer.test.ts` 覆盖销售抽屉请求 `finished-products`、不请求 `products`、只显示成品且不显示原材料，以及字段级查询失败重试与空 ID 提交保护。

本记录仅确认销售订单产品选择的领域语义，不改变销售单价仍由用户输入的既有规则。
