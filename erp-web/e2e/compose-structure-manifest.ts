export type ComposeViewport = {
  width: number
  height: number
}

export type ComposeRoute = {
  path: string
  title: string
  screenshotStem: string
  selectors: string[]
}

export const composeViewports: ComposeViewport[] = [
  { width: 1600, height: 900 },
  { width: 1920, height: 1080 },
  { width: 390, height: 844 },
]

export const composeRoutes: ComposeRoute[] = [
  {
    path: '/dashboard',
    title: '经营看板',
    screenshotStem: 'dashboard',
    selectors: ['[data-testid="app-shell"]', '.app-header', '.dashboard-heading', '.kpi-grid', '.chart-grid', '.bottom-grid'],
  },
  {
    path: '/sales/orders',
    title: '销售订单',
    screenshotStem: 'sales-orders',
    selectors: ['[data-testid="app-shell"]', '.app-header', '.business-page', '.business-page .el-table'],
  },
  {
    path: '/purchase/orders',
    title: '采购订单',
    screenshotStem: 'purchase-orders',
    selectors: ['[data-testid="app-shell"]', '.app-header', '.business-page', '.business-page .el-table'],
  },
  {
    path: '/inventory/list',
    title: '库存管理',
    screenshotStem: 'inventory-list',
    selectors: ['[data-testid="app-shell"]', '.app-header', '.business-page', '.business-page .el-table'],
  },
  {
    path: '/catalog/items',
    title: '产品与物料',
    screenshotStem: 'catalog-items',
    selectors: ['[data-testid="app-shell"]', '.app-header', '.catalog-page', '.table-region .el-table'],
  },
  {
    path: '/production/orders',
    title: '生产任务',
    screenshotStem: 'production-orders',
    selectors: ['[data-testid="app-shell"]', '.app-header', '.business-page', '.business-page .el-table'],
  },
  {
    path: '/production/boms',
    title: 'BOM管理',
    screenshotStem: 'production-boms',
    selectors: ['[data-testid="app-shell"]', '.app-header', '.bom-page', '.table-region .el-table'],
  },
  {
    path: '/finance/receivables',
    title: '应收管理',
    screenshotStem: 'finance-receivables',
    selectors: ['[data-testid="app-shell"]', '.app-header', '.business-page', '.business-page .el-table'],
  },
  {
    path: '/reports/sales',
    title: '销售分析',
    screenshotStem: 'reports-sales',
    selectors: ['[data-testid="app-shell"]', '.app-header', '.report-page', '.report-kpis', '.report-charts', '.report-table .el-table'],
  },
  {
    path: '/customers',
    title: '客户管理',
    screenshotStem: 'customers',
    selectors: ['[data-testid="app-shell"]', '.app-header', '.business-page', '.business-page .el-table'],
  },
  {
    path: '/suppliers',
    title: '供应商管理',
    screenshotStem: 'suppliers',
    selectors: ['[data-testid="app-shell"]', '.app-header', '.business-page', '.business-page .el-table'],
  },
  {
    path: '/system/users',
    title: '用户与权限',
    screenshotStem: 'system-users',
    selectors: ['[data-testid="app-shell"]', '.app-header', '.business-page', '.business-page .el-table'],
  },
]

export const composeScreenshotPath = (route: ComposeRoute, viewport: ComposeViewport) =>
  `artifacts/compose-structure/${route.screenshotStem}-${viewport.width}x${viewport.height}.png`
