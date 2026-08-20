export interface ApiResult<T> {
  code: number
  message: string
  data: T
}

export interface PageResult<T> {
  total: number
  page: number
  pageSize: number
  records: T[]
}

export type LookupKey =
  | 'customers' | 'suppliers' | 'products' | 'roles'
  | 'departments' | 'categories' | 'salespersons'
  | 'finished-products' | 'production-materials'

export interface PageQuery {
  page: number
  pageSize: number
  keyword?: string
  status?: string
  startDate?: string
  endDate?: string
  [key: string]: unknown
}

export type BusinessRecord = Record<string, unknown> & { id: number }

export type ValidationRule =
  | { kind: 'required'; message: string }
  | { kind: 'positive'; min: number; precision?: number; message: string }
  | { kind: 'phone'; message: string }
  | { kind: 'dateAfterOrEqual'; otherKey: string; message: string }
  | { kind: 'range'; min: number; max: number; message: string }

export type RowPredicate = (row: BusinessRecord) => boolean

export type FieldType = 'text' | 'select' | 'date' | 'dateRange' | 'number' | 'textarea'

export interface OptionItem {
  label: string
  value: string | number
  code?: string
  disabled?: boolean
  unitCost?: number
  availableQuantity?: number
  category?: string
  itemType?: string
  modelCode?: string
  seriesName?: string
  material?: string
  color?: string
  specification?: string
  imageUrl?: string
  unit?: string
}

export interface FieldConfig {
  key: string
  label: string
  type?: FieldType
  placeholder?: string
  lookup?: LookupKey
  displayKey?: string
  options?: OptionItem[]
  required?: boolean
  min?: number
  span?: number
  validation?: ValidationRule[]
}

export interface ColumnConfig {
  key: string
  label: string
  minWidth?: number
  width?: number
  align?: 'left' | 'center' | 'right'
  format?: 'money' | 'number' | 'status' | 'date'
}

export interface RowAction {
  key: string
  label: string
  type?: 'primary' | 'success' | 'warning' | 'danger' | 'info'
  visible?: (row: BusinessRecord) => boolean
  permission?: string
}

export interface BusinessPageConfig {
  module: string
  title: string
  searchFields: FieldConfig[]
  columns: ColumnConfig[]
  formFields: FieldConfig[]
  rowActions?: RowAction[]
  canCreate?: boolean
  canExport?: boolean
  exportPermission?: string
  canEdit?: boolean | RowPredicate
  canDelete?: boolean | RowPredicate
  createPermission?: string
  updatePermission?: string
  deletePermission?: string
}
