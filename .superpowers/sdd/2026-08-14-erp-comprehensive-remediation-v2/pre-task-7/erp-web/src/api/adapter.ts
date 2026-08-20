import type { BusinessRecord, PageQuery, PageResult } from '@/types/common'
import { mockService } from '@/mock/service'
import request from '@/utils/request'
import axios from 'axios'

const isMock = import.meta.env.VITE_USE_MOCK !== 'false'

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
  dashboard: async () => {
    if (isMock) return mockService.dashboard()
    const [summary, salesTrend, productRatio, todos, recentDocuments, inventoryAlerts] = await Promise.all([
      request.get('/dashboard/summary'), request.get('/dashboard/sales-trend', { params: { range: '9m' } }),
      request.get('/dashboard/product-sales-ratio'), request.get('/dashboard/todo-list'),
      request.get('/dashboard/recent-documents'), request.get('/dashboard/inventory-alerts'),
    ]) as unknown as [Record<string, number>, { month: string; value: number }[], { name: string; value: number }[], unknown[], BusinessRecord[], BusinessRecord[]]
    const definitions = [
      ['salesOrderAmount','销售订单金额','salesMoM','ShoppingCart','#4c8dff'], ['purchaseOrderAmount','采购订单金额','purchaseMoM','ShoppingBag','#21b890'],
      ['inventoryValue','库存总价值','inventoryMoM','Box','#7c5cfc'], ['receivableAmount','应收账款','receivableMoM','Wallet','#f59e0b'],
      ['payableAmount','应付账款','payableMoM','CreditCard','#ef5b63'], ['productionOrderCount','生产订单数','productionMoM','SetUp','#6f9dfb'],
    ]
    return { summary: definitions.map(([key,label,change,icon,color], index) => ({ key,label,value:summary[key as string]??0,change:summary[change as string]??0,icon,color,count:index===5 })), months:salesTrend.map(v=>v.month), salesTrend:salesTrend.map(v=>v.value), productRatio, todos, recentDocuments, inventoryAlerts }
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
