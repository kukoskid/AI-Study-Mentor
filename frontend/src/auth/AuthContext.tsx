import { useEffect, useState, type ReactNode } from 'react'
import { apiRequest } from '../api/client'
import { AuthContext, type AuthUser } from './useAuth'
let initial: Promise<AuthUser> | undefined
export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(null)
  const [loading, setLoading] = useState(true)
  useEffect(() => {
    let active = true
    const clear = () => setUser(null)
    window.addEventListener('session-expired', clear)
    initial ??= apiRequest<AuthUser>('/auth/me').finally(() => {
      initial = undefined
    })
    initial
      .then((value) => {
        if (active) setUser(value)
      })
      .catch(() => {
        if (active) clear()
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
      window.removeEventListener('session-expired', clear)
    }
  }, [])
  async function refreshUser() {
    setUser(await apiRequest<AuthUser>('/auth/me'))
  }
  async function logout() {
    await apiRequest('/auth/logout', { method: 'POST', csrf: true })
    setUser(null)
  }
  return (
    <AuthContext.Provider value={{ user, loading, refreshUser, logout }}>
      {children}
    </AuthContext.Provider>
  )
}
