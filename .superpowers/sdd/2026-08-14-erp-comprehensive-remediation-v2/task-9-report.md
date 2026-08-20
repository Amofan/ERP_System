# Task 9 Report: 统一 Blob 导出、busy 状态和 Mock 全量过滤导出

## 状态

DONE

## 基线与范围

- 开始前逐项核对 `pre-task-9`，brief 指定的 6 个既有文件与快照 SHA-256 完全一致。
- 根目录不是 Git 仓库；本任务未运行或伪造 commit、branch、`git status` 等证据。
- 保留 Task 8 契约：报表数据继续使用对象形 `SalesReportData`；real 导出最终请求仍为 `/api/reports/sales/export`；Mock 报表继续导出完整过滤结果。
- 未执行 Docker rebuild、部署、远程操作、migration/DDL 或持久 MySQL/Redis 写入。

## 实际变更文件

### 生产代码

1. `erp-web/src/utils/request.ts`
   - 新增精确接口 `requestBlob(config: AxiosRequestConfig): Promise<Blob>`。
   - Blob 与 JSON 共用唯一 Axios 实例、`baseURL=/api`、15 秒 timeout、Bearer token 注入、401 会话清理和登录跳转。
   - Blob JSON 错误按 Content-Type 读取并解析 `message`；timeout 归一为 `请求超时，请稍后重试`。
2. `erp-web/src/api/adapter.ts`
   - 删除 adapter 内直接 `axios.get`；改用共享 `requestBlob`。
   - 报表相对路径保持 `/reports/sales/export`，叠加共享 baseURL 后为 `/api/reports/sales/export`。
   - 其他模块保持 `/api/export/{module}`。
   - Mock 导出改为调用 `mockService.export`。
3. `erp-web/src/mock/service.ts`
   - 抽取无分页副作用的业务过滤、销售报表过滤和报表明细聚合函数。
   - `list` 与 `export` 复用同一过滤规则；`export` 不应用 `page/pageSize` 截断。
   - 报表查询与报表导出复用同一过滤及聚合逻辑。
4. `erp-web/src/components/common/BusinessTablePage.vue`
   - 新增 `exporting` 防重守卫、loading/disabled、错误提示和 `finally` 恢复。
   - Mock 导出使用完整过滤集合，文件名为 `{标题}-mock.csv`；real 仍为 XLSX。
5. `erp-web/src/views/reports/sales.vue`
   - 将异步 Mock 报表导出纳入与 real 相同的 `exporting`、错误处理和 `finally` 生命周期。
   - 双击只触发一次；Mock 文件名为 `销售报表-mock.csv`；real 仍为 `销售报表.xlsx`。

### 测试与证据

6. `erp-web/tests/request.test.ts`（新增）
7. `erp-web/tests/export.test.ts`（新增）
8. `erp-web/tests/sales-report.test.ts`（同步 Mock 文件名及 adapter 导出契约断言）
9. `erp-web/e2e/real-adapter.spec.ts`（扩展 download 场景的连续点击、disabled 和单请求断言）
10. `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-9-red-proof.log`
11. `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-9-green-proof.log`
12. `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-9-report.md`

## 实现映射

| Brief 要求 | 实现与证据 |
| --- | --- |
| requestBlob 共用共享配置 | `request.ts` 仅保留一个 `axios.create`，Blob 通过同一 `service.request` 发出 |
| token、成功 Blob | `request.test.ts` 验证 Bearer header、baseURL、15000ms timeout、Blob 原样返回 |
| Blob JSON 错误 | 验证 `application/json` Blob 的 `message` 被提取 |
| timeout | 验证 `ECONNABORTED` 归一文案 |
| 401 | 验证 auth store 与三项 auth storage 清空，路径切换到 `/login` |
| 双击防重与 busy | 业务表、报表两个组件测试均验证 pending 时仅 1 次导出、按钮 disabled/loading、完成后恢复 |
| Mock 全量过滤导出 | 真实 `mockService` 构造并导出 205 条匹配记录，`pageSize=10` 仍得到 205 条；页面测试同时验证筛选条件和当前页 10 条不影响导出 |
| Mock 文件名 | 业务页 `{标题}-mock.csv`，报表 `销售报表-mock.csv` |
| real 路由与 XLSX | adapter 保持 `/api/reports/sales/export`；isolated-H2 E2E 验证 `销售报表.xlsx` 下载与单请求 |

## TDD 原始证据

### RED

命令：

```powershell
cd erp-web
npm test -- --run tests/request.test.ts tests/export.test.ts
```

结果：exit 1；2 个 test files 失败，7 个 tests 失败。

- 4 个 request 用例因 `requestBlob is not a function` 失败。
- 3 个导出用例因 Mock 页面未调用全量导出链路、双击未受共享 busy 控制而失败（期望 1 次，实际 0 次）。
- 原始输出：`task-9-red-proof.log`。

### GREEN

命令 1：

```powershell
cd erp-web
npm test -- --run tests/request.test.ts tests/export.test.ts
```

结果：exit 0；2 个 test files 通过，8 个 tests 通过，0 失败。

命令 2：

```powershell
cd erp-web
npx playwright test -c playwright.real.config.ts -g 'download'
```

结果：exit 0；1 个 isolated-H2 real E2E 通过，0 失败。

原始输出与两个 exit code：`task-9-green-proof.log`。

## 扩展验证

- `npm test -- --run`：11 个 test files、74 个 tests 全部通过，0 失败。
- `npm run build`：`vue-tsc -b && vite build` exit 0，2317 modules transformed。
- 构建仅保留依赖 PURE 注释和大 chunk 的现有告警；无 TypeScript 或构建错误。

## 自审

- 唯一 Axios 实例：全仓前端源码仅 `request.ts` 有一个 `axios.create`；adapter 无第二实例、无直接 Axios Blob 调用。
- 路由：报表相对路径 `/reports/sales/export` 与共享 `/api` 组合为精确 real 路由；其他模块仍为 `/api/export/{module}`。
- 错误链：Blob JSON、timeout、401 与普通请求共用响应错误处理；401 同时清理 Pinia auth 状态和 localStorage。
- 并发：两个页面都在任何 await 前设置同步 guard；成功、错误均由 `finally` 恢复按钮。
- Mock 完整性：纯过滤函数不读取或修改分页；205 条测试跨越 10、100 两个常见截断边界。
- 兼容性：未回退 `SalesReportData` 对象形；real 文件名仍为 XLSX，Mock CSV 明确带 `-mock`。
- 变更范围：除为新文件名/adapter 契约更新既有 `sales-report.test.ts` 外，没有无关重构。

## 未验证项与剩余限制

- real E2E 按 brief 只运行 `download` 场景，未逐一下载验证所有业务模块的 XLSX 内容；共享 adapter 路由由单元/静态检查覆盖。
- 未在持久 MySQL/Redis 或 Docker Compose 环境运行，这是明确禁止范围；本轮 real E2E 仅启动隔离 Spring test profile/H2 和隔离前端。
- 未执行部署、远程写入或真实浏览器人工下载检查；Playwright Chrome 已验证下载事件、文件名、非空文件、busy 与单请求。

## 数据库审批状态

- 审批：不需要且未请求。
- 原因：没有 migration、DDL、数据修复或持久数据库写入。
- 实际数据库活动：仅 brief 允许的 isolated-H2 real E2E 只读报表/登录链路；未触碰 MySQL/Redis 持久状态。

---

## Fix Round 1: 单一导出通知与 Axios 诊断上下文

### 状态

DONE

### 修复范围

仅关闭 `task-9-review.md` 的 Important finding：real 导出失败被共享 interceptor 和页面 catch 重复提示，同时 interceptor 以新 `Error` 替换 `AxiosError`，导致 code、status、headers、config、cause 和 Axios 身份丢失。

实际变更：

1. `erp-web/src/utils/request.ts`
   - 增加弱引用通知登记与 `wasRequestErrorNotified(error)` 查询。
   - 共享 interceptor 仍是 real 请求的唯一通知 owner。
   - 将归一化文案写回原始 `AxiosError.message`，随后 reject 同一个原始错误对象，不再创建 `new Error(message)`。
   - 原错误的 Axios 身份、code、response/status/headers、config 和 cause 保持可检查。
2. `erp-web/src/components/common/BusinessTablePage.vue`
   - 页面 catch 仅对未被共享请求层通知的错误显示消息；real 请求不重复提示，Mock/本地错误仍由页面提示。
3. `erp-web/src/views/reports/sales.vue`
   - 采用相同通知 ownership；保留 `finally` busy 恢复。
4. `erp-web/tests/request.test.ts`
   - 增强 Blob JSON、timeout、401 断言，验证 reject 的是同一个 AxiosError 且保留 code/status。
   - 新增普通网络错误及 cause 保留断言。
5. `erp-web/tests/export.test.ts`
   - 新增 real 业务 Blob JSON、real 报表 timeout、real 401、Mock 拒绝四条回归测试。
   - 均验证消息精确一次与 busy 恢复；401 另验证跳转 `/login`。
6. 原始证据：`task-9-fix-round-1-red.log`、`task-9-fix-round-1-green.log`。

### Fix Round 1 RED

命令：

```powershell
cd erp-web
npm test -- --run tests/request.test.ts tests/export.test.ts
```

结果：exit 1；2 个 test files 失败；12 个 tests 中 6 失败、6 通过。

- real 业务 Blob JSON 导出：期望 1 条消息，实际 2 条。
- real 报表 timeout 导出：期望 1 条消息，实际 2 条。
- Blob JSON、timeout、普通网络错误：reject 对象不再是原 AxiosError。
- 401：reject 对象不再是 AxiosError，status/code 上下文丢失。

原始日志：`task-9-fix-round-1-red.log`，含 `RED_EXIT_CODE=1`。

### Fix Round 1 GREEN

最终原始日志 `task-9-fix-round-1-green.log` 顺序记录以下命令及 exit code：

1. `npm test -- --run tests/request.test.ts tests/export.test.ts`
   - exit 0；2 个 files、13 个 tests 全部通过。
2. `npm test -- --run`
   - exit 0；11 个 files、79 个 tests 全部通过。
3. `npx vue-tsc -b`
   - exit 0；无类型错误。
4. `npm run build`
   - exit 0；2317 modules transformed，生产构建成功。
5. `npx playwright test -c playwright.real.config.ts -g 'download'`
   - exit 0；isolated-H2 download E2E 1/1 通过。

构建仍只有依赖 PURE 注释与 chunk 大小告警，没有新增错误。

### Fix Round 1 自审

- 单一通知：real Blob JSON、timeout、401 各由 interceptor 提示一次；页面识别同一已通知错误后不再提示。
- Mock 反馈：Mock 不经过 interceptor，页面 catch 仍精确提示一次。
- 诊断上下文：测试以对象身份 `toBe(originalError)` 验证原 AxiosError 未被替换，同时覆盖 `ERR_BAD_RESPONSE`、`ECONNABORTED`、`ERR_NETWORK`、400/401 status 与 cause。
- busy：四类拒绝路径均等待并断言按钮恢复 enabled；同步防重 guard 未改动。
- 契约未回退：仍只有一个 `axios.create`；exact real routes、Blob JSON 提取、auth cleanup、205 条 Mock 全量导出、`-mock.csv`、real XLSX 和对象形 `SalesReportData` 均保持不变。
- 明确未处理独立 Minor：E2E file-stat/XLSX-signature finding 未在本轮修改。

### Fix Round 1 未验证项与数据库审批

- 未运行持久 MySQL/Redis、Docker Compose、migration/DDL、部署、凭据或远程操作。
- 数据库审批不需要且未请求；唯一数据库活动是允许的 isolated Spring test profile/H2 download E2E。
- 未扩大到其他非导出通知流程；本轮只修复 dispatch 指定的 Important finding。
