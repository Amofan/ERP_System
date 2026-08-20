import { mockService } from '@/mock/service'
import type { BomPage, BomQuery, FurnitureBom, FurnitureBomPayload } from '@/types/catalog'
import request from '@/utils/request'

const isMock = import.meta.env.VITE_USE_MOCK !== 'false'

export const bomApi = {
  list: (query: BomQuery): Promise<BomPage> => isMock
    ? mockService.bomList(query)
    : request.get('/boms', { params: query }) as Promise<BomPage>,
  get: (id: number): Promise<FurnitureBom> => isMock
    ? mockService.bomGet(id)
    : request.get(`/boms/${id}`) as Promise<FurnitureBom>,
  create: (payload: FurnitureBomPayload): Promise<FurnitureBom> => isMock
    ? mockService.bomCreate(payload)
    : request.post('/boms', payload) as Promise<FurnitureBom>,
  update: (id: number, payload: FurnitureBomPayload): Promise<FurnitureBom> => isMock
    ? mockService.bomUpdate(id, payload)
    : request.put(`/boms/${id}`, payload) as Promise<FurnitureBom>,
  activate: (id: number): Promise<FurnitureBom> => isMock
    ? mockService.bomActivate(id)
    : request.post(`/boms/${id}/activate`) as Promise<FurnitureBom>,
  archive: (id: number): Promise<FurnitureBom> => isMock
    ? mockService.bomArchive(id)
    : request.post(`/boms/${id}/archive`) as Promise<FurnitureBom>,
}
