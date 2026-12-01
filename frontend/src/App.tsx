import { useCallback, useEffect, useState } from 'react'
import { Equipment, EquipmentInput, equipmentApi } from './api/equipment'
import { Role, ROLES, EQUIPMENT_TYPES, MAINTENANCE_STATUSES, typeLabel, formatDate, maintenanceStatusLabel } from './types'
import { EquipmentForm } from './components/EquipmentForm'
import { ConfirmDialog } from './components/ConfirmDialog'
import { PlanMaintenanceDialog } from './components/PlanMaintenanceDialog'

export default function App() {
  const [items, setItems] = useState<Equipment[]>([])
  const [role, setRole] = useState<Role>('EMPLOYEE')
  const [search, setSearch] = useState('')
  const [typeFilter, setTypeFilter] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState<Equipment | null>(null)
  const [deleteTarget, setDeleteTarget] = useState<Equipment | null>(null)
  const [maintenanceTarget, setMaintenanceTarget] = useState<Equipment | null>(null)

  const load = useCallback(async () => {
    try {
      setError(null)
      setItems(
        await equipmentApi.list({
          search: search.trim() || undefined,
          type: typeFilter || undefined,
          maintenanceStatus: statusFilter || undefined,
        }),
      )
    } catch (e) {
      setError((e as Error).message)
    } finally {
      setLoading(false)
    }
  }, [search, typeFilter, statusFilter])

  useEffect(() => {
    load()
  }, [load])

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

  return (
    <div className="app">
      <header className="header">
        <h1>Реестр оборудования</h1>
        <label className="role-switch">
          Роль:
          <select value={role} onChange={(e) => setRole(e.target.value as Role)}>
            {ROLES.map((r) => (
              <option key={r.code} value={r.code}>
                {r.label}
              </option>
            ))}
          </select>
        </label>
      </header>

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
          <button className="btn primary" onClick={() => { setEditing(null); setFormOpen(true) }}>
            Добавить оборудование
          </button>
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
                <th>Наименование</th>
                <th>Тип</th>
                <th>Инвентарный номер</th>
                <th>Дата след. ТО</th>
                <th>Статус ТО</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {items.map((item) => (
                <tr key={item.id}>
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
                    {role === 'TECHNICIAN' && (
                      <button
                        className="btn"
                        onClick={() => setMaintenanceTarget(item)}
                      >
                        Планировать ТО
                      </button>
                    )}
                    <button className="btn" onClick={() => { setEditing(item); setFormOpen(true) }}>
                      Изменить
                    </button>
                    <button className="btn danger" onClick={() => setDeleteTarget(item)}>
                      Удалить
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </main>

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
    </div>
  )
}