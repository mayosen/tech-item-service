import { FormEvent, useState } from 'react'
import { MaintenanceRecordInput } from '../api/equipment'

interface Props {
  equipmentName: string
  inventoryNumber: string
  onCancel: () => void
  onSave: (input: MaintenanceRecordInput) => void
}

export function RegisterMaintenanceDialog({
  equipmentName,
  inventoryNumber,
  onCancel,
  onSave,
}: Props) {
  const [date, setDate] = useState('')
  const [description, setDescription] = useState('')
  const [error, setError] = useState<string | null>(null)

  const submit = (e: FormEvent) => {
    e.preventDefault()
    if (!date || !description.trim()) {
      setError('Заполните дату проведения ТО и описание выполненных работ')
      return
    }
    onSave({ maintenanceDate: date, description: description.trim() })
  }

  return (
    <div className="overlay">
      <form className="modal" onSubmit={submit}>
        <h2>Регистрация выполненного ТО</h2>

        <p className="modal-note">
          {equipmentName} (инв. № {inventoryNumber})
        </p>

        <label>
          Дата проведения ТО *
          <input type="date" value={date} onChange={(e) => setDate(e.target.value)} autoFocus />
        </label>

        <label>
          Описание выполненных работ *
          <textarea value={description} onChange={(e) => setDescription(e.target.value)} rows={3} />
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