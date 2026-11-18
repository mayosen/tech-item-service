import { FormEvent, useState } from 'react'
import { EquipmentInput } from '../api/equipment'
import { EQUIPMENT_TYPES } from '../types'

interface Props {
  initial?: EquipmentInput
  onSubmit: (input: EquipmentInput) => void
  onCancel: () => void
}

export function EquipmentForm({ initial, onSubmit, onCancel }: Props) {
  const [name, setName] = useState(initial?.name ?? '')
  const [type, setType] = useState(initial?.type ?? EQUIPMENT_TYPES[0].code)
  const [inventoryNumber, setInventoryNumber] = useState(initial?.inventoryNumber ?? '')
  const [error, setError] = useState<string | null>(null)

  const submit = (e: FormEvent) => {
    e.preventDefault()
    if (!name.trim() || !inventoryNumber.trim()) {
      setError('Заполните все обязательные поля')
      return
    }
    onSubmit({ name: name.trim(), type, inventoryNumber: inventoryNumber.trim() })
  }

  return (
    <div className="overlay">
      <form className="modal" onSubmit={submit}>
        <h2>{initial ? 'Изменить оборудование' : 'Добавить оборудование'}</h2>

        <label>
          Наименование *
          <input value={name} onChange={(e) => setName(e.target.value)} autoFocus />
        </label>

        <label>
          Тип *
          <select value={type} onChange={(e) => setType(e.target.value)}>
            {EQUIPMENT_TYPES.map((t) => (
              <option key={t.code} value={t.code}>
                {t.label}
              </option>
            ))}
          </select>
        </label>

        <label>
          Инвентарный номер *
          <input value={inventoryNumber} onChange={(e) => setInventoryNumber(e.target.value)} />
        </label>

        {error && <div className="error">{error}</div>}

        <div className="modal-actions">
          <button type="button" className="btn" onClick={onCancel}>
            Отмена
          </button>
          <button type="submit" className="btn primary">
            Сохранить
          </button>
        </div>
      </form>
    </div>
  )
}