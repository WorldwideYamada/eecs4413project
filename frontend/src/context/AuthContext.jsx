import { createContext, useCallback, useContext, useEffect, useState } from 'react'
import { api, getToken, setToken } from '../api/client'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    const token = getToken()
    if (!token) {
      setLoading(false)
      return
    }
    api.get('/api/auth/me')
      .then(setUser)
      .catch(() => setToken(null))
      .finally(() => setLoading(false))
  }, [])

  async function login(username, password) {
    const res = await api.post('/api/auth/login', { username, password })
    setToken(res.token)
    setUser(res.user)
    return res.user
  }

  async function register(payload) {
    const res = await api.post('/api/auth/register', payload)
    setToken(res.token)
    setUser(res.user)
    return res.user
  }

  async function logout() {
    try {
      await api.post('/api/auth/logout', {})
    } catch {
      /* ignore */
    }
    setToken(null)
    setUser(null)
  }

  const refresh = useCallback(async () => {
    const me = await api.get('/api/auth/me')
    setUser(me)
    return me
  }, [])

  return (
    <AuthContext.Provider value={{ user, loading, login, register, logout, refresh, setUser }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  return useContext(AuthContext)
}
