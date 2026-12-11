import { MouseEvent, ReactNode } from 'react'

interface Props {
  icon: ReactNode
  tooltip: string
  variant?: 'default' | 'danger'
  disabled?: boolean
  onClick?: (e: MouseEvent<HTMLButtonElement>) => void
}

export function IconButton({ icon, tooltip, variant = 'default', disabled = false, onClick }: Props) {
  return (
    <button
      type="button"
      className={`icon-btn${variant === 'danger' ? ' danger' : ''}${disabled ? ' disabled' : ''}`}
      data-tooltip={tooltip}
      aria-label={tooltip}
      disabled={disabled}
      onClick={onClick}
    >
      {icon}
    </button>
  )
}