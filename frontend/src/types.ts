export const EQUIPMENT_TYPES: { code: string; label: string }[] = [
  { code: 'LATHE', label: 'Токарный станок' },
  { code: 'MILLING', label: 'Фрезерный станок' },
  { code: 'DRILLING', label: 'Сверлильный станок' },
  { code: 'GRINDING', label: 'Шлифовальный станок' },
]

export const typeLabel = (code: string): string =>
  EQUIPMENT_TYPES.find((t) => t.code === code)?.label ?? code

export const formatDate = (iso?: string | null): string => {
  if (!iso) return '—'
  return iso
}

export const todayIso = (): string => {
  const now = new Date()
  const y = now.getFullYear()
  const m = String(now.getMonth() + 1).padStart(2, '0')
  const d = String(now.getDate()).padStart(2, '0')
  return `${y}-${m}-${d}`
}

export type MaintenanceStatus = 'OK' | 'DUE_SOON' | 'OVERDUE'

export const MAINTENANCE_STATUSES: { code: MaintenanceStatus | ''; label: string }[] = [
  { code: 'DUE_SOON', label: 'Требуется ТО' },
  { code: 'OVERDUE', label: 'ТО просрочено' },
]

export const maintenanceStatusLabel = (code?: string | null): string => {
  if (code === 'DUE_SOON') return 'Требуется ТО'
  if (code === 'OVERDUE') return 'ТО просрочено'
  return ''
}

export type Role = 'EMPLOYEE' | 'TECHNICIAN' | 'MANAGER'

export const ROLES: { code: Role; label: string }[] = [
  { code: 'EMPLOYEE', label: 'Сотрудник' },
  { code: 'TECHNICIAN', label: 'Технический специалист' },
  { code: 'MANAGER', label: 'Руководитель' },
]

export const roleLabel = (code: string): string =>
  ROLES.find((r) => r.code === code)?.label ?? code

export interface CurrentUser {
  username: string
  role: Role
}

export interface EquipmentTypeSummary {
  type: string
  total: number
  ok: number
  dueSoon: number
  overdue: number
}

export interface EquipmentSummary {
  total: number
  ok: number
  dueSoon: number
  overdue: number
  byType: EquipmentTypeSummary[]
}

/** Параметры перехода со страницы сводки в реестр (фильтр по типу и/или сортировка по статусу ТО). */
export interface RegistryNav {
  type?: string
  sortBy?: string
  sortDir?: 'ASC' | 'DESC'
}