# 通用产品/BOM 契约缺口修复验证

**验证日期：** 2026-08-26

**持久库操作：** 经用户于 2026-08-26 明确确认后执行。已创建本地临时 SQL 备份，在 Compose MySQL 的 `erp` schema 应用 Flyway V3 和 V4；BOM 权限最终幂等关联到 `SUPER_ADMIN` 与 `PRODUCTION_MANAGER`，各 5 条。未删除卷、未执行无关数据修复、远程操作或 Git 提交。

## 本轮修复

- 真实适配器 E2E 新增 BOM 乐观锁冲突回归：服务端返回 HTTP 409 和标准消息后，抽屉保持打开，版本号、备注和物料用量仍保留。数值控件在保存状态下会按四位精度显示 `4.2500`，测试同时断言其语义值仍为 `4.25`。
- 一次性 MySQL 销售明细审计字段夹具显式覆写 `spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver`，避免测试资源中固定 H2 驱动污染 MySQL 数据源。
- H2 schema 将 `sales_order_item.created_at` 与 `updated_at` 收紧为非空后，补齐 `LookupControllerIntegrationTest` 的三条直写订单明细 SQL 时间值。

## 验证证据

| Command | Exit | Evidence | Scope |
|---|---:|---|---|
| `mvn test` | 0 | 142 tests, 0 failures, 0 errors, 7 skipped | H2/application；跳过项包含 Docker 不可用时的 MySQL/Testcontainers 测试 |
| `mvn -DskipTests "-Dtest=FlywayMigrationMySqlTest" test` | 0 | test compile completed; Surefire skipped tests as requested | 新增 MySQL fixture 的源码编译 |
| `mvn "-Dtest=LookupControllerIntegrationTest" test` | 0 | 10 tests, 0 failures, 0 errors | H2 直写 `sales_order_item` 时间列回归 |
| `npm test` | 0 | 18 files, 119 tests passed | Mock、组件和前端契约 |
| `npx vue-tsc --noEmit -p tsconfig.app.json` | 0 | no diagnostics | TypeScript/Vue type checking |
| `npm run build` | 0 | Vite production build completed | 前端生产构建；仅有 Rollup `#__PURE__` 注释与大 chunk 警告 |
| `npx playwright test -c playwright.real.config.ts --grep "stale update"` | 0 | 1 passed | 隔离 H2 真实适配器的 BOM 409 表单保留 |
| `npm run test:e2e:real` | 0 | 14 passed | 隔离 H2 真实适配器全套 E2E |
| `$env:E2E_PORT='5176'; npx playwright test e2e/bom.spec.ts` | 0 | 1 passed | BOM 浏览器回归 |
| `npx playwright test e2e/erp.spec.ts e2e/catalog.spec.ts e2e/bom.spec.ts e2e/visual-matrix.spec.ts` | 0 | 40 passed | Mock E2E、桌面/移动视觉矩阵 |
| `docker version --format '{{.Server.Version}}'` | 0 | Docker Server `29.6.2` | Docker Desktop engine available |
| `mvn "-Dtest=FlywayMigrationMySqlTest" test` | 0 | 5 tests, 0 failures, 0 errors, 0 skipped | Disposable MySQL 8.4; Flyway V1-V4, V3 upgrade and BOM permission backfill idempotency |
| `docker compose build backend` | 0 | Backend image built with Maven dependency cache | Compose backend image |
| `docker compose up -d --no-build` | 0 | MySQL, Redis and backend healthy; frontend running | Reused local persistent Compose stack |
| `npm run test:e2e:compose` | 0 | 1 passed in 25.2s | Persistent MySQL and real Compose UI/API desktop/mobile smoke matrix |

## MySQL/Testcontainers 验证

Docker Desktop 启动后，`docker version --format '{{.Server.Version}}'` 于 2026-08-26 返回 `29.6.2`。随后运行的 `FlywayMigrationMySqlTest` 创建并由 Testcontainers 清理了一次性 MySQL 8.4 容器，结果为 5/5 通过，覆盖 V1-V4、从 V3 补齐 BOM 权限和重复执行不重复授权。

Flyway 在测试过程中提示 MySQL 8.4 高于其当前声明的已测试最高版本 8.1；这是兼容性警告而非测试失败。

## 持久 Compose 验证

- 首次 Compose 冒烟发现 7 个遗留的家具领域路由文案断言；已将 `compose-smoke.spec.ts` 与当前通用 ERP 路由标题、以及已通过的真实适配器 E2E 契约对齐。
- 随后真实接口仍返回库存 500 和 BOM 403。只读核验确认 `erp.flyway_schema_history` 仅到 V2，`inventory_item` 缺少 V3 的 `item_type` 等列、BOM 表尚不存在，权限表也缺少全部 `bom:*` 权限。
- 在用户明确确认后，先创建本地临时 SQL 备份；V3 成功将 `erp` schema 迁移至版本 3。迁移影响现有 5 条库存数据的结构，并为现有 7 条销售明细回填快照字段。
- V3 不包含权限种子。先以最小事务为 `SUPER_ADMIN` 补齐 5 个 `bom:*` 权限；发现正式的 `V4__bom_permissions.sql` 后，经再次确认以标准 Web 应用启动路径应用 V4。V4 使用 `INSERT IGNORE`，对已存在的权限和 `SUPER_ADMIN` 关联只记录可预期的重复键警告，并为 `PRODUCTION_MANAGER` 新增 5 条关联。
- 当前持久库 Flyway 版本为 4；`SUPER_ADMIN` 与 `PRODUCTION_MANAGER` 均各有 5 个 BOM 权限。恢复标准 Compose 后端后，后端健康检查通过，完整 Compose 冒烟测试通过且无 API 500/403。
- Compose 默认 `FLYWAY_ENABLED=false` 保持不变；后续常规重启不会再次运行 migration，也没有删除或重建 `mysql_data_utf8` 持久卷。

## 旧完成计划证据状态

对 `docs/superpowers/plans/2026-08-20-generic-erp-product-bom-completion.md` 中的陈述，本轮证据如下：

- L25：H2 schema、初始化数据和应用层路径已由本轮后端全量测试覆盖；迁移后的临时 MySQL V1-V3 也由本轮 Testcontainers 验证覆盖。
- L28：真实后端、Mock、图片 URL 和 BOM 错误语义由后端/前端全量测试以及真实适配器 E2E 重新覆盖。
- L30：组件测试与真实适配器 E2E 均覆盖 BOM 409 后抽屉和编辑值保留。
- L34：后端、前端、构建、E2E、视觉与一次性 MySQL 验证均已获得本轮证据。
- L55：H2、Java、TypeScript、Mock 和迁移后的临时 MySQL 契约均已获得本轮证据。
- L57：后端、前端、类型检查、构建、Mock E2E、隔离 real adapter、视觉矩阵和一次性 MySQL 迁移测试均有本轮证据。

## 结构与工作树检查

- 原始中立化扫描只命中本次计划文件中写出的扫描命令本身；排除该自引用文件后扫描退出 1 且无匹配，未发现旧品牌、行业样例或技术文件名残留。
- `git diff --check` 退出 0，没有空白错误；输出仅为既有工作树文件的 LF/CRLF 转换警告。
- 工作树在开始时已包含大量通用化改动和未跟踪文件；本轮没有撤销、暂存、提交或整理这些既有改动。

## 剩余风险

- Flyway 对 MySQL 8.4 输出了高于已测试最高版本 8.1 的兼容性警告；当前 V1-V4 迁移和应用路径测试通过，但升级 Flyway 时仍应重新验证。
- 一次性非 Web Spring 启动方式不适合作为通用 migration runner；后续迁移应使用专用 Flyway runner，或在标准应用启动路径中显式确认迁移完成后再停止实例。

## 回归与计划收口（2026-08-26）

**持久环境边界：** 本次收口没有执行持久 migration、DDL、数据修复、卷删除或显式业务 DML。持久库仍是此前经明确批准后的 Flyway V4，正常 Compose 后端保持 `FLYWAY_ENABLED=false`。一次性 MySQL 验证由 Testcontainers 创建和清理，不连接持久库。

**Compose 烟测更正：** `npm run test:e2e:compose` 没有访问业务写操作路由，但它必须登录。当前登录实现会更新管理员的 `last_login_at` 和 `updated_at`，审计过滤器会写入一条 `auth.login` 审计记录。因此此烟测不是严格的零写入操作；没有 migration、schema 变更、卷操作或业务数据写入。后续若必须保证持久库完全只读，应提供不会更新登录状态的专用验收账号或只读认证路径。

| Command | Exit | Evidence | Scope |
|---|---:|---|---|
| `npm test -- bom-api.test.ts bom-editor.test.ts` | 0 | 2 files, 8 tests | Mock and drawer numeric contract |
| `npm test -- bom-page.test.ts bom-api.test.ts bom-editor.test.ts` | 0 | 3 files, 9 tests | Page-level stale 409 preservation |
| `mvn "-Dtest=ProductBomIntegrationTest,InventoryItemIntegrationTest" test` | 0 | 10 tests, 0 failures, 0 errors, 0 skipped | Exact BOM message contract |
| `mvn test` | 0 | 143 tests, 0 failures, 0 errors, 8 skipped | H2/application; MySQL-only tests skipped in the default run |
| `mvn "-Dtest=FlywayMigrationMySqlTest" test` | 0 | 5 tests, 0 failures, 0 errors, 0 skipped | Disposable MySQL 8.4, Flyway V1-V4 |
| `npm test` | 0 | 19 files, 132 tests | Mock, component, and page regressions |
| `npx vue-tsc --noEmit -p tsconfig.app.json` | 0 | no diagnostics | Vue/TypeScript checking |
| `npm run build` | 0 | production build completed | Vite bundle |
| `npm run test:e2e:real` | 0 | 14 passed | Isolated H2 real-adapter browser suite |
| `npm run test:e2e:compose` | 0 | 1 passed in 24.7s | Existing Compose desktop/mobile smoke; login side effect noted above |

**警告记录：** Maven 输出了既有 `SpyBean` 弃用与 Mockito 动态 agent 警告；Flyway 提示 MySQL 8.4 高于已测试最高版本 8.1；Vite/Rollup 提示 `#__PURE__` 注释位置和大于 500 kB 的 chunk；Playwright web server 提示 `NO_COLOR` 与 `FORCE_COLOR` 同时设置。以上均未导致测试、类型检查、构建或 E2E 失败。

**结构检查：** 对 `README.md`、`docker-compose.yml`、`erp-server`、`erp-web` 与 `sql` 运行旧家具领域残留扫描，按排除 `node_modules`、构建产物、测试产物和 `docs` 的规则得到退出码 1 且无匹配。`git diff --check` 退出 0，无空白错误；Git 仅提示既有工作树文件的 LF/CRLF 转换。工作树仍包含开始前已有的大量未提交通用化改动和未跟踪文件；本轮没有提交或清理它们。

## 2026-08-27 当前事实索引

本报告保留 2026-08-26 的执行时序。2026-08-27 的当前只读 Compose 快照、Flyway 成功版本 V1-V4、正常启动仍保持 `FLYWAY_ENABLED=false` 以及 Compose 烟测登录副作用，见 `docs/audits/2026-08-27-erp-total-plan-code-line-audit.md`。
