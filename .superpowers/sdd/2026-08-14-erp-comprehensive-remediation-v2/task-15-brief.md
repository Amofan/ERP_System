# Task 15 Brief

> Source: docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md lines 1686-1859

### Task 15: 更新运行文档并执行最终交付门禁

**Files:**
- Modify: `README.md`
- Modify: `docs/audits/2026-08-14-plan-compliance-audit.md`
- Modify: `docs/audits/2026-08-14-remediation-checkpoints.md`
- Create: `docs/audits/2026-08-14-remediation-verification.md`
- Modify: `docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md`

- [ ] **Step 1: 更新 README 当前事实**

README 必须说明：动态 lookup 路由、报表四 KPI 决策、`/api/reports/sales/export`、Mock 与 real 导出差异、Flyway 默认关闭和审批门禁、三套 E2E 必须串行、十页视觉命令、MySQL 专用测试环境变量。

- [ ] **Step 2: 运行后端普通测试**

```powershell
cd erp-server
mvn test
```

Expected: exit 0，zero failures/errors；明确记录测试总数和任何基于环境条件的 skips。

- [ ] **Step 3: 单独运行 MySQL 原子回归和 migration 测试**

```powershell
cd erp-server
$compose = docker compose -f ../docker-compose.yml config --format json | ConvertFrom-Json
$env:MYSQL_TEST_URL = 'jdbc:mysql://127.0.0.1:3306/erp?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false'
$env:MYSQL_TEST_USERNAME = $compose.services.mysql.environment.MYSQL_USER
$env:MYSQL_TEST_PASSWORD = $compose.services.mysql.environment.MYSQL_PASSWORD
mvn -Dtest=AtomicUpdateMySqlRegressionTest test
Remove-Item Env:MYSQL_TEST_URL,Env:MYSQL_TEST_USERNAME,Env:MYSQL_TEST_PASSWORD
mvn -Dtest=FlywayMigrationMySqlTest test
```

Expected: 两条命令均 exit 0；Atomic 测试继续使用事务回滚，Flyway 使用一次性容器。
Atomic Surefire 摘要必须明确显示 `Tests run: 3, Failures: 0, Errors: 0, Skipped: 0`；如果仍为 skipped，本步骤失败。

- [ ] **Step 4: 运行前端 unit 和 build**

```powershell
cd erp-web
npm test
npm run build
```

Expected: exit 0；记录测试文件数、测试数和 build warning。大包 warning 作为已知性能风险记录，不在本计划中通过无关重构解决。

- [ ] **Step 5: 串行运行三套 E2E**

```powershell
cd erp-web
npm run test:e2e
npm run test:e2e:real
npm run test:e2e:compose
```

Expected: 三条命令依次 exit 0；不得并发运行。

- [ ] **Step 6: 验证服务状态**

```powershell
cd ..
docker compose ps
Invoke-RestMethod http://127.0.0.1:8080/actuator/health
docker compose exec -T redis redis-cli ping
```

Expected: 四个服务运行，MySQL/Redis/backend healthy，backend `UP`，Redis `PONG`。

- [ ] **Step 7: 验证数据库 migration 状态但不自动执行**

若用户尚未批准持久库 migration，记录 `FLYWAY_ENABLED=false` 和 V2 未应用为“已准备、未执行”，不得把时间戳数据库改动描述成当前持久库已完成。若用户已另行批准并执行，记录备份文件、Flyway history、列定义和行数验证。

- [ ] **Step 8: 扫描占位、硬编码和敏感信息**

```powershell
$placeholderPattern = ('TO' + 'DO|TB' + 'D|此处' + '省略|自行' + '实现|Lorem ' + 'Ipsum|implement ' + 'later|类似' + '处理')
$secretPattern = ('BEGIN PRIVATE ' + 'KEY|Bearer\s+[A-Za-z0-9_-]{20,}|pass' + 'word\s*[:=]\s*[^$\{]')
$rootFiles = Get-Item README.md,docker-compose.yml,.env.example,.gitignore
$configFiles = Get-Item `
  erp-server/pom.xml,erp-server/Dockerfile,erp-server/.dockerignore,`
  erp-web/package.json,erp-web/index.html,erp-web/nginx.conf,erp-web/Dockerfile,erp-web/.dockerignore,`
  erp-web/playwright.config.ts,erp-web/playwright.real.config.ts,erp-web/playwright.compose.config.ts,`
  erp-web/tsconfig.json,erp-web/tsconfig.app.json,erp-web/tsconfig.node.json,erp-web/vite.config.ts
$sqlSourceFiles = Get-Item sql/schema.sql,sql/permission.sql,sql/data.sql
$treeFiles = Get-ChildItem -Recurse -File docs,erp-web/src,erp-server/src
$allowedExtensions = @(
  '.md','.txt','.json','.xml','.yml','.yaml','.properties',
  '.java','.kt','.ts','.tsx','.js','.jsx','.vue','.css','.scss','.html',
  '.sql','.ps1','.sh'
)
$excludedPathPattern = '[\\/](node_modules|target|dist|test-results|playwright-report|artifacts|coverage|\.superpowers|backups?|dumps?)[\\/]'
$excludedNamePattern = '(?i)(^\.env(?:\.|$)|(^|[-_.])(backup|dump)([-_.]|$)|before-v2|\.sql\.(bak|dump)$)'
$scanFiles = $rootFiles + $configFiles + $sqlSourceFiles + $treeFiles |
  Where-Object {
    ($rootFiles.FullName -contains $_.FullName -or
      $configFiles.FullName -contains $_.FullName -or
      $sqlSourceFiles.FullName -contains $_.FullName -or
      $allowedExtensions -contains $_.Extension.ToLowerInvariant()) -and
    $_.FullName -notmatch $excludedPathPattern -and
    ($_.Name -eq '.env.example' -or $_.Name -notmatch $excludedNamePattern)
  } |
  Sort-Object FullName -Unique

$scanFiles |
  Select-String -CaseSensitive -Pattern $placeholderPattern |
  Select-Object Path,LineNumber

$scanFiles |
  Where-Object { $_.FullName -match '[\\/]erp-web[\\/]src[\\/]' } |
  Select-String -Pattern '北京科技有限公司.*上海贸易有限公司|salesMoM.*12\.5|1,234,567' |
  Select-Object Path,LineNumber

$scanFiles |
  Select-String -Pattern $secretPattern |
  Select-Object Path,LineNumber
```

扫描只允许上述 source/config/document 路径和扩展名；明确排除真实 `.env` 文件、SQL dump/backup、`.superpowers`、依赖目录、构建/测试输出、图片和二进制。三类扫描均只输出 `Path`、`LineNumber`，禁止打印匹配行内容。Expected: 无实现占位、无已知 Dashboard/lookup 硬编码、无真实密钥；README 或 `.env.example` 中明确标注的本地默认开发值按路径/行号人工审阅，不计为泄漏。

- [ ] **Step 9: 在无 Git 环境生成最终变更清单**

```powershell
$rootFiles = Get-Item README.md,docker-compose.yml,.env.example,.gitignore
$sourceFiles = Get-ChildItem -Recurse -File docs,erp-web,erp-server,sql |
  Where-Object { $_.FullName -notmatch '[\\/](node_modules|target|dist|test-results|playwright-report|artifacts)[\\/]' }
$rootFiles + $sourceFiles |
  Sort-Object FullName |
  ForEach-Object { '{0}`t{1}`t{2:o}' -f $_.FullName,$_.Length,$_.LastWriteTimeUtc } |
  Set-Content -Encoding utf8 docs/audits/2026-08-14-remediation-final-file-manifest.txt
```

将其与 Task 0 清单比较，并核对 `docs/audits/2026-08-14-remediation-checkpoints.md` 从 Task 0 到 Task 15 每个任务都有一条不可覆盖记录；生成物已在命令中排除。若已经有 Git，则额外执行：

```powershell
git diff --check
git diff
git status --short
```

- [ ] **Step 10: 逐章重做 42 章审计**

每一章必须引用当前文件或本轮命令证据后才能改为 `Complete`。Chapter 31 保持“推荐项未采用/待产品决策”；Chapter 4、37 可保持合理结构偏离；数据库 V2 未获批准时，Chapter 19/37 必须准确说明“机制已建立、持久实例未执行”。

- [ ] **Step 11: 写最终验证报告**

`docs/audits/2026-08-14-remediation-verification.md` 使用下表格式：

| Command/Check | Date | Exit | Count | Result | Known skips/risks |
|---|---|---:|---:|---|---|

报告必须包含 30 视口视觉结果、七类 real E2E、Flyway 一次性数据库结果、逐任务检查点完整性和持久库审批状态。

- [ ] **Step 12: 最终自审**

逐项确认：

```text
[ ] 所有 P1/P2 都能映射到通过证据
[ ] Controller 无 Entity/Map 响应
[ ] 新建启用主数据无需前端 rebuild 可见
[ ] REPORT_VIEWER 可分配
[ ] 前端、Mock、后端状态一致
[ ] 报表 page 2、empty、精确 export 路由可用
[ ] 审计 target_id/action/失败路径/脱敏通过
[ ] migration 未越过审批门禁
[ ] 10 页 x 3 视口通过固定阈值
[ ] 三套 E2E 串行通过
[ ] README 与当前事实一致
```

---

