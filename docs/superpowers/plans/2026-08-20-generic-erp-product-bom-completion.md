# 通用 ERP 产品/BOM完成计划

**状态：** 已完成，2026-08-26 的回归与证据收口由 `docs/superpowers/plans/2026-08-26-product-bom-regression-and-plan-closure.md` 承接。
**目标：** 将产品主数据、BOM、销售快照、Mock/真实接口和自动化验收统一为通用制造 ERP 契约。

> **文档状态（2026-08-26）：** 本文是已完成的实施计划，不再作为独立待办。后续精确的数值、409 和错误文本回归见收口计划及 `docs/audits/2026-08-26-generic-product-bom-gap-closure-verification.md`。

## 固定契约

- API：`/api/boms`
- 权限：`bom:list`、`bom:create`、`bom:update`、`bom:activate`、`bom:archive`
- 路由：`/catalog/items`、`/production/boms`
- 表：`product_bom`、`product_bom_item`
- 状态：`DRAFT`、`ACTIVE`、`ARCHIVED`
- 物品类型：`FINISHED_GOOD`、`RAW_MATERIAL`、`COMPONENT`、`CONSUMABLE`、`PACKAGING`、`OTHER_MATERIAL`
- 销售快照：产品名、SKU、型号、系列、材质、颜色、规格、图片地址

## 安全边界

- 获批开发库只读查询确认 V3 历史为 0 行，分支固定为 `V3_NOT_APPLIED`。
- 本计划允许修改尚未执行的 V3 文件、代码、测试和文档。
- 不执行持久 migration、DDL、数据修复、部署、远程操作或卷删除。
- Testcontainers 仅创建一次性 MySQL 8.4 容器，不连接持久库。

## 实施清单

- [x] 通用化 V3、H2 schema、初始化 SQL、物品类型和销售快照列。
- [x] 将后端 BOM 领域类型、Mapper、Service、Controller 与测试统一为 `ProductBom`。
- [x] 保存销售产品快照，并为历史空快照保留受测兼容回退。
- [x] 对齐真实后端与 Mock 的图片地址、BOM明细、停用物料和错误语义。
- [x] 修正 BOM 默认双降序、完整版本历史与物料行排序交互。
- [x] 补充目录筛选、权限、表单边界、冲突保留与审计测试。
- [x] 更新通用样例数据、页面文案、资源、E2E与视觉基线。
- [x] 收缩历史计划与过期审计，更新 README。
- [x] 完成全仓残留扫描并记录 0 条结果。
- [x] 完成全量后端、前端、构建、E2E、视觉与临时 MySQL 验证。
- [x] 完成最终 diff、状态、生成物与敏感信息审查。

## 验证命令

```powershell
cd erp-server
mvn test
mvn "-Dtest=FlywayMigrationMySqlTest" test

cd ..\erp-web
npm test
npx vue-tsc --noEmit -p tsconfig.app.json
npm run build
npm run test:e2e:real
$env:E2E_PORT='5176'
npx playwright test e2e/erp.spec.ts e2e/catalog.spec.ts e2e/bom.spec.ts e2e/visual-matrix.spec.ts
```

## 完成标准

- MySQL、H2、Java、TypeScript 与 Mock 使用相同表名、类型、字段和错误语义。
- 历史销售订单优先读取写入时快照，主数据变更不影响历史展示。
- 后端全量、前端全量、类型检查、构建、Mock E2E、隔离 real adapter、视觉矩阵和一次性 MySQL 迁移测试均有本轮新证据。
- 全仓旧品牌、旧行业样例和旧技术文件名扫描为 0。
- 最终报告明确区分已验证代码、未执行持久迁移和剩余风险。
