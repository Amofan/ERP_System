import { describe, expect, it } from 'vitest'
import { navigationPages } from '@/router'
import {
  customerConfig,
  inventoryConfig,
  productionConfig,
  purchaseConfig,
  receivableConfig,
  salesConfig,
  supplierConfig,
} from '@/views/pageConfigs'
import { getStatusMeta } from '@/utils/status'

describe('Dongxing furniture industry presentation', () => {
  it('uses the approved brand and furniture module names without changing routes', () => {
    expect(navigationPages.map(({ path, title }) => [path, title])).toEqual([
      ['/dashboard', '经营看板'],
      ['/sales/orders', '家具销售订单'],
      ['/purchase/orders', '原材料采购单'],
      ['/inventory/list', '成品与物料库存'],
      ['/catalog/items', '家具产品与物料'],
      ['/production/orders', '家具生产任务'],
      ['/production/boms', '家具 BOM 管理'],
      ['/finance/receivables', '客户回款管理'],
      ['/reports/sales', '家具销售分析'],
      ['/customers', '经销商与定制客户'],
      ['/suppliers', '原料与配件供应商'],
      ['/system/users', '企业组织与权限'],
    ])
  })

  it('uses furniture-specific list, filter, and form vocabulary', () => {
    expect(salesConfig.title).toBe('家具销售订单')
    expect(salesConfig.columns.map((column) => column.label)).toContain('交付日期')
    expect(purchaseConfig.title).toBe('原材料采购单')
    expect(purchaseConfig.searchFields.some((field) => field.label.includes('供应品类'))).toBe(true)
    expect(inventoryConfig.title).toBe('成品与物料库存')
    expect(inventoryConfig.columns.map((column) => column.label)).toContain('物料/成品名称')
    expect(productionConfig.title).toBe('家具生产任务')
    expect(receivableConfig.title).toBe('客户回款管理')
    expect(customerConfig.title).toBe('经销商与定制客户')
    expect(supplierConfig.title).toBe('原料与配件供应商')
  })

  it('maps shared backend statuses to module-specific furniture language', () => {
    expect(getStatusMeta('APPROVED', 'sales').label).toBe('待备料')
    expect(getStatusMeta('APPROVED', 'purchase').label).toBe('待到货')
    expect(getStatusMeta('RELEASED', 'production').label).toBe('待生产')
    expect(getStatusMeta('PARTIAL', 'receivables').label).toBe('部分回款')
  })
})
