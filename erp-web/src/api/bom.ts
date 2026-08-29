import { mockService } from '@/mock/service'
import type { BomPage, BomQuery, ProductBom, ProductBomPayload } from '@/types/catalog'
import request from '@/utils/request'

const isMock = import.meta.env.VITE_USE_MOCK !== 'false'

export const bomApi = {
  list: (query: BomQuery): Promise<BomPage> => isMock
    ? mockService.bomList(query)
    : request.get('/boms', { params: query }) as Promise<BomPage>,
  get: (id: number): Promise<ProductBom> => isMock
    ? mockService.bomGet(id)
    : request.get(`/boms/${id}`) as Promise<ProductBom>,
  create: (payload: ProductBomPayload): Promise<ProductBom> => isMock
    ? mockService.bomCreate(payload)
    : request.post('/boms', payload) as Promise<ProductBom>,
  update: (id: number, payload: ProductBomPayload): Promise<ProductBom> => isMock
    ? mockService.bomUpdate(id, payload)
    : request.put(`/boms/${id}`, payload) as Promise<ProductBom>,
  activate: (id: number): Promise<ProductBom> => isMock
    ? mockService.bomActivate(id)
    : request.post(`/boms/${id}/activate`) as Promise<ProductBom>,
  archive: (id: number): Promise<ProductBom> => isMock
    ? mockService.bomArchive(id)
    : request.post(`/boms/${id}/archive`) as Promise<ProductBom>,
}
