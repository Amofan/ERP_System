import type { BusinessRecord } from '@/types/common'

export interface FurnitureDisplayProfile {
  productName: string
  modelCode: string
  series: string
  material: string
  color: string
  specification: string
  imageUrl: string
  deliveryDate: string
  progress: string
}

const furnitureModules = new Set(['sales', 'purchase', 'inventory', 'production'])
export const furniturePlaceholder = '/furniture-placeholder.svg'

const text = (record: BusinessRecord | null | undefined, key: string) => {
  const value = record?.[key]
  return value === null || value === undefined || value === '' ? '' : String(value)
}

export const supportsFurnitureProfile = (module?: string) => furnitureModules.has(module ?? '')

export const getFurnitureDisplayProfile = (module: string | undefined, record: BusinessRecord | null | undefined): FurnitureDisplayProfile | null => {
  if (!supportsFurnitureProfile(module)) return null
  const firstItem = module === 'sales' && Array.isArray(record?.items) && record.items.length
    ? record.items[0] as BusinessRecord
    : null
  const product = firstItem ?? record
  return {
    productName: text(product, 'productName') || '未维护',
    modelCode: text(product, 'modelCode') || '未维护',
    series: text(product, 'seriesName') || '未维护',
    material: text(product, 'material') || '未维护',
    color: text(product, 'color') || '未维护',
    specification: text(product, 'specification') || '未维护',
    imageUrl: text(product, 'imageUrl'),
    deliveryDate: text(record, module === 'purchase' ? 'expectedArrivalDate' : module === 'production' ? 'plannedEndDate' : 'deliveryDate') || '未维护',
    progress: text(record, 'status') || '未维护',
  }
}
