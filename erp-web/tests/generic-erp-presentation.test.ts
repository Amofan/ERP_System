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

describe('generic ERP presentation', () => {
  it('uses generic module names without changing routes', () => {
    expect(navigationPages.map(({ path, title }) => [path, title])).toEqual([
      ['/dashboard', '经营看板'],
      ['/sales/orders', '销售订单'],
      ['/purchase/orders', '采购订单'],
      ['/inventory/list', '库存管理'],
      ['/catalog/items', '产品与物料'],
      ['/production/orders', '生产任务'],
      ['/production/boms', 'BOM管理'],
      ['/finance/receivables', '应收管理'],
      ['/reports/sales', '销售分析'],
      ['/customers', '客户管理'],
      ['/suppliers', '供应商管理'],
      ['/system/users', '用户与权限'],
    ])
  })

  it('uses generic list, filter, and form vocabulary', () => {
    expect(salesConfig.title).toBe('销售订单')
    expect(salesConfig.columns.map((column) => column.label)).toContain('交付日期')
    expect(purchaseConfig.title).toBe('采购订单')
    expect(inventoryConfig.title).toBe('库存管理')
    expect(inventoryConfig.columns.map((column) => column.label)).toContain('产品/物料名称')
    expect(productionConfig.title).toBe('生产任务')
    expect(receivableConfig.title).toBe('应收管理')
    expect(customerConfig.title).toBe('客户管理')
    expect(supplierConfig.title).toBe('供应商管理')
  })

  it('keeps business-specific status labels', () => {
    expect(getStatusMeta('APPROVED', 'sales').label).toBe('待备料')
    expect(getStatusMeta('APPROVED', 'purchase').label).toBe('待到货')
    expect(getStatusMeta('RELEASED', 'production').label).toBe('待生产')
    expect(getStatusMeta('PARTIAL', 'receivables').label).toBe('部分回款')
  })
})
