import { createContext, useCallback, useContext, useEffect, useState } from 'react'
import { Navigate, useLocation } from 'react-router-dom'
import { get, post, setUnauthorizedHandler } from './api.js'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  // undefined: still asking the backend; null: not logged in
  const [user, setUser] = useState(undefined)
  // Why the user was sent to the login page; RequireAuth passes it on
  const [notice, setNotice] = useState(null)

  useEffect(() => {
    setUnauthorizedHandler(() => {
      setNotice('Сессия истекла, войдите снова')
      setUser(null)
    })
    get('/auth/me').then(setUser, () => setUser(null))
  }, [])

  const login = useCallback(async (username, password) => {
    const me = await post('/auth/login', { username, password })
    setNotice(null)
    setUser(me)
  }, [])

  const logout = useCallback(async () => {
    try {
      await post('/auth/logout')
    } finally {
      setNotice('Вы вышли из системы')
      setUser(null)
    }
  }, [])

  return <AuthContext.Provider value={{ user, notice, login, logout }}>{children}</AuthContext.Provider>
}

export function useAuth() {
  return useContext(AuthContext)
}

/** Shows the page only to a logged-in user; others go to the login page and come back after. */
export function RequireAuth({ children, admin = false }) {
  const { user, notice } = useAuth()
  const location = useLocation()

  if (user === undefined) {
    return <div className="container py-5 text-center text-secondary">Загрузка…</div>
  }
  if (user === null) {
    return <Navigate to="/login" replace state={{ from: location, message: notice }} />
  }
  if (admin && !user.admin) {
    return (
      <main className="container py-4">
        <div className="alert alert-warning">Эта страница доступна только администратору.</div>
      </main>
    )
  }
  return children
}
