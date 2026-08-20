### Task 11: 分阶段引入受控 Flyway 版本机制并补齐 SalesOrderItem 时间戳

**Files:**
- Modify: `erp-server/pom.xml`
- Modify: `erp-server/src/main/resources/application.yml`
- Modify: `erp-server/src/test/resources/application.yml`
- Create: `erp-server/src/main/resources/db/migration/V1__baseline_schema.sql`
- Create: `erp-server/src/main/resources/db/migration/V2__sales_order_item_timestamps.sql`
- Modify: `erp-server/src/main/java/com/example/erp/sales/entity/SalesOrderItem.java`
- Create: `erp-server/src/test/java/com/example/erp/migration/FlywayMigrationMySqlTest.java`
- Modify: `sql/schema.sql`
- Modify: `docker-compose.yml`
- Modify: `.env.example`
- Modify: `README.md`

**Migration safety design:**

- `application.yml` 默认 `spring.flyway.enabled=${FLYWAY_ENABLED:false}`。
- `docker-compose.yml` backend 默认 `FLYWAY_ENABLED: "false"`，因此重新启动现有服务也不会自动执行 DDL。
- `erp-server/src/test/resources/application.yml` 保持普通 H2 测试关闭 Flyway；只有 `FlywayMigrationMySqlTest` 的动态属性在一次性 MySQL Testcontainer 中启用。
- `V1__baseline_schema.sql` 固化迁移前结构，不包含 `sales_order_item.created_at/updated_at`；空数据库依次执行 V1、V2。
- `sql/schema.sql` 在 V2 通过一次性数据库验证后更新为迁移后的最终结构，使新 Compose volume 的初始化结果与 Flyway latest 一致。
- 现有非空数据库启用时使用 `baseline-on-migrate=true`、`baseline-version=1`，随后才执行 V2。
- Steps 1-6 构成不受持久数据库审批阻塞的准备阶段，只修改依赖、配置、migration、测试和最终 schema，并只在一次性 MySQL 中验证；此阶段不执行当前持久库 DDL、不修改/部署读取新列的实体。
- Steps 7-10 构成持久阶段。该阶段的备份、镜像构建、V2 执行、必要回滚、实体变更和源代码当前态部署必须受本轮单独批准范围约束。
- 发布顺序必须是“先迁移数据库，后部署读取/写入新列的实体代码”。V2 未获批准前只准备 migration、测试和 `sql/schema.sql`，不得把继承 `BaseEntity` 的 `SalesOrderItem` 构建进当前 Compose backend，也不得执行 `docker compose up --build`。
- 若用户不批准持久库 V2，Task 11 持久阶段停在审批门禁；P2-04 和持久 Compose 源码验证保持未完成，最终报告必须这样写。Task 12、Task 13 和 Task 14 的非持久库工作继续执行。

**V2 forward SQL:**

```sql
ALTER TABLE sales_order_item
  ADD COLUMN created_at DATETIME NULL AFTER amount,
  ADD COLUMN updated_at DATETIME NULL AFTER created_at;

UPDATE sales_order_item soi
JOIN sales_order so ON so.id = soi.order_id
SET soi.created_at = so.created_at,
    soi.updated_at = so.updated_at
WHERE soi.created_at IS NULL OR soi.updated_at IS NULL;

ALTER TABLE sales_order_item
  MODIFY created_at DATETIME NOT NULL,
  MODIFY updated_at DATETIME NOT NULL;
```

**Bounded persistent rollback, only after separate explicit approval:**

回滚本身也是高风险持久数据库操作，不能沿用 forward migration 的批准。执行前必须再次展示当前 schema/history/业务行数、将停止或回退的 backend 镜像、精确 SQL、备份路径、预期影响行数和恢复方案，并获得单独确认。先停止或回退所有要求 `sales_order_item.created_at/updated_at` 的代码，再在以下两个互斥方案中选择一个：

1. 恢复已验证的 pre-V2 全库备份，且备份必须包含 V2 前的 `flyway_schema_history` 状态；恢复后执行下述只读验证。
2. 仅对已确认成功应用 V2、history 中恰好一条 successful version `2` 且 baseline version `1` 仍存在的数据库执行下述 bounded rollback。任何前置计数不符合预期都停止，不扩大 `DELETE` 或 `ALTER TABLE` 范围。

```sql
SELECT COUNT(*) AS sales_order_item_rows_before_rollback FROM sales_order_item;
SELECT COUNT(*) AS v2_columns_before_rollback
FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND table_name = 'sales_order_item'
  AND column_name IN ('created_at', 'updated_at');
SELECT COUNT(*) AS successful_v2_rows_before_rollback
FROM flyway_schema_history
WHERE version = '2' AND success = 1;
SELECT COUNT(*) AS baseline_v1_rows_before_rollback
FROM flyway_schema_history
WHERE version = '1' AND type = 'BASELINE' AND success = 1;

ALTER TABLE sales_order_item
  DROP COLUMN updated_at,
  DROP COLUMN created_at;

DELETE FROM flyway_schema_history
WHERE version = '2' AND success = 1;
SELECT ROW_COUNT() AS deleted_successful_v2_rows;
```

Expected: rollback 前业务行数已留存、V2 列数为 `2`、successful V2 行数为 `1`、baseline V1 行数为 `1`；`deleted_successful_v2_rows` 必须为 `1`。随后只读验证 V2 两列计数为 `0`、successful version `2` 行数为 `0`、baseline version `1` 行仍为 `1`、`sales_order_item` 行数与 rollback 前一致，并在旧版 backend 启动后验证健康检查。任一结果不符立即停止并使用已验证备份恢复，不执行宽泛 history 删除或 Flyway `repair` 替代精确回滚。

#### Task 11 准备阶段（Steps 1-6，无持久库 DDL/实体部署）

- [ ] **Step 1: 添加 Flyway 和 Testcontainers 测试依赖**

使用官方 `org.flywaydb:flyway-core`、MySQL database module和 test-scope `org.testcontainers:mysql`；版本由 Spring Boot dependency management 或一个明确 property 管理，不使用 floating version。

- [ ] **Step 2: 写一次性 MySQL 失败测试**

在同一个测试类覆盖两个彼此独立的无 volume MySQL container 场景：

1. 空库直接 `migrate()`，断言依次执行 V1、V2，插入订单明细后 timestamps 非空，`flyway.validate()` 成功。
2. 先把 V1 SQL 作为“历史非空库”加载并插入无时间戳的订单明细，不创建 `flyway_schema_history`；再用 `baselineOnMigrate=true/baselineVersion=1` 执行 migrate，断言 history 中存在 baseline 1 和成功 V2，旧明细回填为所属订单的 createdAt/updatedAt。

- [ ] **Step 3: 运行失败测试**

```powershell
cd erp-server
mvn -Dtest=FlywayMigrationMySqlTest test
```

Expected: FAIL，Flyway 配置和 migration 尚不存在。

- [ ] **Step 4: 创建 V1、V2 和新库最终 schema**

V1 只包含迁移前 schema，不写开发账号密码；V2 使用上述 SQL。V2 验证通过后同步修改 `sql/schema.sql` 的最终列定义。此步骤不修改 `SalesOrderItem.java`，保持当前后端仍兼容未迁移持久库。

- [ ] **Step 5: 保持持久库 migration 关闭**

```powershell
Select-String -Path erp-server/src/main/resources/application.yml,docker-compose.yml -Pattern 'FLYWAY_ENABLED.*false'
```

Expected: 两处都明确默认 false。

- [ ] **Step 6: 在一次性数据库验证 migration**

```powershell
cd erp-server
mvn -Dtest=FlywayMigrationMySqlTest test
```

Expected: PASS；两个场景均通过，容器退出后数据销毁，不接触 Compose 的 `mysql_data_utf8`。

完成 Step 6 后向逐任务检查点台账追加 `Task 11 preparation` 记录。此记录允许 Task 12、Task 13 和 Task 14 的非持久库工作继续，但不得将 Task 11、P2-04 或 source-current Compose 标记为完整。

#### Task 11 持久阶段（Steps 7-10，单独审批）

- [ ] **Step 7: 到达持久 MySQL 审批门禁后停止**

在任何实际执行前展示：

```sql
SELECT COUNT(*) AS sales_order_item_rows FROM sales_order_item;
SELECT VERSION();
SELECT COUNT(*) FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND table_name = 'sales_order_item'
  AND column_name IN ('created_at','updated_at');
```

同时展示备份命令：

```powershell
docker compose exec -T mysql sh -lc 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysqldump -u root --single-transaction --routines --triggers erp' > erp-before-v2.sql
if ($LASTEXITCODE -ne 0) { throw '数据库备份命令失败' }
$backup = Get-Item erp-before-v2.sql
if ($backup.Length -le 0) { throw '数据库备份文件为空' }
if (-not (Select-String -Path $backup.FullName -SimpleMatch 'CREATE TABLE `sales_order_item`' -Quiet)) { throw '备份文件缺少 sales_order_item 定义' }
```

说明 `ALTER TABLE` 可能持有 metadata lock；展示上述 forward SQL、history-aware rollback 和备份/恢复方案。未获得明确确认，不运行备份命令、不构建 migration image、不设置 `FLYWAY_ENABLED=true`、不执行 V2。

- [ ] **Step 8: 获批后先执行并验证持久库 V2**

只有获得本轮单独确认后，才备份并构建“已含 Flyway、尚未修改 SalesOrderItem 实体”的 migration image，然后执行：

```powershell
docker compose build backend
docker compose run -d --name erp-flyway-v2 --no-deps -e FLYWAY_ENABLED=true -e SERVER_PORT=0 backend
docker logs erp-flyway-v2
docker stop erp-flyway-v2
docker rm erp-flyway-v2
```

日志必须包含 Flyway baseline/migrate 成功和 Spring 启动成功；随后用只读 SQL 验证 history 为 baseline 1 + success V2、两列均为 NOT NULL、旧行无 null、订单明细行数迁移前后相等。任何验证失败都停止实体代码部署；若需要回滚，先按上面的独立高风险回滚门禁重新展示并获批。镜像构建、migration container 和 DDL 属于同一个已说明的 forward 高风险审批动作，不能把早先的“允许启动服务”或 forward migration 批准当成回滚授权。

- [ ] **Step 9: 数据库验证成功后再修改、测试并部署实体代码**

`SalesOrderItem` 改为继承 `BaseEntity`，删除重复 `id` 字段，使用现有 `MybatisPlusConfig` 的 `MetaObjectHandler` 自动填充 createdAt/updatedAt。随后运行销售创建/更新集成测试和全量 Maven 测试；只有这些测试通过，且本轮审批范围明确包含 backend rebuild/deployment，才执行 `docker compose up -d --build backend`（不删除 volume），再验证 backend health。若批准仅覆盖 V2 DDL，不覆盖镜像重建/部署，则实体源码可以准备和测试，但 source-current 部署与 Compose 验证继续记为待批准、未执行。

只有数据库验证、实体测试和获批部署全部成功，才能在检查点中把 Task 11 持久阶段、P2-04 和 source-current Compose 前置条件记录为满足；否则逐项保留未验证状态。

- [ ] **Step 10: 记录追加型时间戳例外**

在 README 和 42 章审计中明确：`inventory_transaction`、`sys_audit_log` 是 append-only 记录，只要求 `created_at`，不增加无业务含义的 `updated_at`；`sales_order_item` 是可随订单更新重建的明细，因此补齐两列。

