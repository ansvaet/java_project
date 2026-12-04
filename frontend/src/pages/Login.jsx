import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth.jsx'

export default function Login() {
  const { user, login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [sending, setSending] = useState(false)

  // Where to go after login: the page that sent us here, or the vessel list
  const from = location.state?.from?.pathname ?? '/vessels'

  if (user) {
    return <Navigate to={from} replace />
  }

  async function handleSubmit(e) {
    e.preventDefault()
    setError('')
    if (!username.trim() || !password) {
      setError('Введите логин и пароль')
      return
    }
    setSending(true)
    try {
      await login(username.trim(), password)
      navigate(from, { replace: true })
    } catch (err) {
      setError(err.message)
      setSending(false)
    }
  }

  return (
    <main className="container py-5" style={{ maxWidth: 400 }}>
      <h1 className="h3 mb-4 text-center">Реестр судов</h1>

      {error && <div className="alert alert-danger">{error}</div>}
      {!error && location.state?.message && <div className="alert alert-success">{location.state.message}</div>}

      <form onSubmit={handleSubmit} className="card card-body" noValidate>
        <div className="mb-3">
          <label htmlFor="username" className="form-label">Логин</label>
          <input id="username" className="form-control" autoComplete="username" autoFocus
                 value={username} onChange={(e) => setUsername(e.target.value)} />
        </div>
        <div className="mb-4">
          <label htmlFor="password" className="form-label">Пароль</label>
          <input id="password" type="password" className="form-control" autoComplete="current-password"
                 value={password} onChange={(e) => setPassword(e.target.value)} />
        </div>
        <button type="submit" className="btn btn-primary w-100" disabled={sending}>Войти</button>
      </form>
      <p className="text-center mt-3">
        Нет аккаунта? <Link to="/register">Зарегистрироваться</Link>
      </p>
    </main>
  )
}
