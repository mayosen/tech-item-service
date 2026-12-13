import { MouseEvent, ReactNode, useLayoutEffect, useRef, useState } from 'react'
import { createPortal } from 'react-dom'

interface Props {
  icon: ReactNode
  tooltip: string
  variant?: 'default' | 'danger'
  disabled?: boolean
  onClick?: (e: MouseEvent<HTMLButtonElement>) => void
}

interface Coords {
  top: number
  left: number
}

const GAP = 8
const MARGIN = 8

/**
 * Кнопка-иконка со всплывающей подсказкой. Подсказка позиционируется через
 * `position: fixed` с зажимом по границам окна, чтобы длинный текст (например,
 * «Записей об обслуживании пока нет») не выходил за экран у правого края реестра.
 * Обёртка-`span` нужна, чтобы hover срабатывал и на disabled-кнопке (у disabled
 * кнопок браузер не шлёт mouse-события).
 */
export function IconButton({ icon, tooltip, variant = 'default', disabled = false, onClick }: Props) {
  const wrapRef = useRef<HTMLSpanElement>(null)
  const tipRef = useRef<HTMLDivElement>(null)
  const [hovered, setHovered] = useState(false)
  const [coords, setCoords] = useState<Coords | null>(null)

  const show = () => {
    setHovered(true)
    setCoords(null)
  }

  const hide = () => {
    setHovered(false)
    setCoords(null)
  }

  // При появлении подсказки измеряем её размер (она временно рендерится скрытой в (0,0))
  // и вычисляем позицию над иконкой с зажимом, чтобы не выходить за границы окна.
  useLayoutEffect(() => {
    if (!hovered || coords) return
    const wrap = wrapRef.current
    const tip = tipRef.current
    if (!wrap || !tip) return
    const rect = wrap.getBoundingClientRect()
    const tipRect = tip.getBoundingClientRect()
    let left = rect.left + rect.width / 2 - tipRect.width / 2
    let top = rect.top - tipRect.height - GAP
    left = Math.max(MARGIN, Math.min(left, window.innerWidth - tipRect.width - MARGIN))
    if (top < MARGIN) {
      top = rect.bottom + GAP
    }
    top = Math.max(MARGIN, Math.min(top, window.innerHeight - tipRect.height - MARGIN))
    setCoords({ top, left })
  }, [hovered, coords])

  const visible = hovered && coords !== null

  return (
    <span
      className="icon-btn-wrap"
      ref={wrapRef}
      onMouseEnter={show}
      onMouseLeave={hide}
      onFocus={show}
      onBlur={hide}
    >
      <button
        type="button"
        className={`icon-btn${variant === 'danger' ? ' danger' : ''}${disabled ? ' disabled' : ''}`}
        aria-label={tooltip}
        disabled={disabled}
        onClick={onClick}
      >
        {icon}
      </button>
      {hovered &&
        createPortal(
          <div
            ref={tipRef}
            className="icon-tooltip"
            style={visible ? { top: coords.top, left: coords.left, visibility: 'visible' } : { top: 0, left: 0, visibility: 'hidden' }}
          >
            {tooltip}
          </div>,
          document.body,
        )}
    </span>
  )
}