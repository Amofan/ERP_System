# 产品主数据与 BOM 基础验证及 V3 审批包

## 2026-08-19 补强验证

本轮在不连接持久 MySQL/Redis、不运行 Compose、不执行 V3 的前提下，补齐了以下契约：

- 同一成品的 BOM 启用流程锁定对应 `inventory_item` 行，串行化并发版本切换，避免两个草稿并发启用后同时成为 `ACTIVE`。
- 产品创建和更新在后端统一校验成品型号/系列/规格、生产物料类别以及图片 URL；图片仅允许项目内相对路径或合法 HTTPS 地址。
- 后端和 Mock 均拒绝将 `DISABLED` 物料写入 BOM，生产物料 Mock lookup 同步排除停用项。

本轮测试先确认旧实现会暴露上述缺口，再完成修复。最终验证结果：后端 `mvn test` 137 项，0 失败、0 错误、6 项持久环境门禁跳过；前端 `npm test` 18 个文件、101/101；`npm run build` 成功。Vite 仍有既存 PURE 注释和大 chunk 警告，不影响构建结果。

**验证日期：** 2026-08-17  
**验证范围：** 产品/物料主数据、版本化 BOM、销售成品限制、真实家具属性、Mock 与隔离 H2 real adapter。  
**持久环境状态：** 未连接持久 MySQL/Redis，未运行 Compose，未执行 V3 migration、DDL、部署或远程操作。

## 验证结果

| 命令/检查 | Exit | 数量 | 结果与备注 |
|---|---:|---:|---|
| `mvn -Dtest=DashboardReportContractIntegrationTest,DashboardMetricsIntegrationTest test` | 0 | 7/7 | 家具种子后的 Dashboard 契约与库存价值回归通过 |
| `mvn test` | 0 | 133；0 失败；0 错误；6 跳过 | H2 全量通过；3 个持久 MySQL 原子测试和 3 个一次性 MySQL/Flyway 测试按门禁跳过 |
| `npm test` | 0 | 17 文件；99/99 | 前端 API、Mock、目录、BOM、销售抽屉和页面契约通过 |
| `npx vue-tsc --noEmit -p tsconfig.app.json` | 0 | 0 diagnostics | TypeScript 检查通过 |
| `npm run build` | 0 | 2341 modules | 生产构建通过；第三方 PURE 注释和大 chunk 警告仍存在 |
| `$env:E2E_PORT='5176'; npx playwright test e2e/erp.spec.ts e2e/catalog.spec.ts e2e/bom.spec.ts` | 0 | 7/7 | Mock 主流程、12 个路由、销售双视口、目录和 BOM 双视口通过 |
| `npx playwright test -c playwright.real.config.ts -g "real customer and supplier lifecycles"` | 0 | 1/1 | 客户/供应商生命周期与动态 lookup 通过 |
| `npx playwright test -c playwright.real.config.ts -g "real purchase workflow"` | 0 | 1/1 | 采购审核、收货和重复收货拒绝通过 |
| `npx playwright test -c playwright.real.config.ts -g "real (inventory\|production\|receivable\|user)"` | 0 | 4/4 | 库存、生产、回款和用户权限流程通过 |
| `npm run test:e2e:real` | 0 | 13/13 | 最终隔离 H2 real-adapter 全套通过；未使用持久 MySQL/Redis |

验证期间先后发现并修复了测试中的旧导航分组名、客户类型显示名、采购字段名和采购状态显示词。生产代码的 RBAC、状态值和接口行为未因这些测试修复而放宽。

## 视觉证据

- `erp-web/artifacts/catalog-editor-1600.png`
- `erp-web/artifacts/catalog-detail-390.png`
- `erp-web/artifacts/bom-list-1600.png`
- `erp-web/artifacts/bom-editor-1600.png`
- `erp-web/artifacts/bom-detail-390.png`
- `erp-web/artifacts/furniture-sales-drawer-1600.png`
- `erp-web/artifacts/furniture-sales-drawer-390.png`
- `erp-web/artifacts/real-sales-drawer-1600.png`
- `erp-web/artifacts/real-sales-drawer-mobile.png`

这些截图覆盖 `1600x900` 和 `390x844` 的目录列表/编辑、BOM 列表/编辑/详情以及销售订单详情。原有 10 页三视口视觉基线矩阵本轮未重跑；新增页面使用上述目标视口 E2E 证据验收。

## 已知警告与未运行项

- Maven 输出 Mockito/Byte Buddy 动态 Java agent 的未来兼容性警告；当前测试结果不受影响。
- Vite 构建移除 `@vueuse/core` 中位置不可解释的 PURE 注释；ECharts 和 Element Plus chunk 超过 500 kB。
- Playwright 输出 `NO_COLOR` 被 `FORCE_COLOR` 覆盖的 Node 警告。
- 未运行 `AtomicUpdateMySqlRegressionTest` 的持久 MySQL 模式、`FlywayMigrationMySqlTest`、`npm run test:e2e:compose`、Docker Compose 和持久环境健康检查。
- 未执行备份恢复演练、V3 migration、部署、提交或任何远程状态变更。

## V3 Migration 审批状态

**状态：文件已准备，未执行。**  
**migration：** `erp-server/src/main/resources/db/migration/V3__furniture_product_and_bom.sql`  
**目标 URL：** `jdbc:mysql://<approved-host>:<approved-port>/<approved-database>?<approved-options>`  
**建议维护窗口：** 业务低峰期，预留完整备份、DDL、校验和回滚时间；具体时长必须依据目标库数据量与演练结果批准。

### 执行前阻断条件

1. 必须确认脱敏 URL 对应的环境、主机、端口、schema 和账号均为获批目标。
2. 必须完成可恢复备份，并记录备份文件绝对路径、大小、校验和及恢复命令。
3. 必须预览全部 `inventory_item`。V3 会把既有行默认写为 `OTHER_MATERIAL`；若不先批准成品/物料映射，持久环境的 `finished-products` lookup 将无法正确提供既有成品。该映射未确认前不得执行 V3。
4. 必须确认没有长事务占用 `inventory_item` 元数据锁，并评估 ALTER TABLE 的临时空间、I/O 和复制延迟。
5. 必须确认回滚选择：优先恢复备份；仅在确认没有写入新 BOM/家具属性数据时使用破坏性逆向 DDL。

### 备份草案

以下命令仅为审批材料，未执行；密码应交互输入，不得写入命令历史或文档：

```powershell
$backup = '<approved-backup-directory>\erp-pre-v3-20260817.sql'
mysqldump --single-transaction --routines --triggers --events --set-gtid-purged=OFF `
  -h <approved-host> -P <approved-port> -u <approved-user> -p <approved-database> > $backup
Get-FileHash -Algorithm SHA256 $backup
```

恢复命令草案：

```powershell
mysql -h <approved-host> -P <approved-port> -u <approved-user> -p <approved-database> < <approved-backup-file>
```

### 数据预览与影响估算

```sql
SELECT DATABASE() AS target_schema, @@hostname AS target_host, @@port AS target_port;
SELECT COUNT(*) AS inventory_rows FROM inventory_item;
SELECT category, COUNT(*) AS row_count
FROM inventory_item
GROUP BY category
ORDER BY row_count DESC, category;

SELECT i.id, i.sku, i.product_name, i.category, i.unit,
       COUNT(soi.id) AS sales_reference_count
FROM inventory_item i
LEFT JOIN sales_order_item soi ON soi.item_id = i.id
GROUP BY i.id, i.sku, i.product_name, i.category, i.unit
ORDER BY sales_reference_count DESC, i.id;

SELECT trx_mysql_thread_id, trx_started, trx_state, trx_query
FROM information_schema.innodb_trx
ORDER BY trx_started;
```

审批时必须附上逐项 `item_type` 映射或经业务负责人确认的分类规则，并估算以下影响：`inventory_item` 总行数、销售引用行数、表大小、索引大小、最长事务时间和复制延迟容忍值。

### 锁表与运行影响

V3 对 `inventory_item` 一次增加 7 列和 2 个索引，并创建 2 张带外键的新表。MySQL 8 的实际 DDL 算法取决于精确版本、表定义和运行环境；增加带 `AFTER` 的列及索引可能重建表或长时间持有 metadata lock，阻塞对 `inventory_item` 的读写。审批前应在与生产版本和数据量接近的副本演练，并记录 `EXPLAIN ALTER` 或等价证据。

### 执行后验证查询

```sql
SELECT version, description, type, installed_on, success
FROM flyway_schema_history
WHERE version IN ('1', '2', '3')
ORDER BY installed_rank;

SELECT column_name, column_type, is_nullable, column_default
FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND table_name = 'inventory_item'
  AND column_name IN ('item_type','model_code','series_name','material','color','image_url','row_version')
ORDER BY ordinal_position;

SELECT table_name
FROM information_schema.tables
WHERE table_schema = DATABASE()
  AND table_name IN ('furniture_bom','furniture_bom_item');

SELECT item_type, COUNT(*) AS row_count
FROM inventory_item
GROUP BY item_type
ORDER BY item_type;

SELECT COUNT(*) AS invalid_item_types
FROM inventory_item
WHERE item_type NOT IN ('FINISHED_GOOD','BOARD','HARDWARE','FABRIC','PAINT','PACKAGING','OTHER_MATERIAL');

SELECT finished_item_id, SUM(status = 'ACTIVE') AS active_count
FROM furniture_bom
GROUP BY finished_item_id
HAVING active_count > 1;
```

执行后还需验证应用健康检查、管理员产品/BOM API、销售 `finished-products` lookup、关键订单详情和审计日志；任一项失败都应停止放量。

### 回滚 SQL 草案

以下逆向 DDL 会永久删除 V3 新数据，只能在已确认无有效新数据且获得二次审批后执行；通常应优先恢复备份：

```sql
DROP TABLE IF EXISTS furniture_bom_item;
DROP TABLE IF EXISTS furniture_bom;

ALTER TABLE inventory_item
  DROP INDEX idx_inventory_series,
  DROP INDEX idx_inventory_item_type,
  DROP COLUMN row_version,
  DROP COLUMN image_url,
  DROP COLUMN color,
  DROP COLUMN material,
  DROP COLUMN series_name,
  DROP COLUMN model_code,
  DROP COLUMN item_type;
```

若 Flyway 已记录 V3，不应手工删除 `flyway_schema_history` 记录后继续运行；应按获批的数据库恢复或补偿 migration 流程处理。
