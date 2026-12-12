import { EquipmentSummary } from '../types'

export interface Equipment {
  id: number
  name: string
  type: string
  inventoryNumber: string
  nextMaintenanceDate?: string | null
  maintenanceStatus?: string | null
  hasMaintenanceRecords?: boolean
}

export interface MaintenanceRecord {
  id: number
  equipmentId: number
  maintenanceDate: string
  description: string
}

export interface MaintenanceRecordInput {
  maintenanceDate: string
  description: string
}

export interface EquipmentInput {
  name: string
  type: string
  inventoryNumber: string
}

export interface EquipmentFilter {
  search?: string
  type?: string
  maintenanceStatus?: string
  sortBy?: string
  sortDir?: 'ASC' | 'DESC'
}

const BASE = '/api/equipment'

// Централизованный обработчик истечения сессии (401): приложение возвращает пользователя на экран входа.
let onUnauthorized: (() => void) | null = null

export function setUnauthorizedHandler(handler: (() => void) | null): void {
  onUnauthorized = handler
}

async function handle<T>(res: Response): Promise<T> {
  if (res.status === 401) {
    onUnauthorized?.()
    throw new Error('Требуется авторизация')
  }
  if (!res.ok) {
    throw new Error(`Ошибка запроса: ${res.status}`)
  }
  if (res.status === 204) {
    return undefined as T
  }
  return res.json() as Promise<T>
}

export const equipmentApi = {
  list: (filter: EquipmentFilter = {}): Promise<Equipment[]> => {
    const params = new URLSearchParams()
    if (filter.search) params.set('search', filter.search)
    if (filter.type) params.set('type', filter.type)
    if (filter.maintenanceStatus) params.set('maintenanceStatus', filter.maintenanceStatus)
    if (filter.sortBy) params.set('sortBy', filter.sortBy)
    if (filter.sortDir) params.set('sortDir', filter.sortDir)
    const qs = params.toString()
    return fetch(qs ? `${BASE}?${qs}` : BASE, { credentials: 'include' }).then((r) =>
      handle<Equipment[]>(r),
    )
  },
  summary: (): Promise<EquipmentSummary> =>
    fetch(`${BASE}/summary`, { credentials: 'include' }).then((r) => handle<EquipmentSummary>(r)),
  create: (input: EquipmentInput): Promise<Equipment> =>
    fetch(BASE, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(input),
      credentials: 'include',
    }).then((r) => handle<Equipment>(r)),
  update: (id: number, input: EquipmentInput): Promise<Equipment> =>
    fetch(`${BASE}/${id}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(input),
      credentials: 'include',
    }).then((r) => handle<Equipment>(r)),
  updateMaintenanceDate: (id: number, date: string): Promise<Equipment> =>
    fetch(`${BASE}/${id}/maintenance-date`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ nextMaintenanceDate: date }),
      credentials: 'include',
    }).then((r) => handle<Equipment>(r)),
  addMaintenanceRecord: (id: number, input: MaintenanceRecordInput): Promise<MaintenanceRecord> =>
    fetch(`${BASE}/${id}/maintenance-records`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(input),
      credentials: 'include',
    }).then((r) => handle<MaintenanceRecord>(r)),
  getMaintenanceHistory: (id: number): Promise<MaintenanceRecord[]> =>
    fetch(`${BASE}/${id}/maintenance-records`, { credentials: 'include' }).then((r) =>
      handle<MaintenanceRecord[]>(r),
    ),
  remove: (id: number): Promise<void> =>
    fetch(`${BASE}/${id}`, { method: 'DELETE', credentials: 'include' }).then((r) =>
      handle<void>(r),
    ),
}