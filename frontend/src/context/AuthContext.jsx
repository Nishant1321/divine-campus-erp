import { createContext, useContext, useMemo, useState } from 'react'
import api from '../api/client'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    const raw = localStorage.getItem('erp_user')
    return raw ? JSON.parse(raw) : null
  })
  const [accessToken, setAccessToken] = useState(() => localStorage.getItem('erp_access_token'))
  const [refreshToken, setRefreshToken] = useState(() => localStorage.getItem('erp_refresh_token'))

  const login = async (username, password) => {
    const { data } = await api.post('/api/auth/login', { username, password })
    localStorage.setItem('erp_access_token', data.accessToken)
    localStorage.setItem('erp_refresh_token', data.refreshToken)
    localStorage.setItem('erp_user', JSON.stringify(data.user))
    setAccessToken(data.accessToken)
    setRefreshToken(data.refreshToken)
    setUser(data.user)
    return data.user
  }

  const logout = () => {
    localStorage.removeItem('erp_access_token')
    localStorage.removeItem('erp_refresh_token')
    localStorage.removeItem('erp_user')
    setAccessToken(null)
    setRefreshToken(null)
    setUser(null)
  }

  const value = useMemo(
    () => ({ user, accessToken, refreshToken, login, logout, canWrite: user && ['SUPER_ADMIN', 'TENANT_ADMIN'].includes(user.role) }),
    [user, accessToken, refreshToken]
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  return useContext(AuthContext)
}
