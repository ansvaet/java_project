import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { post } from '../api.js'
import { Field, useForm } from '../components/common.jsx'
import { validateRegistration } from '../validation.js'

export default function Register() {
  const navigate = useNavigate()
  const { values, errors, setErrors, onChange } = useForm({ username: '', password: '', confirmPassword: '' })
  const [serverError, setServerError] = useState('')
  const [sending, setSending] = useState(false)

  async function handleSubmit(e) {
    e.preventDefault()
    setServerError('')
    const found = validateRegistration(values)
    setErrors(found)
    if (Object.keys(found).length > 0) return

    setSending(true)
    try {
      await post('/auth/register', { username: values.username.trim(), password: values.password })
      navigate('/login', { state: { message: 'Регистрация прошла успешно. Войдите с новым логином' } })
    } catch (err) {
      setErrors(err.errors)
      if (Object.keys(err.errors).length === 0) setServerError(err.message)
      setSending(false)
    }
  }

  return (
    <main className="container py-5" style={{ maxWidth: 400 }}>
      <h1 className="h3 mb-4 text-center">Регистрация</h1>
      {serverError && <div className="alert alert-danger">{serverError}</div>}

      <form onSubmit={handleSubmit} className="card card-body" noValidate>
        <Field label="Логин" name="username" value={values.username} onChange={onChange}
               error={errors.username} autoComplete="username" autoFocus />
        <Field label="Пароль" name="password" type="password" value={values.password} onChange={onChange}
               error={errors.password} autoComplete="new-password" />
        <Field label="Повторите пароль" name="confirmPassword" type="password" className="mb-4"
               value={values.confirmPassword} onChange={onChange} error={errors.confirmPassword}
               autoComplete="new-password" />
        <button type="submit" className="btn btn-primary w-100" disabled={sending}>Зарегистрироваться</button>
        <div className="form-text mt-2">Новые пользователи могут только смотреть данные. Изменять их может администратор.</div>
      </form>
      <p className="text-center mt-3">
        Уже есть аккаунт? <Link to="/login">Войти</Link>
      </p>
    </main>
  )
}
