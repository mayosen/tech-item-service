import { useEffect, useState } from 'react'
import { equipmentApi } from '../api/equipment'
import { EquipmentSummary, RegistryNav, typeLabel } from '../types'

interface Props {
  onNavigate: (nav: RegistryNav) => void
}

const STATUS_SORT_ASC = 'MAINTENANCE_STATUS'

export function SummaryView({ onNavigate }: Props) {
  const [summary, setSummary] = useState<EquipmentSummary | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      try {
        const data = await equipmentApi.summary()
        if (!cancelled) {
          setSummary(data)
          setError(null)
        }
      } catch (e) {
        if (!cancelled) setError((e as Error).message)
      }
    }
    load()
    // Автообновление: опрос сводки, пока страница открыта.
    const id = window.setInterval(load, 5000)
    return () => {
      cancelled = true
      window.clearInterval(id)
    }
  }, [])

  const stat = (label: string, value: number, css: string, nav: RegistryNav) => (
    <button type="button" className={`stat-card clickable${css ? ` ${css}` : ''}`} onClick={() => onNavigate(nav)}>
      <span className="stat-value">{value}</span>
      <span className="stat-label">{label}</span>
    </button>
  )

  return (
    <div className="summary">
      {error && <div className="error">{error}</div>}
      {!summary ? (
        <p className="muted">Загрузка…</p>
      ) : (
        <>
          <h2 className="summary-title">Общая статистика</h2>
          <div className="stat-grid">
            {stat('Всего станков', summary.total, 'stat-total', {})}
            {stat('В норме', summary.ok, 'stat-ok', { sortBy: STATUS_SORT_ASC, sortDir: 'ASC' })}
            {stat('Требуется ТО', summary.dueSoon, 'stat-due', { sortBy: STATUS_SORT_ASC, sortDir: 'DESC' })}
            {stat('ТО просрочено', summary.overdue, 'stat-overdue', { sortBy: STATUS_SORT_ASC, sortDir: 'DESC' })}
          </div>

          <h2 className="summary-title">Статистика по типам станков</h2>
          <table className="table">
            <thead>
              <tr>
                <th>Тип</th>
                <th>Всего</th>
                <th>В норме</th>
                <th>Требуется ТО</th>
                <th>Просрочено</th>
              </tr>
            </thead>
            <tbody>
              {summary.byType.map((t) => (
                <tr key={t.type}>
                  <td className="cell-click" onClick={() => onNavigate({ type: t.type })}>
                    {typeLabel(t.type)}
                  </td>
                  <td className="cell-click" onClick={() => onNavigate({ type: t.type })}>
                    {t.total}
                  </td>
                  <td
                    className="cell-click"
                    onClick={() => onNavigate({ type: t.type, sortBy: STATUS_SORT_ASC, sortDir: 'ASC' })}
                  >
                    {t.ok}
                  </td>
                  <td
                    className="cell-click"
                    onClick={() => onNavigate({ type: t.type, sortBy: STATUS_SORT_ASC, sortDir: 'DESC' })}
                  >
                    {t.dueSoon}
                  </td>
                  <td
                    className="cell-click"
                    onClick={() => onNavigate({ type: t.type, sortBy: STATUS_SORT_ASC, sortDir: 'DESC' })}
                  >
                    {t.overdue}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </>
      )}
    </div>
  )
}