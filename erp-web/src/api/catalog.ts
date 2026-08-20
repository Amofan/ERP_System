import { mockService } from '@/mock/service'
import type { CatalogItem, CatalogPage, CatalogPayload, CatalogQuery } from '@/types/catalog'
import request from '@/utils/request'

const isMock = import.meta.env.VITE_USE_MOCK !== 'false'

export const catalogApi = {
  list: (query: CatalogQuery): Promise<CatalogPage> => isMock
    ? mockService.catalogList(query)
    : request.get('/inventory/items', { params: query }) as Promise<CatalogPage>,
  create: (payload: CatalogPayload): Promise<CatalogItem> => isMock
    ? mockService.catalogCreate(payload)
    : request.post('/inventory/items', payload) as Promise<CatalogItem>,
  update: (id: number, payload: CatalogPayload): Promise<CatalogItem> => isMock
    ? mockService.catalogUpdate(id, payload)
    : request.put(`/inventory/items/${id}`, payload) as Promise<CatalogItem>,
}
