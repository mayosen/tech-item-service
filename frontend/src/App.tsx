import { useCallback, useEffect, useState } from 'react'
import { Equipment, EquipmentInput, equipmentApi } from './api/equipment'
import { Role, ROLES, typeLabel } from './types'
import { EquipmentForm } from './components/EquipmentForm'
import { ConfirmDialog } from './components/ConfirmDialog'

export default function App() {
  const [items, setItems] = useState<Equipment[]>([])
  const [role, setRole] = useState<Role>('EMPLOYEE')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState<Equipment | null>(null)
  const [deleteTarget, setDeleteTarget] = useState<Equipment | null>(null)

  const load = useCallback(async () => {
    try {
      setError(null)
      setItems(await equipmentApi.list())
    } catch (e) {
      setError((e as Error).message)
    } finally {
      setLoading(false)
    }
  }, [])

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
          <button className="btn primary" onClick={() => { setEditing(null); setFormOpen(true) }}>
            Добавить оборудование
          </button>
        </div>

        {error && <div className="error">{error}</div>}

        {loading ? (
          <p className="muted">Загрузка…</p>
        ) : items.length === 0 ? (
          <p className="empty">Оборудование отсутствует</p>
        ) : (
          <table className="table">
            <thead>
              <tr>
                <th>Наименование</th>
                <th>Тип</th>
                <th>Инвентарный номер</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {items.map((item) => (
                <tr key={item.id}>
                  <td>{item.name}</td>
                  <td>{typeLabel(item.type)}</td>
                  <td>{item.inventoryNumber}</td>
                  <td className="actions">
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
    </div>
  )
}