# 通用产品/BOM最终验证

**验证日期：** 2026-08-20
**状态：** 代码与隔离环境验证完成；持久迁移未执行。

## 已确认边界

- 获批本机 Compose 开发 MySQL 的 V3 历史查询返回 0 行，实施分支为 `V3_NOT_APPLIED`。
- 未执行持久 migration、DDL、数据修复、部署或远程操作。
- Flyway Testcontainers 只使用一次性 MySQL 8.4 容器。
- 不提交、不推送、不创建 PR，不删除命名卷。

## 最终结果

| 命令 | Exit | 结果 |
|---|---:|---|
| `mvn test` | 0 | 140 项，0 失败，0 错误，6 项门禁跳过 |
| `mvn clean "-Dtest=FlywayMigrationMySqlTest" test` | 0 | 3/3；空库与 V1 基线两条路径均迁移到通用 V3 |
| `npm test` | 0 | 18 个文件，105/105 |
| `npx vue-tsc --noEmit -p tsconfig.app.json` | 0 | 0 diagnostics |
| `npm run build` | 0 | 2341 modules transformed，生产构建成功 |
| `npm run test:e2e:real` | 0 | 隔离 H2 real-adapter 13/13 |
| `$env:E2E_PORT='5176'; npx playwright test e2e/erp.spec.ts e2e/catalog.spec.ts e2e/bom.spec.ts e2e/visual-matrix.spec.ts` | 0 | 40/40，其中视觉矩阵 33/33；未更新快照 |
| 旧品牌、旧行业样例与旧技术标识内容扫描 | 1 | `rg` 无匹配，结果为 0 条 |
| 旧技术文件名扫描 | 1 | `rg` 无匹配，结果为 0 条 |
| `git diff --check` | 0 | 无空白错误；仅输出既有 LF/CRLF 转换提示 |
| `docker compose stop mysql` | 0 | 仅停止本机开发 MySQL 容器，命名卷保留 |

## 本轮发现并修正

- 通用种子替换后，两个前端单测和一个销售 E2E 仍使用旧客户筛选；已改用当前通用客户并完成全量复验。
- 销售响应契约错误地将可选图片地址断言为必填；快照稳定性仍由专门的后端集成测试覆盖。
- Dashboard 缓存测试写死旧库存总值；已改为按初始值、入库数量和当前单位成本计算期望值。
- BOM排序测试夹具缺少完整类型字段；已补齐静态类型约束。
- 首次临时 MySQL 测试发现 `target/classes` 保留改名前的旧 V3 生成副本；执行 `mvn clean` 后源码只保留通用 V3，测试通过。

## 警告与限制

- Flyway 输出兼容性警告：当前版本官方测试到 MySQL 8.1，本轮临时容器为 MySQL 8.4；迁移实际执行与断言均通过。
- Maven 仍输出 Mockito/Byte Buddy 动态 agent 与 `SpyBean` 过时警告。
- Vite 仍输出第三方 PURE 注释和 ECharts、Element Plus 大 chunk 警告，不影响构建退出码。
- Playwright 仍输出 `NO_COLOR` 被 `FORCE_COLOR` 覆盖的 Node 警告。
- 视觉矩阵通过自动像素比较；此前已人工抽查工作台、客户、库存桌面视图和销售分析移动视图，无重叠、空白或文本溢出。

## 未执行操作

- 未执行持久 MySQL migration、DDL、批量回填、备份恢复或数据修复。
- 未运行 Compose 全栈、部署或远程操作。
- 未提交、推送或创建 PR。
- 本轮只读查询使用的 Compose MySQL 已停止，未执行 `down` 或卷删除。
