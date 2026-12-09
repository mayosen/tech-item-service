import { FormEvent, useState } from 'react'
import { todayIso } from '../types'

interface Props {
  equipmentName: string
  inventoryNumber: string
  currentDate?: string | null
  onCancel: () => void
  onSave: (date: string) => void
}

export function PlanMaintenanceDialog({
  equipmentName,
  inventoryNumber,
  currentDate,
  onCancel,
  onSave,
}: Props) {
  const [date, setDate] = useState(currentDate ?? '')
  const [error, setError] = useState<string | null>(null)
  const min = todayIso()

  const submit = (e: FormEvent) => {
    e.preventDefault()
    if (!date) {
      setError('Укажите дату следующего технического обслуживания')
      return
    }
    if (date < min) {
      setError('Дата следующего ТО не может быть в прошлом')
      return
    }
    onSave(date)
  }

  return (
    <div className="overlay">
      <form className="modal" onSubmit={submit}>
        <h2>Планирование ТО</h2>

        <p className="modal-note">
          {equipmentName} (инв. № {inventoryNumber})
        </p>

        <label>
          Дата следующего ТО *
          <input
            type="date"
            value={date}
            min={min}
            onChange={(e) => setDate(e.target.value)}
            autoFocus
          />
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