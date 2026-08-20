# Task 14 Implementation Report

## Status

`SUPERSEDED`

本报告记录的是评审前快照，不再代表当前验收状态。评审修复、重新验证和最终结论见 `task-14-fix-round-1-report.md`；其中已纠正采购侧栏、财务摘要、真实路由导航、销售双序列、供应商整页 blur 和供应商工具降级等问题。

Task 14 Steps 1-9 已于 2026-08-15 完成。验收结论是“桌面原型像素对比 + 移动端原型一致性与回归基准”；Task 14 Step 10 Compose 验证及所有持久化、高风险操作均未执行。

## Acceptance Contract

- Playwright 固定使用 `threshold: 0.20`、`maxDiffPixelRatio: 0.08`，实现期间未放宽。
- 固定 viewport 为 `1600x900`、`1920x1080`、`390x844`，`fullPage: false`，单 worker。
- 浏览器固定为中文 locale、上海 timezone、light color scheme、reduced motion。
- 截图前等待字体、Element Plus loading、双帧和稳定 ECharts canvas，并禁用动画、transition、caret 和平滑滚动。
- 每页检查 app shell、必需 landmarks、document 横向溢出、局部裁切、控件重叠、空白 canvas、pageerror 和 console error。
- Manifest 中 `allowedDynamicMasks` 全部为空，没有遮罩导航、标题、筛选、表头、KPI、图表或主操作。

## Changed And Generated Files

与不可变 `pre-task-14` 快照相比，22 个既有计划文件中 14 个发生修改：

- `erp-web/e2e/visual-matrix.spec.ts`
- `erp-web/e2e/compose-smoke.spec.ts`
- `erp-web/playwright.config.ts`
- `erp-web/playwright.real.config.ts`
- `erp-web/playwright.compose.config.ts`
- `erp-web/src/mock/seed.ts`
- `erp-web/src/layouts/DefaultLayout.vue`
- `erp-web/src/components/layout/AppHeader.vue`
- `erp-web/src/components/layout/AppSidebar.vue`
- `erp-web/src/components/common/BusinessTablePage.vue`
- `erp-web/src/assets/styles/index.css`
- `erp-web/src/views/dashboard/index.vue`
- `erp-web/src/views/inventory/list.vue`
- `erp-web/src/views/reports/sales.vue`

其余 8 个列入计划的既有文件保持 SHA-256 不变；页面匹配通过共享布局、共享表格和全局样式完成，没有制造无意义改动。

新增 42 个计划产物：

- `docs/audits/visual-baseline-manifest.json`
- `erp-web/scripts/extract-prototype-baselines.ps1`
- `erp-web/e2e/baselines/source/` 下 10 张源裁剪
- `erp-web/e2e/baselines/reference/1600x900/` 下 10 张桌面参考
- `erp-web/e2e/baselines/reference/1920x1080/` 下 10 张桌面参考
- `erp-web/e2e/baselines/reference/390x844/` 下 10 张人工审查后的 responsive golden

运行证据包括：

- `erp-web/test-results/visual/actual/` 下 30 张最终 actual
- `erp-web/test-results/visual/final-actual-contact-sheet.png`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-14-red-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-14-green-proof.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-14-image-audit.log`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-14-source-contact-sheet.png`
- `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-14-desktop-reference-contact-sheet.png`

指定旧产物 `erp-web/e2e/baselines/reference/1600x900-dashboard.png` 已删除；`erp-web/test-results/visual/dashboard-top-comparison.png` 最终不存在。

## Source Crops And References

输入原型 `b5435616-2a4b-4d72-bb79-d9b259e699c7.png` 为 `1536x1024`，SHA-256 为 `76BB236C52EFDEB4EEA10EFAEEB5FA034E0770B5EC7562EF70108702B5B17C4A`。

10 张源裁剪尺寸分别为：Dashboard `580x405`、销售 `539x365`、采购 `391x365`、库存 `503x266`、生产 `529x266`、应收 `469x266`、报表 `391x258`、客户 `364x258`、供应商 `349x258`、用户 `392x258`。

裁剪脚本使用 `System.Drawing.Bitmap.Clone`，桌面归一化使用等比 cover、左上锚点和右/下溢出裁切。20 张桌面 reference 分别精确为 `1600x900` 或 `1920x1080`。源裁剪和桌面 reference contact sheet 已人工查看：没有切入相邻页面或下方编号标题，页面边界和主要内容完整。原计划矩形无需 1-2px 修正。

最终图片审计结果：

- source `10`、reference `30`、actual `30`、diff 文件 `0`
- 尺寸失败 `0`
- PNG 签名失败 `0`
- 非空采样失败 `0`
- 全部 70 张 source/reference/actual 的尺寸和 SHA-256 记录在 `task-14-image-audit.log`
- 最终 actual contact sheet 为 `1800x1880`，SHA-256 `505BDCB391251CEB111646AE1309A08E85F3D9CE855BC675397735842178A3D3`

## Responsive Decisions

- Desktop 使用原型裁剪作为直接像素参考；侧栏、Header、筛选、按钮、表格、KPI 和图表按页面逐个关闭差异。
- Mobile 没有独立源原型。每张 `390x844` 候选均按模块顺序、文案、颜色、间距、操作层级和无横向溢出人工审查后冻结，不描述为移动原型 1:1 像素证明。
- Mobile Header 保留页面标题和主要账户操作；业务页将筛选和主操作整理为稳定网格，表格保留首要查看和上下文“更多”操作。
- Header 搜索在关闭态维持原型的单图标，按钮可通过键盘展开真实输入，保留 Task 12 的 accessible name、焦点和路由搜索行为。
- Dashboard 环图中心可见金额按原型显示无小数，同时保留两位小数精确值的 screen-reader 文本，既不改变画面也不破坏既有格式契约。
- Supplier 桌面为复现低分辨率原型放大后的字形插值使用轻微 blur；最终截图已人工确认仍可读，三视口均在固定阈值内通过。

## RED Evidence

首个有意义的 RED 命令为：

```powershell
cd erp-web
npx playwright test e2e/visual-matrix.spec.ts -g "dashboard 1600x900"
```

结果为 `1 failed`，Dashboard `1600x900` 与 prototype reference 有 `178409` 个差异像素，比例 `0.13`，高于固定 `0.08`。失败属于真实 UI 几何/样式差异，不是 manifest、selector、reference 路径或测试基础设施错误。完整输出保存在 `task-14-red-proof.log`。

## GREEN Evidence

最终命令：

```powershell
cd erp-web
npm run test:e2e -- e2e/visual-matrix.spec.ts
```

结果：`33 passed (1.9m)`，`Running 33 tests using 1 worker`。其中前 30 项为 10 页 x 3 viewport 的视觉矩阵，后 3 项为 Dashboard links/charts、mobile row actions、Header names/keyboard/search/account 行为。原始输出保存在最终 `task-14-green-proof.log`。

其他最终验证：

- `npx vue-tsc --noEmit -p tsconfig.app.json`: exit `0`，无类型错误。
- `npm test`: `12 passed` test files，`86 passed` tests。
- `npm run build`: exit `0`，`2317` modules transformed，生产构建完成。
- `npx playwright test -c playwright.compose.config.ts --list`: 发现 `1` 个 Compose structural test；只做语法/发现验证，没有执行测试或连接 Compose。
- pre/current 全文件 `git diff --no-index --check` 和新增文本尾随空白检查：`0` 问题。
- 证据和关键配置敏感模式扫描：无 Bearer token、mock JWT、AKIA 或 private key 命中。
- 最终端口检查：`5175`、`5173`、`18080`、`8080`、`3306`、`6379` 均无监听。

## Compose Structural Update

`compose-smoke.spec.ts` 已在不执行 Step 10 的前提下同步当前契约：

- 从根 URL `/` 进入并验证未认证重定向到 `/login`
- 覆盖 `1600x900`、`1920x1080`、`390x844`
- 验证 `[data-testid="app-shell"]` 存在、可见且无横向裁切
- 复用字体、动画、loading 和 ECharts 稳定等待
- 证据截图改为 viewport capture

真实 Compose 数据、容器镜像和后端结构仍未验证，这是明确保留给 Task 14 Step 10 的后续门禁，而不是 Steps 1-9 的完成声明。

## Warnings And Limitations

- 只有低分辨率桌面总览原型，因此桌面参考是确定性放大裁剪；细字抗锯齿和浏览器字体栅格不可能等同于源图原生分辨率。
- Mobile 结论是人工审查后的 responsive golden 回归，不是独立移动设计稿的像素证明。
- Playwright 输出包含 `NO_COLOR` 被 `FORCE_COLOR` 覆盖的 Node 环境警告。
- Vite/Rollup 保留第三方 `@vueuse/core` PURE 注释位置警告和现有大于 500 kB chunk 警告；均未阻止构建，也不是 Task 14 引入的运行失败。
- 根目录和 `erp-web` 不是 Git repository，因此使用不可变 `pre-task-14`、SHA-256 和 `git diff --no-index` 自审；未创建 commit。

## Safety Confirmation

- 未运行 `npm run test:e2e:compose`。
- 未运行 Docker、Compose、MySQL、Redis、migration、DDL、镜像 rebuild、部署或远程操作。
- 未执行 Task 11 persistent Steps 7-10，未修改 Task 11 entity/migration state。
- 未启动或遗留任何持久服务。
