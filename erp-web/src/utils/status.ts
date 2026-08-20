export interface StatusMeta {
  label: string
  type: 'success' | 'warning' | 'danger' | 'info' | 'primary'
}

const statuses: Record<string, StatusMeta> = {
  PENDING_REVIEW: { label: '待审核', type: 'warning' },
  APPROVED: { label: '已审核', type: 'success' },
  PENDING_SHIP: { label: '待发货', type: 'warning' },
  SHIPPED: { label: '已发货', type: 'primary' },
  COMPLETED: { label: '已完成', type: 'success' },
  CANCELLED: { label: '已取消', type: 'info' },
  PENDING_RECEIVE: { label: '待收货', type: 'warning' },
  RECEIVED: { label: '已收货', type: 'success' },
  NORMAL: { label: '正常', type: 'success' },
  WARNING: { label: '预警', type: 'warning' },
  OUT_OF_STOCK: { label: '缺货', type: 'danger' },
  PENDING: { label: '待下达', type: 'warning' },
  RELEASED: { label: '已下达', type: 'info' },
  IN_PROGRESS: { label: '生产中', type: 'primary' },
  PAUSED: { label: '已暂停', type: 'warning' },
  UNPAID: { label: '未收款', type: 'danger' },
  PARTIAL: { label: '部分收款', type: 'warning' },
  PAID: { label: '已收款', type: 'success' },
  OVERDUE: { label: '已逾期', type: 'danger' },
  ACTIVE: { label: '正常', type: 'success' },
  DISABLED: { label: '停用', type: 'danger' },
}

const moduleStatuses: Record<string, Record<string, StatusMeta>> = {
  sales: {
    PENDING_REVIEW: { label: '待确认', type: 'warning' },
    APPROVED: { label: '待备料', type: 'primary' },
    PENDING_SHIP: { label: '待发货', type: 'warning' },
    SHIPPED: { label: '配送中', type: 'primary' },
    COMPLETED: { label: '已交付', type: 'success' },
  },
  purchase: {
    PENDING_REVIEW: { label: '待确认', type: 'warning' },
    APPROVED: { label: '待到货', type: 'primary' },
    PENDING_RECEIVE: { label: '待验收入库', type: 'warning' },
    RECEIVED: { label: '已到货', type: 'success' },
  },
  production: {
    PENDING: { label: '待排产', type: 'warning' },
    RELEASED: { label: '待生产', type: 'info' },
    IN_PROGRESS: { label: '生产中', type: 'primary' },
    PAUSED: { label: '已暂停', type: 'warning' },
    COMPLETED: { label: '待质检', type: 'success' },
  },
  receivables: {
    UNPAID: { label: '待回款', type: 'danger' },
    PARTIAL: { label: '部分回款', type: 'warning' },
    PAID: { label: '已回款', type: 'success' },
    OVERDUE: { label: '逾期未回款', type: 'danger' },
  },
}

export const getStatusMeta = (status: unknown, module?: string): StatusMeta =>
  moduleStatuses[module ?? '']?.[String(status)] ?? statuses[String(status)] ?? { label: String(status ?? '-'), type: 'info' }
