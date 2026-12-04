import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { get, post, put } from '../api.js'
import { Alerts, Field, Loading, useForm, useLoad } from '../components/common.jsx'
import { clean, validateCompany } from '../validation.js'

const EMPTY = { name: '', country: '', email: '', phone: '' }

export default function CompanyForm() {
  const { id } = useParams()
  const navigate = useNavigate()
  const { values, setValues, errors, setErrors, onChange } = useForm(EMPTY)
  const [serverError, setServerError] = useState(null)
  const [sending, setSending] = useState(false)
  const { data, error, loading } = useLoad(() => (id ? get(`/companies/${id}`) : Promise.resolve(null)), [id])

  useEffect(() => {
    if (data) {
      setValues({ name: data.name, country: data.country ?? '', email: data.email ?? '', phone: data.phone ?? '' })
    }
  }, [data, setValues])

  async function handleSubmit(e) {
    e.preventDefault()
    setServerError(null)
    const body = clean(values)
    const found = validateCompany(body)
    setErrors(found)
    if (Object.keys(found).length > 0) return

    setSending(true)
    try {
      const saved = id ? await put(`/companies/${id}`, body) : await post('/companies', body)
      navigate('/companies', { state: { message: `Компания «${saved.name}» сохранена` } })
    } catch (err) {
      setErrors(err.errors)
      if (Object.keys(err.errors).length === 0) setServerError(err.message)
      setSending(false)
    }
  }

  if (loading) return <main className="container py-4"><Loading /></main>
  if (error) return <main className="container py-4"><Alerts error={error.message} /></main>

  const field = (name) => ({ name, value: values[name], onChange, error: errors[name] })

  return (
    <main className="container py-4" style={{ maxWidth: 720 }}>
      <h1 className="h3 mb-3">{id ? 'Редактирование компании' : 'Новая компания'}</h1>
      <Alerts error={serverError} />

      <form onSubmit={handleSubmit} className="card card-body" noValidate>
        <Field label="Название *" {...field('name')} />
        <div className="row g-3 mb-4">
          <Field label="Страна" className="col-md-4" placeholder="RU" {...field('country')} />
          <Field label="Почта" className="col-md-4" type="email" {...field('email')} />
          <Field label="Телефон" className="col-md-4" type="tel" {...field('phone')} />
        </div>
        <div className="d-flex gap-2">
          <button type="submit" className="btn btn-primary" disabled={sending}>Сохранить</button>
          <Link to="/companies" className="btn btn-outline-secondary">Отмена</Link>
        </div>
      </form>
    </main>
  )
}
