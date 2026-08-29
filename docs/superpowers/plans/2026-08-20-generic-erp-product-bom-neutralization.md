# 通用 ERP 产品/BOM中性化计划状态

**状态：** 已被完成计划接管，保留为决策摘要，不再单独执行。

## 已确认方向

- 保持 `/api/boms`、`bom:*`、`/catalog/items` 和 `/production/boms` 外部契约不变。
- 数据库统一使用 `product_bom`、`product_bom_item`。
- Java 与 TypeScript 统一使用 `ProductBom` 语义。
- 物品类型统一为成品、原材料、零部件、辅料与耗材、包装材料、其他物料六类。
- 销售明细保存八项产品快照；历史空快照仅在兼容路径回退当前主数据。
- Mock、H2 与 MySQL 初始化结构和校验语义保持一致。

## 迁移门禁

本机 Compose 开发 MySQL 的只读 Flyway 历史查询返回 V3 记录 0 行，实施分支固定为 `V3_NOT_APPLIED`。本轮只修改代码与测试，不执行持久 migration、DDL、数据修复、部署或远程操作。

## 后续依据

完整任务、验证命令和交付标准见：

- `docs/superpowers/plans/2026-08-20-generic-erp-product-bom-completion.md`
- `docs/audits/2026-08-20-generic-product-bom-migration-decision.md`
- `docs/audits/2026-08-20-generic-product-bom-verification.md`
