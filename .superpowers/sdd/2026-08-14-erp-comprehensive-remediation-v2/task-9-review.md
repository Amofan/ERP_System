# Task 9 Independent Review

## Verdict

- **Spec compliance:** CHANGES_REQUESTED
- **Code quality:** CHANGES_REQUESTED
- **Overall:** CHANGES_REQUESTED
- **Task 9 approved:** No
- **Open findings:** Critical 0 / Important 1 / Minor 2

共享 Axios、精确导出路由、同步 busy 守卫和 Mock 全量过滤导出均已实现，当前源码也与 `post-task-9` 快照逐文件一致。但真实导出失败会由共享响应拦截器和页面 catch 各弹一次错误，同时拦截器把原始 `AxiosError` 替换为无 cause 的普通 `Error`。这直接违反审查包要求的“无重复消息、无上下文吞失”，因此本任务暂不批准。

## Findings

### Critical

None.

### Important

#### 1. 真实导出失败会重复弹错，并丢失原始 Axios 诊断上下文

位置：

- `E:\erp-houtai-management-system\erp-web\src\utils\request.ts:68`
- `E:\erp-houtai-management-system\erp-web\src\utils\request.ts:70`
- `E:\erp-houtai-management-system\erp-web\src\utils\request.ts:75`
- `E:\erp-houtai-management-system\erp-web\src\components\common\BusinessTablePage.vue:65`
- `E:\erp-houtai-management-system\erp-web\src\views\reports\sales.vue:98`

`requestBlob` 复用共享实例后，任何 HTTP 错误、timeout 或 401 都先在响应拦截器执行 `ElMessage.error(message)`，随后以 `new Error(message)` 拒绝。两个导出页面又在 catch 中对同一异常执行一次 `ElMessage.error(...)`。因此普通真实导出错误和 timeout 会稳定出现两条相同消息；401 还会在清理认证并触发登录导航前后产生重复提示。

同一处 `Promise.reject(new Error(message))` 还丢弃了原始 `AxiosError` 的 `code`、`response.status`、headers、config 和 cause。上层只剩字符串，无法区分网络中断、HTTP 403、401 或其他服务端失败，也不利于诊断。审查包明确要求 Blob/JSON 错误链不得产生重复消息或吞失上下文，当前实现不满足。

建议明确唯一的展示责任：要么共享请求层只归一化并保留/附加原始错误，由页面展示；要么请求层统一展示，页面只负责 busy 恢复且不再次弹同一错误。归一化时应保留原 `AxiosError`，例如更新其 message 后继续 reject，或创建带 `cause` 和必要状态字段的领域错误。增加断言每次失败只出现一次消息，并能读取状态/code/cause 的回归测试。

### Minor

#### 2. busy 测试只覆盖成功完成，没有锁住要求中的错误展示和失败后恢复

位置：

- `E:\erp-houtai-management-system\erp-web\tests\export.test.ts:119`
- `E:\erp-houtai-management-system\erp-web\tests\export.test.ts:142`
- `E:\erp-houtai-management-system\erp-web\tests\request.test.ts:55`
- `E:\erp-houtai-management-system\erp-web\tests\request.test.ts:67`
- `E:\erp-houtai-management-system\erp-web\tests\request.test.ts:77`

两个组件 busy 用例都只 resolve pending promise，然后检查按钮恢复；没有 reject 用例验证 `finally`、错误文案和消息次数。请求用例也没有 spy `ElMessage.error`，且没有普通无 response 网络错误用例。这使上面的重复提示缺陷在 8/8 targeted tests 中仍然通过。补测业务页和报表页的 rejected export，并断言按钮恢复、只显示一次归一化消息；请求层补一个 ordinary network error 及原始错误上下文断言。

#### 3. real download E2E 的文件证据既未 await，也没有断言文件非空或 XLSX 内容

位置：

- `E:\erp-houtai-management-system\erp-web\e2e\real-adapter.spec.ts:191`
- `E:\erp-houtai-management-system\erp-web\e2e\real-adapter.spec.ts:193`

`expect(fs.stat(path)).resolves...` 没有 `await`，而且 `size: expect.any(Number)` 对 0 字节也成立。当前用例可靠验证了精确请求路由、建议文件名和单请求 busy 行为，但不足以支撑实现报告中的“非空文件”结论，也没有检查 XLSX ZIP magic bytes。应 await stat 并断言 `size > 0`，必要时读取前四字节断言 XLSX/ZIP 签名 `PK\x03\x04`。

## Confirmed Compliance

- 前端源码只有一个 `axios.create`，位于 `E:\erp-houtai-management-system\erp-web\src\utils\request.ts:8`；adapter 不再直接调用 Axios。
- `requestBlob` 通过同一 `service.request` 强制 `responseType: 'blob'`，成功 Blob 在共享响应拦截器中不会经过 JSON `ApiResult` unwrap（`E:\erp-houtai-management-system\erp-web\src\utils\request.ts:61-66`, `:79-80`）。
- `/api` base URL、15000ms timeout 和 Bearer token 注入由共享实例承担（`E:\erp-houtai-management-system\erp-web\src\utils\request.ts:8-14`）。JSON error Blob 会按 JSON Content-Type 提取 backend `message`，timeout 使用指定用户文案（`:33-43`）。
- 401 路径调用 auth store `logout()`，该方法会清理 token、user、must-change-password 的 Pinia 状态和三项 localStorage，然后导航到 `/login`（`E:\erp-houtai-management-system\erp-web\src\utils\request.ts:46-59`, `:71-74`; `E:\erp-houtai-management-system\erp-web\src\stores\auth.ts:56-63`）。
- adapter 使用相对 `/reports/sales/export` 和 `/export/{module}`，与共享 `/api` 合成精确 `/api/reports/sales/export` 和 `/api/export/{module}`，没有双 `/api`（`E:\erp-houtai-management-system\erp-web\src\api\adapter.ts:142-146`）。
- 两个导出入口都在首个 await 前设置同步 `exporting` 守卫，模板同时绑定 loading/disabled，并由 `finally` 恢复（`E:\erp-houtai-management-system\erp-web\src\components\common\BusinessTablePage.vue:58-66`, `:152`; `E:\erp-houtai-management-system\erp-web\src\views\reports\sales.vue:91-100`, `:143`）。
- Mock business list/export 复用 `filterBusinessRows`，export 不读取分页；Mock report/export 复用 `filterSalesReportRows` 和 `salesReportDetails`。205 条真实 mockService 回归证明未截断到当前页或 100 条（`E:\erp-houtai-management-system\erp-web\src\mock\service.ts:120-157`, `:236-247`; `E:\erp-houtai-management-system\erp-web\tests\export.test.ts:72-92`）。
- Mock 文件名以 `-mock.csv` 结束，real 文件名保持 `.xlsx`；Task 8 的对象形 `SalesReportData`、四 KPI、两条趋势 series 和可见分页没有回退（`E:\erp-houtai-management-system\erp-web\src\api\adapter.ts:32-38`; `E:\erp-houtai-management-system\erp-web\src\views\reports\sales.vue:101-120`, `:147-149`）。

## Evidence Review

- RED transcript is credible: 4 requestBlob tests failed because the API did not exist, and 3 export lifecycle tests failed because the old Mock paths bypassed the new adapter/busy contract.
- GREEN transcript records targeted Vitest 8/8 and isolated-H2 download E2E 1/1 with exit code 0. The supplied `NO_COLOR`/`FORCE_COLOR` warnings are runner-environment noise and do not indicate a functional failure.
- The report claims full Vitest 74/74 and production build success, but their full transcripts were not included in the review package. Per the package constraint, no broad suite was rerun during this review.
- No persistent database/Redis write, migration, Docker rebuild, deployment, credential access, or remote-state change was performed during review.

## Assessment

**Task quality:** Needs fixes

**Task 9 approved:** No

**Open counts:** Critical 0, Important 1, Minor 2

**Reasoning:** The core shared-client, route, busy-state, XLSX/Mock filename, and full Mock export behavior is sound. Approval is blocked by the user-visible duplicate error notification and the loss of original request context on the exact real export failure path introduced by this task.
