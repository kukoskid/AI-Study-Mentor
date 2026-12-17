import { createContext, useContext } from 'react'
export type AuthUser = {
  id: string
  fullName: string
  email: string
  createdAt: string | null
}
export const AuthContext = createContext<
  | {
      user: AuthUser | null
      loading: boolean
      refreshUser: () => Promise<void>
      logout: () => Promise<void>
    }
  | undefined
>(undefined)
export function useAuth() {
  const value = useContext(AuthContext)
  if (!value) throw new Error('AuthProvider missing')
  return value
}
