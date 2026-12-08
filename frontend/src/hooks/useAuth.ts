import { useState, useCallback } from 'react'

export interface User {
  userId: string
  name: string
  email: string
}

function readStoredUser(): User | null {
  const stored = localStorage.getItem('user')
  if (!stored) return null
  try {
    return JSON.parse(stored) as User
  } catch {
    localStorage.removeItem('user')
    return null
  }
}

export function useAuth() {
  const [user, setUser] = useState<User | null>(readStoredUser)

  const loginUser = useCallback((token: string, userData: User) => {
    localStorage.setItem('token', token)
    localStorage.setItem('user', JSON.stringify(userData))
    setUser(userData)
  }, [])

  const logout = useCallback(() => {
    localStorage.removeItem('token')
    localStorage.removeItem('user')
    setUser(null)
  }, [])

  return { user, loginUser, logout, isAuthenticated: !!user }
}
