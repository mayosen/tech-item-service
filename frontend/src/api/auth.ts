import { CurrentUser } from '../types'

const encode = (s: string): string => encodeURIComponent(s)

export const authApi = {
  login: (username: string, password: string): Promise<Response> =>
    fetch('/api/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      body: `username=${encode(username)}&password=${encode(password)}`,
      credentials: 'include',
    }),
  logout: (): Promise<Response> =>
    fetch('/api/logout', { method: 'POST', credentials: 'include' }),
  me: (): Promise<CurrentUser | null> =>
    fetch('/api/auth/me', { credentials: 'include' }).then(async (r) => {
      if (r.status === 401) return null
      if (!r.ok) throw new Error(`Ошибка запроса: ${r.status}`)
      return r.json() as Promise<CurrentUser>
    }),
}