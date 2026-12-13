import { Fragment, useCallback, useEffect, useState } from 'react'
import { ArrowDown, ArrowUp, ArrowUpDown, CalendarPlus, ClipboardCheck, History, Pencil, Trash2 } from 'lucide-react'
import {
  Equipment,
  EquipmentInput,
  MaintenanceRecord,
  MaintenanceRecordInput,
  equipmentApi,
  setUnauthorizedHandler,
} from './api/equipment'
import { authApi } from './api/auth'
import {
  CurrentUser,
  EQUIPMENT_TYPES,
  MAINTENANCE_STATUSES,
  RegistryNav,
  typeLabel,
  formatDate,
  maintenanceStatusLabel,
  roleLabel,
} from './types'
import { EquipmentForm } from './components/EquipmentForm'
import { ConfirmDialog } from './components/ConfirmDialog'
import { PlanMaintenanceDialog } from './components/PlanMaintenanceDialog'
import { RegisterMaintenanceDialog } from './components/RegisterMaintenanceDialog'
import { IconButton } from './components/IconButton'
import { LoginScreen } from './components/LoginScreen'
import { SummaryView } from './components/SummaryView'

type SortField =
  | 'NAME'
  | 'TYPE'
  | 'INVENTORY_NUMBER'
  | 'NEXT_MAINTENANCE_DATE'
  | 'MAINTENANCE_STATUS'

interface SortState {
  by: SortField
  dir: 'ASC' | 'DESC'
}

export default function App() {
  const [items, setItems] = useState<Equipment[]>([])
  const [currentUser, setCurrentUser] = useState<CurrentUser | null>(null)
  const [authLoading, setAuthLoading] = useState(true)
  const [view, setView] = useState<'registry' | 'summary'>('registry')
  const [search, setSearch] = useState('')
  const [typeFilter, setTypeFilter] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [sort, setSort] = useState<SortState | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState<Equipment | null>(null)
  const [deleteTarget, setDeleteTarget] = useState<Equipment | null>(null)
  const [maintenanceTarget, setMaintenanceTarget] = useState<Equipment | null>(null)
  const [registerTarget, setRegisterTarget] = useState<Equipment | null>(null)
  const [openHistoryId, setOpenHistoryId] = useState<number | null>(null)
  const [historyRecords, setHistoryRecords] = useState<MaintenanceRecord[]>([])
  const [historyLoading, setHistoryLoading] = useState(false)

  const handleUnauthorized = useCallback(() => {
    setCurrentUser(null)
    setView('registry')
  }, [])

  useEffect(() => {
    setUnauthorizedHandler(handleUnauthorized)
    return () => setUnauthorizedHandler(null)
  }, [handleUnauthorized])

  useEffect(() => {
    authApi
      .me()
      .then(setCurrentUser)
      .catch(() => setCurrentUser(null))
      .finally(() => setAuthLoading(false))
  }, [])

  const load = useCallback(async () => {
    try {
      setError(null)
      setItems(
        await equipmentApi.list({
          search: search.trim() || undefined,
          type: typeFilter || undefined,
          maintenanceStatus: statusFilter || undefined,
          sortBy: sort?.by,
          sortDir: sort?.dir,
        }),
      )
    } catch (e) {
      setError((e as Error).message)
    } finally {
      setLoading(false)
    }
  }, [search, typeFilter, statusFilter, sort])

  const cycleSort = (field: SortField) => {
    setSort((prev) => {
      if (!prev || prev.by !== field) return { by: field, dir: 'ASC' }
      if (prev.dir === 'ASC') return { by: field, dir: 'DESC' }
      return null
    })
  }

  const sortableHeader = (field: SortField, label: string) => {
    const active = sort?.by === field
    const icon = active ? (
      sort!.dir === 'ASC' ? <ArrowUp size={14} /> : <ArrowDown size={14} />
    ) : (
      <ArrowUpDown size={14} />
    )
    return (
      <th>
        <button className={`sortable-header${active ? ' active' : ''}`} onClick={() => cycleSort(field)}>
          {label}
          {icon}
        </button>
      </th>
    )
  }

  useEffect(() => {
    // Грузим реестр только будучи авторизованными; эффект перезапускается после входа
    // (currentUser null → пользователь), чтобы не оставалась устаревшая ошибка 401 с первой загрузки.
    if (currentUser) {
      load()
    }
  }, [load, currentUser])

  const handleLogin = async (username: string, password: string): Promise<boolean> => {
    const res = await authApi.login(username, password)
    if (!res.ok) return false
    const me = await authApi.me()
    if (!me) return false
    setError(null)
    setCurrentUser(me)
    setView('registry')
    return true
  }

  const handleLogout = async () => {
    try {
      await authApi.logout()
    } finally {
      setCurrentUser(null)
      setView('registry')
    }
  }

  // Переход со страницы сводки в реестр с нужным фильтром по типу и/или сортировкой по статусу ТО.
  const navigateToRegistry = useCallback((nav: RegistryNav = {}) => {
    setSearch('')
    setTypeFilter(nav.type ?? '')
    setStatusFilter('')
    setSort(nav.sortBy ? { by: nav.sortBy as SortField, dir: nav.sortDir ?? 'ASC' } : null)
    setView('registry')
  }, [])

  const handleCreate = async (input: EquipmentInput) => {
    await equipmentApi.create(input)
    setFormOpen(false)
    await load()
  }

  const handleUpdate = async (input: EquipmentInput) => {
    if (editing) {
      await equipmentApi.update(editing.id, input)
    }
    setEditing(null)
    setFormOpen(false)
    await load()
  }

  const handleDelete = async () => {
    if (deleteTarget) {
      await equipmentApi.remove(deleteTarget.id)
    }
    setDeleteTarget(null)
    await load()
  }

  const handleSaveMaintenance = async (date: string) => {
    if (maintenanceTarget) {
      await equipmentApi.updateMaintenanceDate(maintenanceTarget.id, date)
    }
    setMaintenanceTarget(null)
    await load()
  }

  const handleSaveMaintenanceRecord = async (input: MaintenanceRecordInput) => {
    if (registerTarget) {
      await equipmentApi.addMaintenanceRecord(registerTarget.id, input)
    }
    setRegisterTarget(null)
    await load()
  }

  const toggleHistory = async (item: Equipment) => {
    if (openHistoryId === item.id) {
      setOpenHistoryId(null)
      setHistoryRecords([])
      return
    }
    setOpenHistoryId(item.id)
    setHistoryLoading(true)
    setHistoryRecords([])
    try {
      setHistoryRecords(await equipmentApi.getMaintenanceHistory(item.id))
    } catch (e) {
      setError((e as Error).message)
    } finally {
      setHistoryLoading(false)
    }
  }

  if (authLoading) {
    return <p className="muted app">Загрузка…</p>
  }

  if (!currentUser) {
    return <LoginScreen onLogin={handleLogin} />
  }

  const role = currentUser.role
  const isEmployee = role === 'EMPLOYEE'
  const isTechnician = role === 'TECHNICIAN'

  return (
    <div className="app">
      <header className="header">
        <h1>Реестр оборудования</h1>
        <div className="header-right">
          {role === 'MANAGER' && (
            <nav className="nav">
              <button
                className={`nav-btn${view === 'registry' ? ' active' : ''}`}
                onClick={() => setView('registry')}
              >
                Реестр
              </button>
              <button
                className={`nav-btn${view === 'summary' ? ' active' : ''}`}
                onClick={() => setView('summary')}
              >
                Сводка
              </button>
            </nav>
          )}
          <span className="user-info">
            {currentUser.username} · {roleLabel(role)}
          </span>
          <button className="btn" onClick={handleLogout}>
            Выйти
          </button>
        </div>
      </header>

      {view === 'summary' ? (
        <SummaryView onNavigate={navigateToRegistry} />
      ) : (
        <main>
          <div className="toolbar">
            <div className="filters">
              <input
                className="search-input"
                type="search"
                placeholder="Поиск по названию или инвентарному номеру"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
              <select value={typeFilter} onChange={(e) => setTypeFilter(e.target.value)}>
                <option value="">Все типы</option>
                {EQUIPMENT_TYPES.map((t) => (
                  <option key={t.code} value={t.code}>
                    {t.label}
                  </option>
                ))}
              </select>
              <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
                <option value="">Все статусы</option>
                {MAINTENANCE_STATUSES.map((s) => (
                  <option key={s.code} value={s.code}>
                    {s.label}
                  </option>
                ))}
              </select>
            </div>
            {isEmployee && (
              <button className="btn primary" onClick={() => { setEditing(null); setFormOpen(true) }}>
                Добавить оборудование
              </button>
            )}
          </div>

          {error && <div className="error">{error}</div>}

          {loading ? (
            <p className="muted">Загрузка…</p>
          ) : items.length === 0 ? (
            <p className="empty">
              {search.trim() || typeFilter || statusFilter
                ? 'Оборудование по заданным условиям не найдено'
                : 'Оборудование отсутствует'}
            </p>
          ) : (
            <table className="table">
              <thead>
                <tr>
                  {sortableHeader('NAME', 'Наименование')}
                  {sortableHeader('TYPE', 'Тип')}
                  {sortableHeader('INVENTORY_NUMBER', 'Инвентарный номер')}
                  {sortableHeader('NEXT_MAINTENANCE_DATE', 'Дата след. ТО')}
                  {sortableHeader('MAINTENANCE_STATUS', 'Статус ТО')}
                  <th />
                </tr>
              </thead>
              <tbody>
                {items.map((item) => (
                  <Fragment key={item.id}>
                    <tr className={openHistoryId === item.id ? 'row-open' : ''} onClick={() => setOpenHistoryId(null)}>
                      <td>{item.name}</td>
                      <td>{typeLabel(item.type)}</td>
                      <td>{item.inventoryNumber}</td>
                      <td>{formatDate(item.nextMaintenanceDate)}</td>
                      <td>
                        {item.maintenanceStatus && (
                          <span className={`badge badge-${item.maintenanceStatus.toLowerCase()}`}>
                            {maintenanceStatusLabel(item.maintenanceStatus)}
                          </span>
                        )}
                      </td>
                      <td className="actions">
                        {isTechnician && (
                          <IconButton
                            icon={<CalendarPlus size={18} />}
                            tooltip="Планировать ТО"
                            onClick={() => setMaintenanceTarget(item)}
                          />
                        )}
                        {isTechnician && (
                          <IconButton
                            icon={<ClipboardCheck size={18} />}
                            tooltip="Регистрировать ТО"
                            onClick={() => setRegisterTarget(item)}
                          />
                        )}
                        <IconButton
                          icon={<History size={18} />}
                          tooltip={item.hasMaintenanceRecords ? 'История обслуживания' : 'Записей об обслуживании пока нет'}
                          disabled={!item.hasMaintenanceRecords}
                          onClick={(e) => { e.stopPropagation(); toggleHistory(item) }}
                        />
                        {isEmployee && (
                          <IconButton
                            icon={<Pencil size={18} />}
                            tooltip="Изменить"
                            onClick={() => { setEditing(item); setFormOpen(true) }}
                          />
                        )}
                        {isEmployee && (
                          <IconButton
                            icon={<Trash2 size={18} />}
                            tooltip="Удалить"
                            variant="danger"
                            onClick={() => setDeleteTarget(item)}
                          />
                        )}
                      </td>
                    </tr>
                    {openHistoryId === item.id && (
                      <tr className="history-dropdown">
                        <td colSpan={6}>
                          {historyLoading ? (
                            <p className="muted history-dropdown-empty">Загрузка…</p>
                          ) : historyRecords.length === 0 ? (
                            <p className="empty history-dropdown-empty">Записей об обслуживании пока нет</p>
                          ) : (
                            <ul className="history-dropdown-list">
                              {historyRecords.map((record) => (
                                <li key={record.id} className="history-dropdown-item">
                                  <span className="history-dropdown-date">{formatDate(record.maintenanceDate)}</span>
                                  <span>{record.description}</span>
                                </li>
                              ))}
                            </ul>
                          )}
                        </td>
                      </tr>
                    )}
                  </Fragment>
                ))}
              </tbody>
            </table>
          )}
        </main>
      )}

      {formOpen && (
        <EquipmentForm
          initial={editing ?? undefined}
          onCancel={() => { setFormOpen(false); setEditing(null) }}
          onSubmit={editing ? handleUpdate : handleCreate}
        />
      )}

      {deleteTarget && (
        <ConfirmDialog
          title="Удалить оборудование?"
          message={`Удалить «${deleteTarget.name}» (инв. № ${deleteTarget.inventoryNumber})?`}
          onCancel={() => setDeleteTarget(null)}
          onConfirm={handleDelete}
        />
      )}

      {maintenanceTarget && (
        <PlanMaintenanceDialog
          equipmentName={maintenanceTarget.name}
          inventoryNumber={maintenanceTarget.inventoryNumber}
          currentDate={maintenanceTarget.nextMaintenanceDate}
          onCancel={() => setMaintenanceTarget(null)}
          onSave={handleSaveMaintenance}
        />
      )}

      {registerTarget && (
        <RegisterMaintenanceDialog
          equipmentName={registerTarget.name}
          inventoryNumber={registerTarget.inventoryNumber}
          onCancel={() => setRegisterTarget(null)}
          onSave={handleSaveMaintenanceRecord}
        />
      )}
    </div>
  )
}