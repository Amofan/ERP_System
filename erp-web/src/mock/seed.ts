import type { BusinessRecord } from '@/types/common'

const customers = [
  '北京中科自动化有限公司',
  '上海浦江机电有限公司',
  '广州华南装备有限公司',
  '深圳协同制造有限公司',
  '杭州智控系统有限公司',
  '南京工程技术有限公司',
  '华东智能制造有限公司',
]

const suppliers = [
  '广州恒源金属有限公司',
  '深圳协创机电有限公司',
  '上海华信线缆有限公司',
  '北京金象防护材料有限公司',
  '杭州新材料有限公司',
  '苏州精工零部件有限公司',
  '青岛海联包装有限公司',
]

const products: [string, string, string, string, string][] = [
  ['标准控制柜', '工业控制设备', '800x600x1800mm', '台', 'FINISHED_GOOD'],
  ['循环泵组', '流体输送设备', 'Q=20m3/h', '套', 'FINISHED_GOOD'],
  ['输送模块', '自动化输送设备', '2000x600mm', '套', 'FINISHED_GOOD'],
  ['冷轧钢板', '金属原材料', '2.0mm', '张', 'RAW_MATERIAL'],
  ['装配工作站', '工业工作站', '标准型', '台', 'FINISHED_GOOD'],
  ['阻燃控制线', '电气辅料', '2.5mm2', '米', 'CONSUMABLE'],
  ['三相电机', '传动零部件', '4kW', '台', 'COMPONENT'],
  ['防护涂层', '表面处理耗材', '20kg', '桶', 'CONSUMABLE'],
  ['五层瓦楞纸箱', '包装辅料', '2200x1000x900mm', '个', 'PACKAGING'],
  ['高密度海绵', '其他生产物料', '密度 35D', '块', 'OTHER_MATERIAL'],
]
const finishedProducts = products.slice(0, 3).concat(products.slice(4, 5))

const contacts = ['张三', '李四', '王五', '赵六', '孙七', '周八', '吴九']
const roles = [
  { code: 'SUPER_ADMIN', label: '系统管理员' },
  { code: 'SALES_MANAGER', label: '销售经理' },
  { code: 'PURCHASE_MANAGER', label: '采购经理' },
  { code: 'WAREHOUSE_MANAGER', label: '仓库主管' },
  { code: 'PRODUCTION_MANAGER', label: '生产主管' },
  { code: 'FINANCE_MANAGER', label: '财务主管' },
  { code: 'REPORT_VIEWER', label: '报表查看员' },
]
const departments = ['销售部', '采购部', '仓储部', '生产部', '财务部', '管理部']
const isoDate = (offset: number) => `2024-${String(6 - Math.floor(offset / 26)).padStart(2, '0')}-${String(1 + (offset % 26)).padStart(2, '0')}`

export const createSeedData = (): Record<string, BusinessRecord[]> => {
  const salesStatuses = ['PENDING_REVIEW', 'APPROVED', 'PENDING_SHIP', 'SHIPPED', 'COMPLETED', 'CANCELLED']
  const purchaseStatuses = ['PENDING_REVIEW', 'APPROVED', 'PENDING_RECEIVE', 'RECEIVED', 'COMPLETED']
  const productionStatuses = ['PENDING', 'RELEASED', 'IN_PROGRESS', 'PAUSED', 'COMPLETED', 'CANCELLED']
  const receivableStatuses = ['UNPAID', 'PARTIAL', 'PAID', 'OVERDUE']
  const displayNameOccurrences = new Map<string, number>()
  const users = Array.from({ length: 36 }, (_, i) => {
    const role = i === 0 ? roles[0] : roles[i % roles.length]
    const departmentId = (i % departments.length) + 1
    const departmentName = departments[i % departments.length]
    const baseName = i === 0 ? '张管理员' : contacts[i % contacts.length]
    const occurrence = (displayNameOccurrences.get(baseName) ?? 0) + 1
    displayNameOccurrences.set(baseName, occurrence)
    return {
      id: i + 1,
      username: i === 0 ? 'admin' : ['zhangsan', 'lisi', 'wangwu', 'zhaoliu', 'sunqi', 'zhouba'][i % 6] + (i > 6 ? i : ''),
      realName: occurrence === 1 ? baseName : `${baseName} ${occurrence}`,
      roleId: roles.findIndex((item) => item.code === role.code) + 1,
      roleCode: role.code,
      roleName: role.label,
      phone: `138${String(30000000 + i * 3571).slice(-8)}`,
      departmentId,
      departmentName,
      status: i % 12 === 11 ? 'DISABLED' : 'ACTIVE',
      lastLoginAt: `2024-06-${String(1 + (i % 26)).padStart(2, '0')} 09:30:00`,
    }
  })
  const salespersons = users.filter((user) => user.status === 'ACTIVE').slice(0, 3)

  return {
    sales: Array.from({ length: 42 }, (_, i) => {
      const salesperson = salespersons[i % salespersons.length]
      return {
        id: i + 1,
        orderNo: `SO202406${String(i + 1).padStart(4, '0')}`,
        customerId: (i % customers.length) + 1,
        customerName: customers[i % customers.length],
        totalAmount: [23456, 45678, 12345, 67890, 34567, 56789, 78901][i % 7] + i * 18,
        orderDate: isoDate(i),
        deliveryDate: isoDate(i + 9),
        status: salesStatuses[i % salesStatuses.length],
        itemId: (i % finishedProducts.length) + 1,
        productName: finishedProducts[i % finishedProducts.length][0],
        category: finishedProducts[i % finishedProducts.length][1],
        salesperson: salesperson.realName,
        salespersonId: salesperson.id,
        quantity: 20 + i,
        unitPrice: 680 + i * 5,
        discount: 100,
        remark: i % 3 === 0 ? '优先安排交付' : '',
      }
    }),
    purchase: Array.from({ length: 37 }, (_, i) => ({
      id: i + 1,
      orderNo: `PO202406${String(i + 1).padStart(4, '0')}`,
      supplierId: (i % suppliers.length) + 1,
      supplierName: suppliers[i % suppliers.length],
      totalAmount: [34567, 56789, 23456, 78901, 12345, 45678, 67890][i % 7] + i * 24,
      orderDate: isoDate(i),
      expectedArrivalDate: isoDate(i + 10),
      status: purchaseStatuses[i % purchaseStatuses.length],
      remark: i % 4 === 0 ? '到货前联系仓库' : '',
    })),
    inventory: Array.from({ length: 50 }, (_, i) => {
      const quantity = [45, 68, 120, 30, 25, 200, 55][i % 7]
      const availableQuantity = [40, 65, 115, 25, 20, 198, 50][i % 7]
      const warningThreshold = i % 5 === 0 ? 45 : i % 5 === 1 ? 70 : 20
      return {
        id: i + 1,
        sku: `P${String(i + 1001)}`,
        productName: products[i % products.length][0],
        itemType: products[i % products.length][4],
        category: products[i % products.length][1],
        modelCode: products[i % products.length][4] === 'FINISHED_GOOD' ? `DX-${String(i + 1).padStart(3, '0')}` : undefined,
        seriesName: products[i % products.length][4] === 'FINISHED_GOOD' ? ['标准设备系列', '泵组系列', '模块化设备系列', '工业工作站系列'][i % 4] : undefined,
        material: ['冷轧钢板', '铸铁', '碳钢', 'SPCC', '钢制框架', '铜芯 PVC', '铸铁', '环氧树脂', '瓦楞纸', '聚氨酯'][i % products.length],
        color: products[i % products.length][4] === 'FINISHED_GOOD' ? ['工业灰', '深灰', '设备蓝', '暖灰'][i % 4] : undefined,
        imageUrl: products[i % products.length][4] === 'FINISHED_GOOD' ? '/assets/products/placeholder.svg' : undefined,
        rowVersion: 0,
        specification: products[i % products.length][2],
        unit: products[i % products.length][3],
        unitCost: [680, 1200, 98, 6800, 806.5, 245, 1350][i % products.length],
        quantity,
        availableQuantity,
        warningThreshold,
        status: availableQuantity <= 0 ? 'OUT_OF_STOCK' : availableQuantity <= warningThreshold ? 'WARNING' : 'NORMAL',
        createdAt: '2026-08-17 10:00:00',
        updatedAt: '2026-08-17 10:00:00',
      }
    }),
    boms: [1, 2, 3, 5].flatMap((finishedItemId, productIndex) => [
      {
        id: productIndex * 2 + 1, finishedItemId, versionNo: 'V1', status: 'ACTIVE', effectiveDate: '2026-08-01',
        remark: '当前生产版本', rowVersion: 1, createdAt: '2026-08-01 09:00:00', updatedAt: '2026-08-10 09:00:00',
        items: [
          { id: productIndex * 10 + 1, materialItemId: 4, quantity: 2.5, lossRate: 3, unit: '张', sequenceNo: 1 },
          { id: productIndex * 10 + 2, materialItemId: 7, quantity: 8, lossRate: 1, unit: '套', sequenceNo: 2 },
        ],
      },
      {
        id: productIndex * 2 + 2, finishedItemId, versionNo: 'V2', status: 'DRAFT', effectiveDate: '2026-09-01',
        remark: '待评审版本', rowVersion: 0, createdAt: '2026-08-15 09:00:00', updatedAt: '2026-08-15 09:00:00',
        items: [{ id: productIndex * 10 + 3, materialItemId: 6, quantity: 4.25, lossRate: 5, unit: '米', sequenceNo: 1 }],
      },
    ]),
    production: Array.from({ length: 28 }, (_, i) => ({
      id: i + 1,
      orderNo: `MO202406${String(i + 1).padStart(4, '0')}`,
      productName: finishedProducts[i % finishedProducts.length][0],
      category: finishedProducts[i % finishedProducts.length][1],
      specification: finishedProducts[i % finishedProducts.length][2],
      plannedQuantity: [1000, 2000, 1000, 800, 1200, 600, 1000][i % 7],
      plannedStartDate: ['2024-06-01', '2024-06-01', '2024-05-31', '2024-05-30', '2024-05-29', '2024-05-28', '2024-05-27'][i % 7],
      plannedEndDate: ['2024-06-10', '2024-06-12', '2024-06-08', '2024-06-06', '2024-06-05', '2024-06-03', '2024-06-02'][i % 7],
      status: productionStatuses[i % productionStatuses.length],
      remark: '',
    })),
    receivables: Array.from({ length: 33 }, (_, i) => {
      const receivableAmount = [23456, 45678, 12345, 67890, 34567, 56789, 78901][i % 7]
      const status = receivableStatuses[i % receivableStatuses.length]
      const receivedAmount = status === 'PAID' ? receivableAmount : status === 'PARTIAL' ? Math.round(receivableAmount * 0.55) : 0
      return {
        id: i + 1,
        billNo: `AR202406${String(i + 1).padStart(4, '0')}`,
        customerId: (i % customers.length) + 1,
        customerName: customers[i % customers.length],
        receivableAmount,
        receivedAmount,
        outstandingAmount: receivableAmount - receivedAmount,
        dueDate: isoDate(i + 8),
        status,
      }
    }),
    customers: Array.from({ length: 42 }, (_, i) => ({
      id: i + 1,
      customerCode: `C${String(i + 1).padStart(4, '0')}`,
      customerName: customers[i % customers.length],
      customerType: ['制造企业', '贸易企业', '科技企业'][i % 3],
      contactName: contacts[i % contacts.length],
      phone: `138${String(10000000 + i * 7919).slice(-8)}`,
      status: i % 9 === 8 ? 'DISABLED' : 'ACTIVE',
      address: ['北京市海淀区', '上海市浦东新区', '广州市天河区'][i % 3],
      remark: '',
    })),
    suppliers: Array.from({ length: 35 }, (_, i) => ({
      id: i + 1,
      supplierCode: `S${String(i + 1).padStart(4, '0')}`,
      supplierName: suppliers[i % suppliers.length],
      supplierType: ['原材料供应商', '设备供应商', '服务供应商'][i % 3],
      contactName: ['陈经理', '苏经理', '赵经理', '蒋经理', '林经理', '吴经理', '周经理'][i % 7],
      phone: `136${String(i + 1).padStart(8, '0')}`,
      status: i % 11 === 10 ? 'DISABLED' : 'ACTIVE',
      address: ['广州市白云区', '深圳市南山区', '苏州市工业园区'][i % 3],
      remark: '',
    })),
    users,
  }
}

export const dashboardData = {
  summary: [
    { key: 'salesOrderAmount', label: '本月销售订单额', value: 1234567, change: 12.5, available: true, icon: 'ShoppingCart', color: '#4c8dff' },
    { key: 'purchaseOrderAmount', label: '原材料采购额', value: 890123, change: -3.2, available: true, icon: 'ShoppingBag', color: '#21b890' },
    { key: 'inventoryValue', label: '成品与物料库存值', value: 2345678, change: 8.1, available: true, icon: 'Box', color: '#7c5cfc' },
    { key: 'receivableAmount', label: '待回款金额', value: 456789, change: 15.3, available: true, icon: 'Wallet', color: '#f59e0b' },
    { key: 'payableAmount', label: '应付账款', value: 321456, change: -2.1, available: true, icon: 'CreditCard', color: '#ef5b63' },
    { key: 'productionOrderCount', label: '生产任务', value: 156, change: -5.4, available: true, icon: 'SetUp', color: '#6f9dfb', count: true },
  ],
  salesTrend: [420000, 510000, 480000, 560000, 590000, 620000, 600000, 900000, 800000, 1000000, 900000, 1050000],
  months: ['2023-07', '2023-08', '2023-09', '2023-10', '2023-11', '2023-12', '2024-01', '2024-02', '2024-03', '2024-04', '2024-05', '2024-06'],
  productRatio: [
    { name: '工业控制设备', value: 36 },
    { name: '流体输送设备', value: 20.7 },
    { name: '自动化输送设备', value: 16.4 },
    { name: '工业工作站', value: 12.3 },
    { name: '其他', value: 8.6 },
  ],
  todos: [
    { label: '待确认销售订单', count: 12, color: '#ef4444' },
    { label: '待采购生产物料', count: 6, color: '#f59e0b' },
    { label: '低库存物料', count: 5, color: '#ef4444' },
    { label: '待生产任务', count: 7, color: '#7c5cfc' },
    { label: '待回款客户', count: 9, color: '#21b890' },
  ],
}

export const reportData = {
  summary: [
    { label: '销售总额', value: 1234567, format: 'money' },
    { label: '销售成本', value: 789123, format: 'money' },
    { label: '毛利额', value: 445444, format: 'money' },
    { label: '毛利率', value: 36.11, format: 'percent' },
  ],
  months: ['2024-01', '2024-02', '2024-03', '2024-04', '2024-05', '2024-06'],
  sales: [147000, 181000, 127000, 183000, 184000, 223000],
  costs: [82000, 110000, 93000, 106000, 111000, 145000],
  categories: [
    { name: '工业控制设备', value: 36 },
    { name: '流体输送设备', value: 20.7 },
    { name: '自动化输送设备', value: 16.4 },
    { name: '工业工作站', value: 12.3 },
    { name: '其他', value: 8.6 },
  ],
  customerTop: customers.slice(0, 6).map((name, index) => ({ name, value: 260000 - index * 28000 })),
  details: ['2024-06','2024-05','2024-04','2024-03','2024-02','2024-01'].map((month, index) => {
    const salesAmount = [218000,165000,169000,138000,176000,128000][index]
    const costAmount = [145000,111000,106000,93000,110000,82000][index]
    const grossProfit = salesAmount - costAmount
    return { month, orderCount: [38,31,30,26,33,25][index], salesAmount, costAmount, grossProfit, grossMargin: Number((grossProfit / salesAmount * 100).toFixed(2)) }
  }),
}
