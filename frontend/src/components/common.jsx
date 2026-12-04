import { useCallback, useEffect, useState } from 'react'
import { useLocation } from 'react-router-dom'

/** Loads data when the page opens. reload() fetches it again after a change. */
export function useLoad(load, deps) {
  const [state, setState] = useState({ data: null, error: null, loading: true })
  const run = useCallback(load, deps)

  const reload = useCallback(() => {
    let cancelled = false
    run().then(
      (data) => !cancelled && setState({ data, error: null, loading: false }),
      (error) => !cancelled && setState({ data: null, error, loading: false }),
    )
    return () => {
      cancelled = true
    }
  }, [run])

  useEffect(() => reload(), [reload])
  return { ...state, reload }
}

/**
 * Message passed with navigate(..., { state: { message } }) from the previous page,
 * plus local messages set with setMessage / setError.
 */
export function useAlerts() {
  const location = useLocation()
  const [message, setMessage] = useState(location.state?.message ?? null)
  const [error, setError] = useState(null)

  // A new navigation (even to the same page with another id) brings its own message
  useEffect(() => {
    setMessage(location.state?.message ?? null)
    setError(null)
  }, [location.key, location.state])

  const showMessage = useCallback((text) => {
    setError(null)
    setMessage(text)
  }, [])
  const showError = useCallback((text) => {
    setMessage(null)
    setError(text)
  }, [])

  return { message, error, showMessage, showError }
}

export function Alerts({ message, error }) {
  return (
    <>
      {message && <div className="alert alert-success">{message}</div>}
      {error && <div className="alert alert-danger">{error}</div>}
    </>
  )
}

export function Loading() {
  return <div className="text-secondary py-3">Загрузка…</div>
}

/** One labelled form field with Bootstrap error styling. */
export function Field({ label, name, value, onChange, error, as = 'input', children, className = 'mb-3', ...rest }) {
  const Tag = as
  const control = as === 'select' ? 'form-select' : 'form-control'
  return (
    <div className={className}>
      <label htmlFor={name} className="form-label">{label}</label>
      <Tag
        id={name}
        name={name}
        value={value ?? ''}
        onChange={onChange}
        className={`${control}${error ? ' is-invalid' : ''}`}
        {...rest}
      >
        {children}
      </Tag>
      {error && <div className="invalid-feedback">{error}</div>}
    </div>
  )
}

/** State of a form: values, field errors and a change handler for <Field>. */
export function useForm(initial) {
  const [values, setValues] = useState(initial)
  const [errors, setErrors] = useState({})

  const onChange = useCallback((e) => {
    const { name, value } = e.target
    setValues((v) => ({ ...v, [name]: value }))
    setErrors((errs) => (errs[name] ? { ...errs, [name]: undefined } : errs))
  }, [])

  return { values, setValues, errors, setErrors, onChange }
}

export const dash = (value) => (value == null || value === '' ? '—' : value)

export const percent = (confidence) => Math.round(Number(confidence) * 100) + '%'

export const dateTime = (iso) =>
  new Date(iso).toLocaleString('ru-RU', { dateStyle: 'short', timeStyle: 'short' })
