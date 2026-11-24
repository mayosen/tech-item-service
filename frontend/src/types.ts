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

export type Role = 'EMPLOYEE' | 'TECHNICIAN' | 'MANAGER'

export const ROLES: { code: Role; label: string }[] = [
  { code: 'EMPLOYEE', label: 'Сотрудник' },
  { code: 'TECHNICIAN', label: 'Технический специалист' },
  { code: 'MANAGER', label: 'Руководитель' },
]