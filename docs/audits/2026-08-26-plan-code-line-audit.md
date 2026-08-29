# ERP 计划与代码逐项审计

**审计日期：** 2026-08-26

**审计方法：** 将现行产品/BOM计划的每个任务、接口、文件责任和验收命令与当前源码、迁移、自动化测试、真实 Compose 结果逐项比对。历史“先写失败测试”步骤只在存在当时日志时才记为可证；不从当前通过的代码倒推其历史执行过程。

**时态说明：** 以下矩阵是收口实施前的审计快照。其列出的残余已在同日由 `docs/superpowers/plans/2026-08-26-product-bom-regression-and-plan-closure.md` 执行；最终证据追加于本文末尾和 `docs/audits/2026-08-26-generic-product-bom-gap-closure-verification.md`。

## 审计范围与文档治理

| 计划文档 | 文档状态 | 审计结论 |
|---|---|---|
| `docs/superpowers/plans/2026-08-26-generic-erp-product-bom-contract-gap-closure.md` | 现行的产品/BOM缺口修复计划，但所有复选框仍未勾选 | 核心实现大部分完成；前端回归矩阵、页面级409单测、精确断言和证据收口未完成。 |
| `docs/superpowers/plans/2026-08-20-generic-erp-product-bom-completion.md` | 清单已全勾选，但标题仍是“已批准执行” | 实现和主要验证已有证据；状态标题与当前事实不一致，且需引用新的收口计划。 |
| `docs/superpowers/plans/2026-08-20-generic-erp-product-bom-neutralization.md` | 已明确被完成计划接管 | 文档治理正确，不作为独立实施依据。 |
| `docs/superpowers/plans/2026-08-17-frontend-domain-customization-history.md`、`2026-08-17-product-bom-foundation-history.md` | 明确标为历史/已替代 | 文档治理正确，不作为独立实施依据。 |
| `docs/superpowers/plans/2026-08-15-erp-persistent-environment-closure.md` | 历史环境闭环计划 | V2结论已被后续V3/V4持久迁移超越；历史记录可保留，但需加链接说明当前库已到V4。 |
| `docs/superpowers/plans/2026-08-14-erp-comprehensive-remediation-v2.md`、`2026-08-14-erp-plan-gap-closure.md` | 仍呈现为可执行计划，复选框未反映后续实现 | 本次未将早期128步逐条倒推为“已完成”；应在文档收口任务中明确归档/替代关系，避免继续被误认为当前待办。 |
| `docs/superpowers/plans/2026-08-15-ant-design-pro-ui.md` | 未标注历史状态，且内容要求改为 Ant Design Pro | 当前项目继续使用 Vue/Element Plus；该计划不应被当作现行实现承诺，应标为未采用或已替代。 |

## 当前源码与验收矩阵

| 2026-08-26 主计划任务 | 实现状态 | 当前证据 | 未闭环项 |
|---|---|---|---|
| Task 1：销售明细审计字段 | 完成 | `SalesOrderItem` 继承 `BaseEntity`；H2/Compose schema 使用非空审计列；H2 API 与 Testcontainers 应用路径覆盖创建、替换明细的时间戳。 | “先失败再修复”的历史过程没有保留日志，不能回填为已证实。 |
| Task 2：BOM数值语义 | 实现完成，回归矩阵不完整 | 后端 DTO/Service 校验数量、损耗率四位精度和非负整数排序；Mock、抽屉也执行等价校验。 | 前端未逐项覆盖 canonical 表中的 `quantity=0/Infinity`、`lossRate=-0.0001/100.00001/NaN`、`sequenceNo=-1/Infinity` 等运行时输入。 |
| Task 3：图片 URL 与 BOM错误语义 | 实现完成，Mock业务错误矩阵不完整 | 后端、Mock、Catalog 抽屉均使用单`/`相对路径或无 userInfo 的 HTTPS；后端覆盖失效成品、自引用、重复物料、缺失物料、停用物料、stale 等。 | Mock 侧尚未直接回归无效成品、重复物料、自引用三类错误；后端 `createExpecting` 仍使用包含匹配，不够精确。 |
| Task 4：409冲突恢复 | 行为完成，单测层缺口 | 页面只在保存成功后关闭；真实 H2 适配器 E2E 已证明409后抽屉、版本、备注和用量保留。 | 缺少挂载 `views/bom/index.vue` 的页面级单测，不能用 E2E 替代。 |
| Task 5：重验与证据 | 大部分完成 | 本轮 `mvn test` 为143通过/8跳过；`npm test` 为119通过；`vue-tsc`、生产构建通过；MySQL迁移测试5通过；Compose烟测通过。 | 主计划复选框和安全边界仍未反映用户后来批准的V3/V4持久迁移；旧计划文档层级未完全收口。 |

## 本轮新运行证据

| Command | Result |
|---|---|
| `mvn test` | 143 tests, 0 failures, 0 errors, 8 skipped |
| `mvn "-Dtest=FlywayMigrationMySqlTest" test` | 5 tests, 0 failures, 0 errors, 0 skipped；一次性 MySQL 8.4 覆盖 V1-V4 |
| `npm test` | 18 files, 119 tests passed |
| `npx vue-tsc --noEmit -p tsconfig.app.json` | exit 0 |
| `npm run build` | exit 0；仅 Rollup `#__PURE__` 与大 chunk 警告 |
| `npm run test:e2e:compose` | 1 passed；真实 Compose UI/API 冒烟 |
| 旧领域残留扫描 | 在代码、配置、SQL、README 中为0匹配；文档目录按历史资料排除 |

## 结论

**当时不应把当前计划声明为完全完成。** 产品/BOM的生产实现、持久迁移和端到端路径已闭环，但计划要求的前端 canonical 回归矩阵、页面级409回归、后端精确错误文本断言，以及计划文档状态治理仍未完成。后续工作已转入 `docs/superpowers/plans/2026-08-26-product-bom-regression-and-plan-closure.md`。

## 收口结果（2026-08-26）

| 审计残余 | 收口证据 |
|---|---|
| 前端 13 组 canonical 数值与 Mock 业务错误 | `bom-api.test.ts` 与 `bom-editor.test.ts` 覆盖所有向量、拒绝不写入和抽屉不提交；全量 Vitest 为 19 文件、132 测试通过。 |
| 页面级 stale 409 保留 | 新增 `bom-page.test.ts`，验证版本号、备注、数值用量和打开抽屉保留，并确认不会重新加载列表。 |
| 后端精确错误文本 | `ProductBomIntegrationTest` 使用精确 JSONPath 值匹配；Bean Validation 数值错误以真实接口返回的完整字段前缀文本断言。 |
| 文档治理 | 2026-08-14/15 历史计划已标明归档或未采用，2026-08-20 完成计划和持久环境历史已链接至当前证据。 |

**当前结论：** 本审计不再定义活动待办；其列出的回归和文档缺口均已收口。保留风险仅包括 Flyway 对 MySQL 8.4 的兼容性警告，以及 Compose 页面烟测登录会更新 `last_login_at` 并写入登录审计，详见验证报告。
