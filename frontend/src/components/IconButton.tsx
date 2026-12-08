import { MouseEvent, ReactNode } from 'react'

interface Props {
  icon: ReactNode
  tooltip: string
  variant?: 'default' | 'danger'
  onClick?: (e: MouseEvent<HTMLButtonElement>) => void
}

export function IconButton({ icon, tooltip, variant = 'default', onClick }: Props) {
  return (
    <button
      type="button"
      className={`icon-btn${variant === 'danger' ? ' danger' : ''}`}
      data-tooltip={tooltip}
      aria-label={tooltip}
      onClick={onClick}
    >
      {icon}
    </button>
  )
}