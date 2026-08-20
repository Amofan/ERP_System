export interface StateAction {
  key: string
  label: string
  from: readonly string[]
  to: string
  error: string
}

export interface ModuleStateMatrix {
  editable: readonly string[]
  deletable: readonly string[]
  actions: readonly StateAction[]
}

export type StateMatrixModule = 'sales' | 'purchase' | 'production'

export const stateMatrix: Record<StateMatrixModule, ModuleStateMatrix> = {
  sales: {
    editable: ['PENDING_REVIEW'],
    deletable: ['PENDING_REVIEW', 'CANCELLED'],
    actions: [
      { key: 'approve', label: '审核', from: ['PENDING_REVIEW'], to: 'PENDING_SHIP', error: '当前状态不能审核' },
      { key: 'ship', label: '发货', from: ['APPROVED', 'PENDING_SHIP'], to: 'SHIPPED', error: '当前状态不能发货' },
    ],
  },
  purchase: {
    editable: ['PENDING_REVIEW'],
    deletable: ['PENDING_REVIEW', 'CANCELLED'],
    actions: [
      { key: 'approve', label: '审核', from: ['PENDING_REVIEW'], to: 'PENDING_RECEIVE', error: '当前状态不能审核' },
      { key: 'receive', label: '收货', from: ['APPROVED', 'PENDING_RECEIVE'], to: 'RECEIVED', error: '当前状态不能收货' },
    ],
  },
  production: {
    editable: ['PENDING', 'RELEASED', 'PAUSED'],
    deletable: ['PENDING', 'CANCELLED'],
    actions: [
      { key: 'release', label: '下达', from: ['PENDING'], to: 'RELEASED', error: '当前状态不能下达' },
      { key: 'start', label: '开始生产', from: ['RELEASED', 'PAUSED'], to: 'IN_PROGRESS', error: '当前状态不能开始生产' },
      { key: 'pause', label: '暂停', from: ['IN_PROGRESS'], to: 'PAUSED', error: '仅生产中订单可暂停' },
      { key: 'complete', label: '完成', from: ['IN_PROGRESS'], to: 'COMPLETED', error: '仅生产中订单可完成' },
    ],
  },
}

export const allowsState = (module: StateMatrixModule, operation: 'editable' | 'deletable', status: unknown) =>
  stateMatrix[module][operation].includes(String(status))

export const workflowAction = (module: StateMatrixModule, action: string, status: unknown) =>
  stateMatrix[module].actions.find((candidate) => candidate.key === action && candidate.from.includes(String(status)))
