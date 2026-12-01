import React, { createContext, useContext, useEffect, useState, useCallback } from 'react'
import { authApi } from '../api/authApi'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [currentUser, setCurrentUser] = useState(() => {
    const stored = localStorage.getItem('psp_user')
    return stored ? JSON.parse(stored) : null
  })
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    const token = localStorage.getItem('psp_token')
    if (!token) {
      setLoading(false)
      return
    }
    // Re-validate the stored session against the backend on page load.
    authApi
      .me()
      .then((user) => {
        setCurrentUser(user)
        localStorage.setItem('psp_user', JSON.stringify(user))
      })
      .catch(() => {
        localStorage.removeItem('psp_token')
        localStorage.removeItem('psp_user')
        setCurrentUser(null)
      })
      .finally(() => setLoading(false))
  }, [])

  const login = useCallback(async (email, password) => {
    const { token, user } = await authApi.login({ email, password })
    localStorage.setItem('psp_token', token)
    localStorage.setItem('psp_user', JSON.stringify(user))
    setCurrentUser(user)
    return user
  }, [])

  const register = useCallback(async (name, email, password, role) => {
    const { token, user } = await authApi.register({ name, email, password, role })
    localStorage.setItem('psp_token', token)
    localStorage.setItem('psp_user', JSON.stringify(user))
    setCurrentUser(user)
    return user
  }, [])

  const logout = useCallback(() => {
    localStorage.removeItem('psp_token')
    localStorage.removeItem('psp_user')
    setCurrentUser(null)
  }, [])

  const hasRole = useCallback((role) => currentUser?.role === role, [currentUser])

  const value = {
    currentUser,
    isAuthenticated: !!currentUser,
    loading,
    login,
    register,
    logout,
    hasRole,
  }

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used within an AuthProvider')
  return ctx
}
