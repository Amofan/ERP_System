import type { BusinessRecord, LookupKey, OptionItem, PageQuery, PageResult } from '@/types/common'
import type { DashboardRange } from '@/api/adapter'
import type { SalesReportData, SalesReportQuery } from '@/api/adapter'
import type { BomPage, BomQuery, CatalogItem, CatalogPage, CatalogPayload, CatalogQuery, ProductBom, ProductBomPayload, ItemType } from '@/types/catalog'
import { allowsState, stateMatrix, type StateMatrixModule, workflowAction } from '@/utils/stateMatrix'
import { createSeedData, dashboardData } from './seed'

let database = createSeedData()

export const resetMockData = () => {
  database = createSeedData()
}

const clone = <T>(value: T): T => structuredClone(value)
const wait = <T>(value: T) => new Promise<T>((resolve) => setTimeout(() => resolve(clone(value)), 120))
const dashboardRanges: readonly DashboardRange[] = ['6m', '9m', '12m']
type SalesReportMockQuery = Partial<SalesReportQuery> & { salesperson?: string }
const dashboardMonths = (range: DashboardRange) => {
  if (!dashboardRanges.includes(range)) throw new Error('range 只允许 6m、9m 或 12m')
  return Number.parseInt(range, 10)
}
const getRows = (module: string) => {
  const rows = database[module]
  if (!rows) throw new Error(`未知业务模块：${module}`)
  return rows
}

const includesKeyword = (option: OptionItem, keyword: string) =>
  !keyword || [option.label, option.code].some((value) => String(value ?? '').toLowerCase().includes(keyword))

const sortOptions = (options: OptionItem[], keyword?: string) => {
  const term = keyword?.trim().toLowerCase() ?? ''
  return options
    .filter((option) => includesKeyword(option, term))
    .sort((left, right) => {
      const leftExact = term && [left.label, left.code].some((value) => String(value ?? '').toLowerCase() === term) ? 0 : 1
      const rightExact = term && [right.label, right.code].some((value) => String(value ?? '').toLowerCase() === term) ? 0 : 1
      return leftExact - rightExact || left.label.localeCompare(right.label, 'zh-CN')
    })
    .slice(0, 100)
}

const uniqueOptions = (options: OptionItem[]) => [...new Map(options.map((option) => [String(option.value), option])).values()]

const lookupOptions = (key: LookupKey, keyword?: string): OptionItem[] => {
  if (key === 'customers') return sortOptions(getRows('customers')
    .filter((row) => row.status === 'ACTIVE')
    .map((row) => ({ value: row.id, label: String(row.customerName), code: String(row.customerCode), disabled: false })), keyword)
  if (key === 'suppliers') return sortOptions(getRows('suppliers')
    .filter((row) => row.status === 'ACTIVE')
    .map((row) => ({ value: row.id, label: String(row.supplierName), code: String(row.supplierCode), disabled: false })), keyword)
  if (key === 'products' || key === 'finished-products' || key === 'production-materials') return sortOptions(getRows('inventory')
    .filter((row) => key === 'products' || (row.status !== 'DISABLED'
      && (key === 'finished-products' ? row.itemType === 'FINISHED_GOOD' : row.itemType !== 'FINISHED_GOOD')))
    .map((row) => ({
    value: row.id,
    label: String(row.productName),
    code: String(row.sku),
    unitCost: Number(row.unitCost ?? 0),
    availableQuantity: Number(row.availableQuantity ?? 0),
    category: String(row.category ?? ''),
    itemType: String(row.itemType ?? ''),
    modelCode: String(row.modelCode ?? ''),
    seriesName: String(row.seriesName ?? ''),
    material: String(row.material ?? ''),
    color: String(row.color ?? ''),
    specification: String(row.specification ?? ''),
    imageUrl: String(row.imageUrl ?? ''),
    unit: String(row.unit ?? ''),
    disabled: Number(row.availableQuantity ?? 0) <= 0,
  })), keyword)
  if (key === 'roles') return sortOptions(uniqueOptions(getRows('users').map((row) => ({
    value: Number(row.roleId), label: String(row.roleName), code: String(row.roleCode), disabled: false,
  }))), keyword)
  if (key === 'departments') return sortOptions(uniqueOptions(getRows('users').map((row) => ({
    value: Number(row.departmentId), label: String(row.departmentName), disabled: false,
  }))), keyword)
  if (key === 'categories') return sortOptions(uniqueOptions(getRows('inventory')
    .map((row) => String(row.category ?? '').trim())
    .filter(Boolean)
    .map((category) => ({ value: category, label: category }))), keyword)
  return sortOptions(getRows('users')
    .filter((row) => row.status === 'ACTIVE')
    .map((row) => ({ value: row.id, label: String(row.realName), code: String(row.username), disabled: false })), keyword)
}

const lookupLabel = (key: LookupKey, value: unknown) =>
  lookupOptions(key).find((option) => option.value === value)?.label

const syncReferenceLabels = (module: string, row: BusinessRecord) => {
  if (module === 'sales') row.customerName = lookupLabel('customers', row.customerId) ?? String(row.customerName ?? '未知客户')
  if (module === 'purchase') row.supplierName = lookupLabel('suppliers', row.supplierId) ?? String(row.supplierName ?? '未知供应商')
  if (module === 'users') {
    row.departmentName = lookupLabel('departments', row.departmentId) ?? String(row.departmentName ?? '')
    row.roleName = lookupLabel('roles', row.roleId) ?? String(row.roleName ?? '')
    row.roleCode = lookupOptions('roles').find((option) => option.value === row.roleId)?.code ?? row.roleCode
  }
}

const containsKeyword = (row: BusinessRecord, keyword: string) =>
  Object.values(row).some((value) => String(value ?? '').toLowerCase().includes(keyword.toLowerCase()))

const rowDate = (row: BusinessRecord) =>
  String(row.orderDate ?? row.plannedStartDate ?? row.dueDate ?? row.createdAt ?? '')

const recalculateStockStatus = (row: BusinessRecord) => {
  const available = Number(row.availableQuantity)
  const threshold = Number(row.warningThreshold)
  row.status = available <= 0 ? 'OUT_OF_STOCK' : available <= threshold ? 'WARNING' : 'NORMAL'
}

const sequence = (module: string) => String(getRows(module).length + 1).padStart(4, '0')

const stateModule = (module: string): module is StateMatrixModule => module in stateMatrix
const isActiveStatus = (value: unknown) => value === 'ACTIVE' || value === 'DISABLED'
const phonePattern = /^(?:1[3-9]\d{9}|0\d{2,3}-?\d{7,8})$/
const hasPrecision = (value: unknown, precision: number) => {
  const number = Number(value)
  return Number.isFinite(number) && Math.abs(number * 10 ** precision - Math.round(number * 10 ** precision)) < 1e-8
}
const toCents = (value: unknown) => Math.round(Number(value) * 100)
const fromCents = (value: number) => value / 100
const referenceCount = (module: string, id: number) => {
  if (module === 'customers') return getRows('sales').filter((row) => Number(row.customerId) === id).length + getRows('receivables').filter((row) => Number(row.customerId) === id).length
  if (module === 'suppliers') return getRows('purchase').filter((row) => Number(row.supplierId) === id).length
  return 0
}
const exposedRecord = (module: string, row: BusinessRecord): BusinessRecord => ['customers', 'suppliers'].includes(module)
  ? { ...row, businessReferenceCount: referenceCount(module, row.id) }
  : row

const filterBusinessRows = (module: string, query: Partial<PageQuery>) => {
  let rows = [...getRows(module)]
  const excluded = new Set(['page', 'pageSize', 'keyword', 'status', 'startDate', 'endDate'])
  if (query.keyword) rows = rows.filter((row) => containsKeyword(row, String(query.keyword)))
  if (query.status) rows = rows.filter((row) => row.status === query.status)
  if (query.startDate) rows = rows.filter((row) => rowDate(row) >= String(query.startDate))
  if (query.endDate) rows = rows.filter((row) => rowDate(row) <= String(query.endDate))
  Object.entries(query).forEach(([key, value]) => {
    if (excluded.has(key) || value === '' || value == null) return
    rows = rows.filter((row) => String(row[key] ?? '').toLowerCase().includes(String(value).toLowerCase()))
  })
  return rows
}

const filterSalesReportRows = (query: SalesReportMockQuery) => getRows('sales').filter((row) => {
  if (query.startDate && String(row.orderDate) < query.startDate) return false
  if (query.endDate && String(row.orderDate) > query.endDate) return false
  if (query.customerId != null && Number(row.customerId) !== Number(query.customerId)) return false
  if (query.customer && !String(row.customerName).includes(String(query.customer))) return false
  if (query.category && row.category !== query.category) return false
  if (query.salespersonId != null && Number(row.salespersonId) !== Number(query.salespersonId)) return false
  if (query.salesperson && row.salesperson !== query.salesperson) return false
  return true
})

const salesReportDetails = (rows: BusinessRecord[]) => {
  const grouped = new Map<string, BusinessRecord[]>()
  rows.forEach((row) => {
    const month = String(row.orderDate).slice(0, 7)
    grouped.set(month, [...(grouped.get(month) ?? []), row])
  })
  return [...grouped.entries()].sort(([left], [right]) => right.localeCompare(left)).map(([month, records]) => {
    const salesAmount = records.reduce((sum, row) => sum + Number(row.totalAmount), 0)
    const costAmount = Math.round(salesAmount * 0.64 * 100) / 100
    const grossProfit = salesAmount - costAmount
    return { month, orderCount: records.length, salesAmount, costAmount, grossProfit, grossMargin: salesAmount ? Number((grossProfit * 100 / salesAmount).toFixed(2)) : 0 }
  })
}

const validateRecord = (module: string, row: BusinessRecord) => {
  if (['customers', 'suppliers', 'users'].includes(module)) {
    if (!isActiveStatus(row.status)) throw new Error('状态只允许 ACTIVE 或 DISABLED')
    if (row.phone !== undefined && !phonePattern.test(String(row.phone))) throw new Error('联系电话格式不正确')
  }
  if (module === 'sales') {
    if (row.orderDate && row.deliveryDate && String(row.deliveryDate) < String(row.orderDate)) throw new Error('交付日期不能早于订单日期')
    if (!Array.isArray(row.items) || row.items.length === 0) throw new Error('产品明细不能为空')
    if (row.items.some((item) => {
      const value = item as Record<string, unknown>
      return !Number.isInteger(Number(value.quantity)) || Number(value.quantity) < 1 || !hasPrecision(value.unitPrice, 2) || Number(value.unitPrice) < 0.01 || !hasPrecision(value.discount, 2) || Number(value.discount) < 0.01 || Number(value.discount) > 100
    })) throw new Error('产品明细格式不正确')
  }
  if (module === 'purchase') {
    if (!hasPrecision(row.totalAmount, 2) || Number(row.totalAmount) < 0.01) throw new Error('采购金额必须大于等于 0.01')
    if (row.orderDate && row.expectedArrivalDate && String(row.expectedArrivalDate) < String(row.orderDate)) throw new Error('预计到货日不能早于采购日期')
  }
  if (module === 'production') {
    if (!Number.isInteger(Number(row.plannedQuantity)) || Number(row.plannedQuantity) < 1) throw new Error('计划数量必须为正整数')
    if (row.plannedStartDate && row.plannedEndDate && String(row.plannedEndDate) < String(row.plannedStartDate)) throw new Error('计划结束日期不能早于开始日期')
  }
}

const assertEditable = (module: string, row: BusinessRecord) => {
  if (module === 'sales' || module === 'purchase') {
    if (!allowsState(module, 'editable', row.status)) throw new Error('仅待审核订单可编辑')
    return
  }
  if (module === 'production') {
    if (!allowsState(module, 'editable', row.status)) throw new Error('当前状态不能编辑')
    return
  }
  if (module === 'inventory' || module === 'receivables') throw new Error('当前模块不支持编辑')
}

const assertDeletable = (module: string, row: BusinessRecord) => {
  if (module === 'sales' || module === 'purchase') {
    if (!allowsState(module, 'deletable', row.status)) throw new Error('仅待审核或已取消订单可删除')
    return
  }
  if (module === 'production') {
    if (!allowsState(module, 'deletable', row.status)) throw new Error('仅待下达或已取消订单可删除')
    return
  }
  if (module === 'customers' && referenceCount(module, row.id) > 0) throw new Error('客户已被业务单据引用，不能删除')
  if (module === 'suppliers' && referenceCount(module, row.id) > 0) throw new Error('供应商已被业务单据引用，不能删除')
  if (module === 'users' && row.username === 'admin') throw new Error('不能删除默认管理员')
  if (module === 'inventory' || module === 'receivables') throw new Error('当前模块不支持删除')
}

const commitRow = (module: string, id: number, value: BusinessRecord) => {
  const rows = getRows(module)
  const index = rows.findIndex((row) => row.id === id)
  if (index < 0) throw new Error('记录不存在或已被删除')
  const { businessReferenceCount: _businessReferenceCount, ...row } = value
  const next = { ...row, id } as BusinessRecord
  syncReferenceLabels(module, next)
  if (module === 'sales' && Array.isArray(next.items)) next.totalAmount = (next.items as Record<string, number>[]).reduce((sum, item) => sum + item.quantity * item.unitPrice * item.discount / 100, 0)
  if (module === 'inventory') recalculateStockStatus(next)
  rows[index] = next
  return next
}

const createDefaults: Record<string, () => Record<string, unknown>> = {
  sales: () => ({ orderNo: `SO202406${sequence('sales')}`, status: 'PENDING_REVIEW' }),
  purchase: () => ({ orderNo: `PO202406${sequence('purchase')}`, status: 'PENDING_REVIEW' }),
  production: () => ({ orderNo: `MO202406${sequence('production')}`, status: 'PENDING' }),
  customers: () => ({ customerCode: `C${sequence('customers')}`, status: 'ACTIVE' }),
  suppliers: () => ({ supplierCode: `S${sequence('suppliers')}`, status: 'ACTIVE' }),
  users: () => ({ status: 'ACTIVE' }),
}

const itemTypes = new Set<ItemType>(['FINISHED_GOOD', 'RAW_MATERIAL', 'COMPONENT', 'CONSUMABLE', 'PACKAGING', 'OTHER_MATERIAL'])
const safeImageUrl = (value: unknown) => {
  const image = String(value ?? '').trim()
  if (!image || /^\/(?!\/)/.test(image)) return true
  try {
    const url = new URL(image)
    return url.protocol === 'https:' && Boolean(url.hostname) && !url.username && !url.password
  } catch {
    return false
  }
}
const catalogRow = (id: number) => getRows('inventory').find((row) => row.id === id)
const validateCatalogPayload = (payload: CatalogPayload, id?: number) => {
  if (!payload.sku?.trim() || !payload.productName?.trim() || !payload.unit?.trim()) throw new Error('SKU、名称和单位不能为空')
  if (!itemTypes.has(payload.itemType)) throw new Error('物品类型无效')
  if (Number(payload.unitCost ?? 0) < 0 || Number(payload.warningThreshold ?? 0) < 0) throw new Error('成本和预警值不能为负数')
  if (!safeImageUrl(payload.imageUrl)) throw new Error('图片地址只允许项目内相对路径或 HTTPS')
  if (payload.itemType === 'FINISHED_GOOD' && (!payload.modelCode?.trim() || !payload.seriesName?.trim() || !payload.specification?.trim())) throw new Error('成品必须填写型号、系列和规格')
  if (payload.itemType !== 'FINISHED_GOOD' && !payload.category?.trim()) throw new Error('生产物料必须填写类别')
  if (getRows('inventory').some((row) => row.id !== id && String(row.sku).toLowerCase() === payload.sku.trim().toLowerCase())) throw new Error('SKU 已存在')
}

const exposeBom = (row: BusinessRecord): ProductBom => {
  const finished = catalogRow(Number(row.finishedItemId))
  const items = (row.items as Record<string, unknown>[] ?? []).map((item) => {
    const material = catalogRow(Number(item.materialItemId))
    return { ...item, materialName: material?.productName, materialSku: material?.sku }
  })
  return clone({ ...row, finishedItemName: finished?.productName, finishedItemSku: finished?.sku, itemCount: items.length, items } as unknown as ProductBom)
}

const BOM_ERRORS = {
  finished: 'BOM 成品必须是启用的成品',
  materialMissing: 'BOM 物料不存在',
  materialInvalid: 'BOM 明细只能选择启用的生产物料',
  draftOnly: '仅草稿 BOM 可编辑',
  stale: 'BOM 已被其他用户修改，请刷新后重试',
} as const
const isFiniteNumber = (value: unknown): value is number => typeof value === 'number' && Number.isFinite(value)
const hasAtMostScale = (value: number, scale: number) =>
  Math.abs(value * 10 ** scale - Math.round(value * 10 ** scale)) < 1e-8
const validateBomPayload = (payload: ProductBomPayload, id?: number) => {
  const finished = catalogRow(payload.finishedItemId)
  if (!finished || finished.itemType !== 'FINISHED_GOOD' || finished.status === 'DISABLED') throw new Error(BOM_ERRORS.finished)
  if (!payload.versionNo?.trim()) throw new Error('版本号不能为空')
  if (!Array.isArray(payload.items) || payload.items.length === 0) throw new Error('BOM 至少需要一条物料明细')
  if (getRows('boms').some((row) => row.id !== id && row.finishedItemId === payload.finishedItemId && row.versionNo === payload.versionNo.trim())) throw new Error('该成品的 BOM 版本号已存在')
  const ids = new Set<number>()
  payload.items.forEach((item) => {
    if (ids.has(item.materialItemId)) throw new Error('BOM 物料不能重复')
    ids.add(item.materialItemId)
    if (item.materialItemId === payload.finishedItemId) throw new Error('BOM 不能引用成品自身')
    if (!isFiniteNumber(item.quantity) || item.quantity <= 0) throw new Error('BOM 用量必须大于 0')
    if (!hasAtMostScale(item.quantity, 4)) throw new Error('BOM 用量最多保留 4 位小数')
    if (!isFiniteNumber(item.lossRate) || item.lossRate < 0 || item.lossRate > 100) throw new Error('损耗率必须在 0 到 100 之间')
    if (!hasAtMostScale(item.lossRate, 4)) throw new Error('损耗率最多保留 4 位小数')
    if (!item.unit?.trim()) throw new Error('BOM 明细单位不能为空')
    if (!isFiniteNumber(item.sequenceNo) || !Number.isInteger(item.sequenceNo) || item.sequenceNo < 0) {
      throw new Error('BOM 明细排序号必须为非负整数')
    }
  })
  const materials = payload.items.map((item) => catalogRow(item.materialItemId))
  if (materials.some((material) => !material)) throw new Error(BOM_ERRORS.materialMissing)
  if (materials.some((material) => material!.itemType === 'FINISHED_GOOD' || material!.status === 'DISABLED')) {
    throw new Error(BOM_ERRORS.materialInvalid)
  }
}

export const mockService = {
  async lookup(key: LookupKey, keyword?: string): Promise<OptionItem[]> {
    return wait(lookupOptions(key, keyword))
  },

  async catalogList(query: CatalogQuery): Promise<CatalogPage> {
    const rows = filterBusinessRows('inventory', query as unknown as PageQuery)
    const page = Math.max(1, Number(query.page) || 1)
    const pageSize = Math.max(1, Number(query.pageSize) || 10)
    const start = (page - 1) * pageSize
    return wait({ total: rows.length, page, pageSize, records: rows.slice(start, start + pageSize) as unknown as CatalogItem[] })
  },

  async catalogCreate(payload: CatalogPayload): Promise<CatalogItem> {
    validateCatalogPayload(payload)
    const rows = getRows('inventory')
    const id = Math.max(0, ...rows.map((row) => row.id)) + 1
    const row = {
      ...clone(payload), id, sku: payload.sku.trim(), productName: payload.productName.trim(), unit: payload.unit.trim(),
      unitCost: Number(payload.unitCost ?? 0), warningThreshold: Number(payload.warningThreshold ?? 0),
      quantity: 0, availableQuantity: 0, status: 'OUT_OF_STOCK', rowVersion: 0,
      createdAt: new Date().toISOString(), updatedAt: new Date().toISOString(),
    } as unknown as BusinessRecord
    rows.unshift(row)
    return wait(row as unknown as CatalogItem)
  },

  async catalogUpdate(id: number, payload: CatalogPayload): Promise<CatalogItem> {
    const rows = getRows('inventory')
    const index = rows.findIndex((row) => row.id === id)
    if (index < 0) throw new Error('产品资料不存在')
    validateCatalogPayload(payload, id)
    if (Number(payload.rowVersion) !== Number(rows[index].rowVersion)) throw new Error('产品资料已被其他用户修改，请刷新后重试')
    const preserved = rows[index]
    rows[index] = {
      ...preserved, ...clone(payload), id,
      quantity: preserved.quantity, availableQuantity: preserved.availableQuantity, status: preserved.status,
      rowVersion: Number(preserved.rowVersion) + 1, updatedAt: new Date().toISOString(),
    } as BusinessRecord
    return wait(rows[index] as unknown as CatalogItem)
  },

  async bomList(query: BomQuery): Promise<BomPage> {
    let rows = [...getRows('boms')]
    if (query.finishedItemId != null) rows = rows.filter((row) => Number(row.finishedItemId) === Number(query.finishedItemId))
    if (query.status) rows = rows.filter((row) => row.status === query.status)
    if (query.startDate) rows = rows.filter((row) => String(row.effectiveDate ?? '') >= query.startDate!)
    if (query.endDate) rows = rows.filter((row) => String(row.effectiveDate ?? '') <= query.endDate!)
    rows.sort((left, right) => Number(right.finishedItemId) - Number(left.finishedItemId) || String(right.versionNo).localeCompare(String(left.versionNo)))
    const page = Math.max(1, Number(query.page) || 1)
    const pageSize = Math.max(1, Number(query.pageSize) || 10)
    const start = (page - 1) * pageSize
    return wait({ total: rows.length, page, pageSize, records: rows.slice(start, start + pageSize).map(exposeBom) })
  },

  async bomGet(id: number): Promise<ProductBom> {
    const row = getRows('boms').find((item) => item.id === id)
    if (!row) throw new Error('BOM 不存在')
    return wait(exposeBom(row))
  },

  async bomCreate(payload: ProductBomPayload): Promise<ProductBom> {
    validateBomPayload(payload)
    const rows = getRows('boms')
    const id = Math.max(0, ...rows.map((row) => row.id)) + 1
    const now = new Date().toISOString()
    const row = { ...clone(payload), id, versionNo: payload.versionNo.trim(), status: 'DRAFT', rowVersion: 0, createdAt: now, updatedAt: now } as unknown as BusinessRecord
    rows.unshift(row)
    return wait(exposeBom(row))
  },

  async bomUpdate(id: number, payload: ProductBomPayload): Promise<ProductBom> {
    const rows = getRows('boms')
    const index = rows.findIndex((row) => row.id === id)
    if (index < 0) throw new Error('BOM 不存在')
    if (rows[index].status !== 'DRAFT') throw new Error(BOM_ERRORS.draftOnly)
    validateBomPayload(payload, id)
    if (Number(payload.rowVersion) !== Number(rows[index].rowVersion)) throw new Error(BOM_ERRORS.stale)
    rows[index] = { ...rows[index], ...clone(payload), id, status: 'DRAFT', rowVersion: Number(rows[index].rowVersion) + 1, updatedAt: new Date().toISOString() } as BusinessRecord
    return wait(exposeBom(rows[index]))
  },

  async bomActivate(id: number): Promise<ProductBom> {
    const rows = getRows('boms')
    const target = rows.find((row) => row.id === id)
    if (!target) throw new Error('BOM 不存在')
    if (target.status !== 'DRAFT') throw new Error('仅草稿 BOM 可启用')
    rows.forEach((row) => {
      if (row.finishedItemId === target.finishedItemId && row.status === 'ACTIVE') {
        row.status = 'ARCHIVED'; row.rowVersion = Number(row.rowVersion) + 1
      }
    })
    target.status = 'ACTIVE'; target.rowVersion = Number(target.rowVersion) + 1; target.updatedAt = new Date().toISOString()
    return wait(exposeBom(target))
  },

  async bomArchive(id: number): Promise<ProductBom> {
    const target = getRows('boms').find((row) => row.id === id)
    if (!target) throw new Error('BOM 不存在')
    if (target.status !== 'ACTIVE') throw new Error('仅启用中的 BOM 可归档')
    target.status = 'ARCHIVED'; target.rowVersion = Number(target.rowVersion) + 1; target.updatedAt = new Date().toISOString()
    return wait(exposeBom(target))
  },

  async list(module: string, query: PageQuery): Promise<PageResult<BusinessRecord>> {
    const rows = filterBusinessRows(module, query)
    const page = Math.max(1, Number(query.page) || 1)
    const pageSize = Math.max(1, Number(query.pageSize) || 10)
    const start = (page - 1) * pageSize
    return wait({ total: rows.length, page, pageSize, records: rows.slice(start, start + pageSize).map((row) => exposedRecord(module, row)) })
  },

  async export(module: string, query: Partial<PageQuery> | SalesReportMockQuery = {}) {
    if (module === 'reports') return wait(salesReportDetails(filterSalesReportRows(query as SalesReportMockQuery)))
    return wait(filterBusinessRows(module, query as Partial<PageQuery>).map((row) => exposedRecord(module, row)))
  },

  async get(module: string, id: number) {
    const row = getRows(module).find((item) => item.id === id)
    if (!row) throw new Error('记录不存在或已被删除')
    return wait(exposedRecord(module, row))
  },

  async create(module: string, payload: Record<string, unknown>) {
    const rows = getRows(module)
    const id = Math.max(0, ...rows.map((row) => row.id)) + 1
    const row = { id, ...(createDefaults[module]?.() ?? {}), ...clone(payload) } as BusinessRecord
    validateRecord(module, row)
    syncReferenceLabels(module, row)
    if (module === 'sales' && Array.isArray(row.items)) row.totalAmount = (row.items as Record<string, number>[]).reduce((sum, item) => sum + item.quantity * item.unitPrice * item.discount / 100, 0)
    if (module === 'inventory') recalculateStockStatus(row)
    rows.unshift(row)
    return wait(row)
  },

  async update(module: string, id: number, payload: Record<string, unknown>) {
    const rows = getRows(module)
    const index = rows.findIndex((row) => row.id === id)
    if (index < 0) throw new Error('记录不存在或已被删除')
    assertEditable(module, rows[index])
    if (stateModule(module) && Object.prototype.hasOwnProperty.call(payload, 'status') && payload.status !== rows[index].status) throw new Error('状态只能通过业务操作修改')
    const next = { ...rows[index], ...clone(payload), id } as BusinessRecord
    if (stateModule(module)) next.status = rows[index].status
    validateRecord(module, next)
    return wait(commitRow(module, id, next))
  },

  async remove(module: string, id: number) {
    const rows = getRows(module)
    const index = rows.findIndex((row) => row.id === id)
    if (index < 0) throw new Error('记录不存在或已被删除')
    assertDeletable(module, rows[index])
    rows.splice(index, 1)
    await wait(null)
  },

  async action(module: string, id: number, action: string, payload: Record<string, unknown> = {}) {
    const row = await this.get(module, id)
    if (stateModule(module)) {
      const transition = workflowAction(module, action, row.status)
      if (!transition) {
        const expected = stateMatrix[module].actions.find((candidate) => candidate.key === action)
        throw new Error(expected?.error ?? '未知业务操作')
      }
      row.status = transition.to
    } else if (module === 'inventory') {
      const quantity = Number(payload.quantity)
      if (!Number.isInteger(quantity) || quantity <= 0) throw new Error('数量必须为正整数')
      if (action === 'stock-in') {
        row.quantity = Number(row.quantity) + quantity
        row.availableQuantity = Number(row.availableQuantity) + quantity
      } else if (action === 'stock-out') {
        if (quantity > Number(row.availableQuantity)) throw new Error('出库数量不能超过可用库存')
        row.quantity = Number(row.quantity) - quantity
        row.availableQuantity = Number(row.availableQuantity) - quantity
      } else throw new Error('未知库存操作')
      recalculateStockStatus(row)
    } else if (module === 'receivables' && action === 'receive') {
      const amount = Number(payload.amount)
      if (!hasPrecision(amount, 2) || amount < 0.01) throw new Error('收款金额必须大于等于 0.01')
      const amountCents = toCents(amount)
      const outstandingCents = toCents(row.outstandingAmount)
      if (amountCents > outstandingCents) throw new Error('收款金额不能超过未收金额')
      const receivedCents = toCents(row.receivedAmount) + amountCents
      const nextOutstandingCents = toCents(row.receivableAmount) - receivedCents
      row.receivedAmount = fromCents(receivedCents)
      row.outstandingAmount = fromCents(nextOutstandingCents)
      row.status = nextOutstandingCents === 0 ? 'PAID' : 'PARTIAL'
    } else if (['customers', 'suppliers', 'users'].includes(module)) {
      if (action === 'enable') row.status = 'ACTIVE'
      else if (action === 'disable' && module === 'users' && row.username === 'admin') throw new Error('不能停用默认管理员')
      else if (action === 'disable') row.status = 'DISABLED'
      else if (action === 'reset-password' && module === 'users') row.passwordResetAt = new Date().toISOString()
      else throw new Error('未知状态操作')
    } else throw new Error('未知业务操作')
    return wait(commitRow(module, id, row))
  },

  async dashboard(range: DashboardRange) {
    const [sales, alerts] = await Promise.all([
      this.list('sales', { page: 1, pageSize: 5 }),
      this.list('inventory', { page: 1, pageSize: 5, status: 'WARNING' }),
    ])
    const months = dashboardMonths(range)
    return wait({
      ...dashboardData,
      months: dashboardData.months.slice(-months),
      salesTrend: dashboardData.salesTrend.slice(-months),
      recentDocuments: sales.records.map((record) => ({
        id: Number(record.id),
        orderNo: String(record.orderNo),
        customerName: String(record.customerName),
        totalAmount: Number(record.totalAmount),
        orderDate: String(record.orderDate),
        deliveryDate: String(record.deliveryDate),
        status: String(record.status),
      })),
      inventoryAlerts: alerts.records.map((record) => ({
        id: Number(record.id),
        sku: String(record.sku),
        productName: String(record.productName),
        availableQuantity: Number(record.availableQuantity),
        status: String(record.status),
      })),
    })
  },

  async dashboardTrend(range: DashboardRange) {
    const dashboard = await this.dashboard(range)
    return dashboard.months.map((month, index) => ({ month, value: dashboard.salesTrend[index] }))
  },

  async report(query: SalesReportMockQuery = {}): Promise<SalesReportData> {
    const page = Number(query.page ?? 1)
    const pageSize = Number(query.pageSize ?? 10)
    const rows = filterSalesReportRows(query)
    const details = salesReportDetails(rows)
    const chronological = [...details].reverse()
    const aggregate = (key: 'category' | 'customerName') => [...rows.reduce((result, row) => {
      const name = String(row[key])
      result.set(name, (result.get(name) ?? 0) + Number(row.totalAmount))
      return result
    }, new Map<string, number>()).entries()].map(([name, value]) => ({ name, value })).sort((left, right) => right.value - left.value)
    const salesAmount = details.reduce((sum, row) => sum + row.salesAmount, 0)
    const costAmount = details.reduce((sum, row) => sum + row.costAmount, 0)
    const grossProfit = salesAmount - costAmount
    return wait({
      summary: {
        salesAmount,
        costAmount,
        grossProfit,
        grossMargin: salesAmount ? Number((grossProfit * 100 / salesAmount).toFixed(2)) : 0,
        orderCount: rows.length,
        averageOrderValue: rows.length ? Number((salesAmount / rows.length).toFixed(2)) : 0,
      },
      trend: chronological.map((row) => ({ month: row.month, orderCount: row.orderCount, salesAmount: row.salesAmount, costAmount: row.costAmount })),
      category: aggregate('category'),
      customerTop: aggregate('customerName').slice(0, 10),
      details: { total: details.length, records: details.slice((page - 1) * pageSize, page * pageSize), page, pageSize },
    })
  },

  async receivableStatistics() {
    const rows = getRows('receivables')
    return wait({
      total: rows.reduce((sum, row) => sum + Number(row.receivableAmount), 0),
      monthAdded: rows.slice(0, 8).reduce((sum, row) => sum + Number(row.receivableAmount), 0),
      received: rows.reduce((sum, row) => sum + Number(row.receivedAmount), 0),
      overdue: rows.filter((row) => row.status === 'OVERDUE').reduce((sum, row) => sum + Number(row.outstandingAmount), 0),
    })
  },
}
