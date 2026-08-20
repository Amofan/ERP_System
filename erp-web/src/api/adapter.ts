import type { BusinessRecord, PageQuery, PageResult } from '@/types/common'
import type { DashboardSummary, DashboardTodo, DashboardTrendPoint, InventoryAlert, ProductSalesRatio, RecentDocument } from '@/types/dashboard'
import type { CategorySales, CustomerSalesRank, SalesReportDetail, SalesReportSummary, SalesTrendPoint } from '@/types/reports'
import { mockService } from '@/mock/service'
import request, { requestBlob } from '@/utils/request'

const isMock = import.meta.env.VITE_USE_MOCK !== 'false'

export type DashboardRange = '6m' | '9m' | '12m'

export interface DashboardData {
  summary: { key: string; label: string; value: number; change: number | null; available: boolean; icon: string; color: string; count?: boolean }[]
  months: string[]
  salesTrend: number[]
  productRatio: ProductSalesRatio[]
  todos: DashboardTodo[]
  recentDocuments: RecentDocument[]
  inventoryAlerts: InventoryAlert[]
}

export interface SalesReportQuery {
  startDate?: string
  endDate?: string
  customerId?: number
  customer?: string
  category?: string
  salespersonId?: number
  page: number
  pageSize: number
}

export interface SalesReportData {
  summary: SalesReportSummary
  trend: SalesTrendPoint[]
  category: CategorySales[]
  customerTop: CustomerSalesRank[]
  details: PageResult<SalesReportDetail>
}

const dashboardDefinitions = [
  ['salesOrderAmount', '本月家具订单额', 'salesMoM', 'salesMoMAvailable', 'ShoppingCart', '#4c8dff'],
  ['purchaseOrderAmount', '原材料采购额', 'purchaseMoM', 'purchaseMoMAvailable', 'ShoppingBag', '#21b890'],
  ['inventoryValue', '成品与物料库存值', 'inventoryMoM', 'inventoryMoMAvailable', 'Box', '#7c5cfc'],
  ['receivableAmount', '待回款金额', 'receivableMoM', 'receivableMoMAvailable', 'Wallet', '#f59e0b'],
  ['payableAmount', '应付账款', 'payableMoM', 'payableMoMAvailable', 'CreditCard', '#ef5b63'],
  ['productionOrderCount', '家具生产任务', 'productionMoM', 'productionMoMAvailable', 'SetUp', '#6f9dfb'],
] as const

const toDashboardSummary = (summary: DashboardSummary) => dashboardDefinitions.map(([key, label, changeKey, availableKey, icon, color], index) => ({
  key,
  label,
  value: summary[key],
  change: summary[changeKey],
  available: summary[availableKey],
  icon,
  color,
  count: index === dashboardDefinitions.length - 1,
}))

const loadDashboardTrend = (range: DashboardRange) => request.get<DashboardTrendPoint[], DashboardTrendPoint[]>('/dashboard/sales-trend', { params: { range } })

const dashboardTrend = (range: DashboardRange): Promise<DashboardTrendPoint[]> => isMock
  ? mockService.dashboardTrend(range)
  : loadDashboardTrend(range)

const paths: Record<string, string> = {
  sales: '/sales/orders',
  purchase: '/purchase/orders',
  inventory: '/inventory/items',
  production: '/production/orders',
  receivables: '/finance/receivables',
  customers: '/customers',
  suppliers: '/suppliers',
  users: '/system/users',
}

const getPath = (module: string) => {
  const path = paths[module]
  if (!path) throw new Error(`未知 API 模块：${module}`)
  return path
}

function normalizeQuery(query: PageQuery): PageQuery
function normalizeQuery(query: Partial<PageQuery>): Partial<PageQuery>
function normalizeQuery(query: Partial<PageQuery>) {
  const normalized = { ...query }
  if (Array.isArray(normalized.dateRange)) {
    normalized.startDate = normalized.dateRange[0] as string | undefined
    normalized.endDate = normalized.dateRange[1] as string | undefined
    delete normalized.dateRange
  }
  return normalized
}

export const apiAdapter = {
  list: (module: string, query: PageQuery): Promise<PageResult<BusinessRecord>> =>
    isMock ? mockService.list(module, normalizeQuery(query)) : request.get(getPath(module), { params: normalizeQuery(query) }) as never,
  get: (module: string, id: number): Promise<BusinessRecord> =>
    isMock ? mockService.get(module, id) : request.get(`${getPath(module)}/${id}`) as never,
  create: (module: string, payload: Record<string, unknown>): Promise<BusinessRecord> =>
    isMock ? mockService.create(module, payload) : request.post(getPath(module), payload) as never,
  update: (module: string, id: number, payload: Record<string, unknown>): Promise<BusinessRecord> =>
    isMock ? mockService.update(module, id, payload) : request.put(`${getPath(module)}/${id}`, payload) as never,
  remove: (module: string, id: number): Promise<void> =>
    isMock ? mockService.remove(module, id) : request.delete(`${getPath(module)}/${id}`) as never,
  action: (module: string, id: number, action: string, payload?: Record<string, unknown>): Promise<BusinessRecord> =>
    isMock
      ? mockService.action(module, id, action, payload)
      : module === 'inventory'
        ? request.post(`/inventory/${action}`, { itemId: id, ...(payload ?? {}) }) as never
        : request.post(`${getPath(module)}/${id}/${action}`, payload ?? {}) as never,
  dashboard: async (range: DashboardRange): Promise<DashboardData> => {
    if (isMock) return mockService.dashboard(range)
    const [summary, salesTrend, productRatio, todos, recentDocuments, inventoryAlerts] = await Promise.all([
      request.get<DashboardSummary, DashboardSummary>('/dashboard/summary'), loadDashboardTrend(range),
      request.get<ProductSalesRatio[], ProductSalesRatio[]>('/dashboard/product-sales-ratio'), request.get<DashboardTodo[], DashboardTodo[]>('/dashboard/todo-list'),
      request.get<RecentDocument[], RecentDocument[]>('/dashboard/recent-documents'), request.get<InventoryAlert[], InventoryAlert[]>('/dashboard/inventory-alerts'),
    ])
    return {
      summary: toDashboardSummary(summary),
      months: salesTrend.map((point) => point.month),
      salesTrend: salesTrend.map((point) => point.value),
      productRatio,
      todos,
      recentDocuments,
      inventoryAlerts,
    }
  },
  dashboardTrend,
  report: async (query: SalesReportQuery): Promise<SalesReportData> => {
    if (isMock) return mockService.report(query)
    const params = { ...query }
    const [summary, trend, category, customerTop, details] = await Promise.all([
      request.get<SalesReportSummary, SalesReportSummary>('/reports/sales/summary', { params }),
      request.get<SalesTrendPoint[], SalesTrendPoint[]>('/reports/sales/trend', { params }),
      request.get<CategorySales[], CategorySales[]>('/reports/sales/category', { params }),
      request.get<CustomerSalesRank[], CustomerSalesRank[]>('/reports/sales/customer-top', { params }),
      request.get<PageResult<SalesReportDetail>, PageResult<SalesReportDetail>>('/reports/sales/details', { params }),
    ])
    return { summary, trend, category, customerTop, details }
  },
  export: async (module: string, query: Partial<PageQuery> | SalesReportQuery = {}) => {
    const params = normalizeQuery(query as Partial<PageQuery>)
    if (isMock) return mockService.export(module, params)
    const path = module === 'reports' ? '/reports/sales/export' : `/export/${module === 'receivables' ? 'receivables' : module}`
    return requestBlob({ method: 'get', url: path, params })
  },
  receivableStatistics: () => apiAdapter.isMock ? mockService.receivableStatistics() : request.get('/finance/receivables/statistics') as never,
  changePassword: async (oldPassword: string, newPassword: string): Promise<void> => {
    if (!isMock) {
      await request.post('/auth/change-password', { oldPassword, newPassword })
      return
    }
    await new Promise((resolve) => setTimeout(resolve, 300))
    if (oldPassword !== '123456') throw new Error('原密码不正确')
    if (newPassword === oldPassword) throw new Error('新密码不能与原密码相同')
  },
  isMock,
}
