import type { PageResult } from './common'

export type ItemType =
  | 'FINISHED_GOOD' | 'RAW_MATERIAL' | 'COMPONENT'
  | 'CONSUMABLE' | 'PACKAGING' | 'OTHER_MATERIAL'

export interface CatalogItem {
  id: number
  sku: string
  productName: string
  itemType: ItemType
  category?: string
  modelCode?: string
  seriesName?: string
  material?: string
  color?: string
  imageUrl?: string
  specification?: string
  unit: string
  unitCost: number
  quantity: number
  availableQuantity: number
  warningThreshold: number
  status: string
  rowVersion: number
  createdAt?: string
  updatedAt?: string
}

export type CatalogPayload = Pick<CatalogItem, 'sku' | 'productName' | 'itemType' | 'unit'>
  & Partial<Omit<CatalogItem, 'id' | 'sku' | 'productName' | 'itemType' | 'unit'>>

export interface CatalogQuery {
  page: number
  pageSize: number
  keyword?: string
  sku?: string
  productName?: string
  itemType?: ItemType | ''
  seriesName?: string
  status?: string
}

export interface ProductBomItem {
  id?: number
  materialItemId: number
  materialName?: string
  materialSku?: string
  quantity: number
  lossRate: number
  unit: string
  sequenceNo: number
}

export type BomStatus = 'DRAFT' | 'ACTIVE' | 'ARCHIVED'

export interface ProductBom {
  id: number
  finishedItemId: number
  finishedItemName?: string
  finishedItemSku?: string
  versionNo: string
  status: BomStatus
  effectiveDate?: string
  remark?: string
  rowVersion: number
  itemCount: number
  createdAt?: string
  updatedAt?: string
  items: ProductBomItem[]
}

export type ProductBomPayload = Pick<ProductBom, 'finishedItemId' | 'versionNo' | 'items'>
  & Partial<Pick<ProductBom, 'effectiveDate' | 'remark' | 'rowVersion'>>

export interface BomQuery {
  page: number
  pageSize: number
  finishedItemId?: number
  status?: BomStatus | ''
  startDate?: string
  endDate?: string
}

export type CatalogPage = PageResult<CatalogItem>
export type BomPage = PageResult<ProductBom>
