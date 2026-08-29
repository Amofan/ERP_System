# ERP 管理系统

基于 12 页 ERP 业务界面实现的 Vue 3 + Spring Boot 管理系统。前端默认使用浏览器内 Mock Adapter；设置 `VITE_USE_MOCK=false` 后，同一套页面连接真实 API。

## 技术栈

- 前端：Vue 3、Vite、TypeScript、Pinia、Vue Router、Element Plus、ECharts、Axios
- 后端：Java 17、Spring Boot 3.5、Spring Security、JWT、MyBatis-Plus、MySQL 8、Redis
- 数据与导出：Flyway、Apache POI、H2（测试）
- 验证：Vitest、Playwright、JUnit 5、MockMvc、Testcontainers

## 项目结构

```text
erp-web/       Vue 前端、Mock/real adapter、Vitest 与 Playwright
erp-server/    Spring Boot API、JWT/RBAC、业务服务与集成测试
sql/           新数据库初始化脚本
docs/          计划、审计与验证证据
docker-compose.yml
```

## 本地运行

Mock 模式无需数据库：

```powershell
cd erp-web
npm install
npm run dev
```

访问 `http://localhost:5173`。本地演示账号为 `admin`，初始密码为 `123456`；生产环境不得沿用默认凭据。

真实 API 模式需要 MySQL 8.4 与 Redis 7.4：

```powershell
$env:DB_URL='jdbc:mysql://localhost:3306/erp?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai'
$env:DB_USERNAME='erp'
$env:DB_PASSWORD='your-local-password'
$env:JWT_SECRET='at-least-32-random-bytes-for-local-development'
cd erp-server
mvn spring-boot:run

cd ../erp-web
$env:VITE_USE_MOCK='false'
npm run dev
```

API 根地址为 `http://localhost:8080/api`，Swagger UI 为 `http://localhost:8080/swagger-ui.html`，健康检查为 `http://localhost:8080/actuator/health`。

## 当前业务契约

- 九个动态主数据路由位于 `/api/lookups`：`customers`、`suppliers`、`products`、`finished-products`、`production-materials`、`roles`、`departments`、`categories`、`salespersons`。页面每次打开编辑抽屉或使用报表筛选时读取当前启用数据，新建启用主数据无需前端 rebuild。
- 产品与物料目录位于 `/catalog/items`，统一维护成品及生产物料；库存数量只允许通过入库、出库业务改变。
- 版本化 BOM 位于 `/production/boms`，支持草稿、启用、归档和版本历史；同一成品任一时刻只有一个有效版本。
- 销售订单只能选择启用的成品，订单详情优先显示创建或更新时保存的产品快照；历史空快照数据回退当前主数据。
- inventory_transaction and sys_audit_log are append-only records and intentionally contain created_at only. sales_order_item can be rebuilt when its parent sales order changes, so it contains both created_at and updated_at.
- Dashboard 趋势仅接受 `6m`、`9m`、`12m`，按上海时区当前自然月生成连续窗口；环比由后端计算，无数据来源的库存、应收和应付环比显示不可用。
- 销售报表可见四 KPI 固定为销售总额、销售成本、毛利额、毛利率；趋势图为销售额柱线与成本折线，明细支持分页和空状态。
- 报表精确导出路由为 `GET /api/reports/sales/export`。real adapter 下载后端 Apache POI 生成的 `.xlsx`；Mock adapter 汇总全部过滤结果并在浏览器生成标注为 `-mock` 的 `.csv`，两者文件格式不同但筛选范围一致。
- `REPORT_VIEWER` 可通过动态角色 lookup 分配，只能访问 Dashboard 与销售报表。

## 数据库与 Flyway 门禁

新空库可依次执行 `sql/schema.sql`、`sql/permission.sql`、`sql/data.sql`。已有持久库不得直接重放初始化脚本。

截至 2026-08-26，本地持久 Compose 开发库在获得明确批准后已应用 Flyway V1-V4；普通应用和 Compose 后端仍以 FLYWAY_ENABLED=false 启动，常规重启不会重放 migration。V3/V4 的历史迁移与权限回填不应在已有库上手工重放。后续 migration、DDL、备份恢复或卷操作仍须单独审批。

## 验证命令

普通安全门禁：

```powershell
cd erp-server
mvn test

cd ../erp-web
npm test
npx vue-tsc --noEmit -p tsconfig.app.json
npm run build
```

三套 E2E 必须按以下顺序串行执行，不能并发：

```powershell
cd erp-web
npm run test:e2e
npm run test:e2e:real
npm run test:e2e:compose
```

- `test:e2e` 使用 Mock Adapter，单 worker。
- `test:e2e:real` 由 Playwright 启动隔离的 H2 test profile，不依赖本机 MySQL/Redis。
- `test:e2e:compose` 使用持久 Compose 服务；按本项目 `AGENTS.md` 已获常规本地验收授权。该冒烟会登录，因此不是零写入检查：它会更新管理员的 `last_login_at` 和 `updated_at`，并产生 `auth.login` 审计记录；不得借此执行业务创建、修改、删除或 migration。

当前 Compose 结构验收覆盖 12 个路由 × `1600x900`、`1920x1080`、`390x844` 三个视口，共 12 个 Playwright 测试和 36 张结构截图，截图输出到 `erp-web/artifacts/compose-structure/`。该验收检查 shell/header、桌面侧栏、页面 landmark、无横向溢出、页面错误和 API 4xx/5xx；动态 Compose 数据不做固定阈值像素对比。固定阈值像素证据仍由 Mock `visual-matrix.spec.ts` 提供。

产品目录、BOM 与销售主流程可使用以下 Mock 定向验证；端口被占用时调整 `E2E_PORT`：

```powershell
cd erp-web
$env:E2E_PORT='5176'
npx playwright test e2e/erp.spec.ts e2e/catalog.spec.ts e2e/bom.spec.ts
```

12 个业务页面的视觉验证由两部分组成：原有 10 页继续使用 3 视口基线矩阵，产品目录与 BOM 页面使用各自 E2E 在 `1600x900` 和 `390x844` 验证列表、编辑器和详情状态。

原有 10 页 × 3 视口视觉回归命令：

```powershell
cd erp-web
npm run test:e2e -- e2e/visual-matrix.spec.ts
```

固定视口为 `1600x900`、`1920x1080`、`390x844`，固定 `threshold: 0.20`、`maxDiffPixelRatio: 0.08`，存量矩阵共 30 个页面视口断言，另含 3 个结构/交互断言。产品目录与 BOM 的双视口证据路径记录在 `docs/audits/2026-08-17-product-bom-verification.md`。

## MySQL 专用测试

当 `MYSQL_TEST_URL`、`MYSQL_TEST_USERNAME`、`MYSQL_TEST_PASSWORD` 均未设置时，普通 `mvn test` 不连接 MySQL；若当前 shell 残留这些变量，普通测试也会启用持久 MySQL 原子回归。该回归只能在确认目标数据库后单独设置变量并执行，结束后立即清理：

```powershell
$env:MYSQL_TEST_URL='jdbc:mysql://127.0.0.1:3306/erp?...'
$env:MYSQL_TEST_USERNAME='approved-test-user'
$env:MYSQL_TEST_PASSWORD='approved-test-password'
cd erp-server
mvn -Dtest=AtomicUpdateMySqlRegressionTest test
Remove-Item Env:MYSQL_TEST_URL,Env:MYSQL_TEST_USERNAME,Env:MYSQL_TEST_PASSWORD
```

Flyway 专项测试仅在明确选择时启用，并会创建一次性 MySQL 8.4 Testcontainers。按本项目 `AGENTS.md`，Docker Desktop 与该常规本地专项可直接执行；它不连接持久 Compose 卷。持久 MySQL 原子回归、migration/DDL、卷操作和备份恢复仍须单独批准：

```powershell
cd erp-server
mvn -Dtest=FlywayMigrationMySqlTest test
```

## Docker Compose

`.env.example` 只是变量清单。`docker compose up --build` 会构建镜像、创建或复用持久 MySQL/Redis 卷并改变本地状态，执行前必须确认端口、卷、凭据和回滚方式。Compose 默认只绑定 `127.0.0.1`，且 `FLYWAY_ENABLED` 保持 `false`。

## 生产注意事项

- 替换数据库密码、JWT Secret 和默认管理员密码，限制 CORS、Swagger 与健康检查暴露范围。
- MySQL/Redis 放在私有网络，启用备份、认证、监控和恢复演练。
- 按岗位分配 RBAC，定期归档 `sys_audit_log`，对 migration、部署和远程状态变更保留审批记录。
