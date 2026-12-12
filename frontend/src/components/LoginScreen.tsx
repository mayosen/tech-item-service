import { FormEvent, useState } from 'react'

interface Props {
  onLogin: (username: string, password: string) => Promise<boolean>
}

export function LoginScreen({ onLogin }: Props) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    setError(null)
    setSubmitting(true)
    try {
      const ok = await onLogin(username, password)
      if (!ok) {
        setError('Неверный логин или пароль')
      }
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="login-screen">
      <form className="login-card" onSubmit={submit}>
        <h1>Вход в систему</h1>
        <p className="muted">Учёт и планирование технического обслуживания оборудования</p>
        <label>
          Логин
          <input
            type="text"
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            autoFocus
          />
        </label>
        <label>
          Пароль
          <input
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />
        </label>
        {error && <div className="error">{error}</div>}
        <button
          className="btn primary"
          type="submit"
          disabled={submitting || !username || !password}
        >
          Войти
        </button>
      </form>
    </div>
  )
}