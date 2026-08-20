import type { BusinessRecord, PageQuery, PageResult } from '@/types/common'
import type { DashboardSummary, DashboardTodo, DashboardTrendPoint, InventoryAlert, ProductSalesRatio, RecentDocument } from '@/types/dashboard'
import { mockService } from '@/mock/service'
import request from '@/utils/request'
import axios from 'axios'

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

type DashboardStaticData = Omit<DashboardData, 'months' | 'salesTrend'>

let realDashboardStatic: DashboardStaticData | null = null

const dashboardDefinitions = [
  ['salesOrderAmount', '销售订单金额', 'salesMoM', 'salesMoMAvailable', 'ShoppingCart', '#4c8dff'],
  ['purchaseOrderAmount', '采购订单金额', 'purchaseMoM', 'purchaseMoMAvailable', 'ShoppingBag', '#21b890'],
  ['inventoryValue', '库存总价值', 'inventoryMoM', 'inventoryMoMAvailable', 'Box', '#7c5cfc'],
  ['receivableAmount', '应收账款', 'receivableMoM', 'receivableMoMAvailable', 'Wallet', '#f59e0b'],
  ['payableAmount', '应付账款', 'payableMoM', 'payableMoMAvailable', 'CreditCard', '#ef5b63'],
  ['productionOrderCount', '生产订单数', 'productionMoM', 'productionMoMAvailable', 'SetUp', '#6f9dfb'],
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
    if (!realDashboardStatic) {
      const [summary, salesTrend, productRatio, todos, recentDocuments, inventoryAlerts] = await Promise.all([
      request.get<DashboardSummary, DashboardSummary>('/dashboard/summary'), loadDashboardTrend(range),
      request.get<ProductSalesRatio[], ProductSalesRatio[]>('/dashboard/product-sales-ratio'), request.get<DashboardTodo[], DashboardTodo[]>('/dashboard/todo-list'),
      request.get<RecentDocument[], RecentDocument[]>('/dashboard/recent-documents'), request.get<InventoryAlert[], InventoryAlert[]>('/dashboard/inventory-alerts'),
      ])
      realDashboardStatic = { summary: toDashboardSummary(summary), productRatio, todos, recentDocuments, inventoryAlerts }
      return { ...realDashboardStatic, months: salesTrend.map((point) => point.month), salesTrend: salesTrend.map((point) => point.value) }
    }
    const salesTrend = await loadDashboardTrend(range)
    return { ...realDashboardStatic, months: salesTrend.map((point) => point.month), salesTrend: salesTrend.map((point) => point.value) }
  },
  report: async (query: Record<string, unknown>) => {
    if (isMock) return mockService.report(query)
    const params = normalizeQuery(query as PageQuery)
    const [summary, trend, categories, customerTop, details] = await Promise.all([request.get('/reports/sales/summary',{params}),request.get('/reports/sales/trend',{params}),request.get('/reports/sales/category',{params}),request.get('/reports/sales/customer-top',{params}),request.get('/reports/sales/details',{params:{...params,page:1,pageSize:100}})]) as unknown as [Record<string,number>,{month:string;salesAmount:number;costAmount?:number}[],{name:string;value:number}[],{name:string;value:number}[],PageResult<Record<string,unknown>>]
    return { summary:[{label:'销售总额',value:summary.salesAmount,format:'money'},{label:'销售成本',value:summary.costAmount,format:'money'},{label:'毛利额',value:summary.grossProfit,format:'money'},{label:'毛利率',value:summary.grossMargin,format:'percent'}], months:trend.map(v=>v.month), sales:trend.map(v=>v.salesAmount), costs:trend.map(v=>v.costAmount??0), categories, customerTop, details:details.records }
  },
  export: async (module: string, query: Partial<PageQuery> = {}) => {
    if (isMock) return null
    const token = localStorage.getItem('erp_token')
    const response = await axios.get(`/api/export/${module === 'receivables' ? 'receivables' : module}`, { params: normalizeQuery(query), responseType: 'blob', headers: token ? { Authorization: `Bearer ${token}` } : undefined })
    return response.data as Blob
  },
  receivableStatistics: () => apiAdapter.isMock ? mockService.receivableStatistics() : request.get('/finance/receivables/statistics') as never,
  isMock,
}
