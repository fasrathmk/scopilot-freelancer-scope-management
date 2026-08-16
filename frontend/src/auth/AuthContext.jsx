import { createContext, useContext, useMemo, useState } from 'react'
import { clearSession, getToken, getUsername, setSession } from './session'
import api from '../api/client'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [token, setToken] = useState(getToken())
  const [username, setUsername] = useState(getUsername())

  const value = useMemo(
    () => ({
      token,
      username,
      isAuthenticated: Boolean(token),
      async signup(payload) {
        const { data } = await api.post('/auth/signup', payload)
        setSession(data.token, data.username)
        setToken(data.token)
        setUsername(data.username)
        return data
      },
      async login(payload) {
        const { data } = await api.post('/auth/login', payload)
        setSession(data.token, data.username)
        setToken(data.token)
        setUsername(data.username)
        return data
      },
      logout() {
        clearSession()
        setToken(null)
        setUsername(null)
      },
    }),
    [token, username],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const value = useContext(AuthContext)
  if (!value) {
    throw new Error('useAuth must be used within AuthProvider')
  }
  return value
}
