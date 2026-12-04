import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { upload } from '../api.js'
import { useAuth } from '../auth.jsx'
import { Alerts, percent } from '../components/common.jsx'

export default function Identify() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const [file, setFile] = useState(null)
  const [result, setResult] = useState(null)
  const [error, setError] = useState(null)
  const [sending, setSending] = useState(false)

  async function handleSubmit(e) {
    e.preventDefault()
    if (!file) return
    setError(null)
    setResult(null)
    setSending(true)
    try {
      const r = await upload('/identify', file)
      if (r.vessel) {
        navigate(`/vessels/${r.vessel.id}`, { state: { message: `Судно найдено по номеру IMO ${r.imo}` } })
        return
      }
      setResult(r)
    } catch (err) {
      setError(err.message)
    }
    setSending(false)
  }

  const newVesselLink = result && `/vessels/new?${new URLSearchParams({
    imo: result.imo ?? '', typeCode: result.typeCode ?? '',
  })}`

  return (
    <main className="container py-4" style={{ maxWidth: 720 }}>
      <h1 className="h3 mb-2">Найти судно по фото</h1>
      <p className="text-secondary">
        Модель прочитает номер IMO на борту и найдёт судно в реестре.
        Если номер не виден, подскажет хотя бы тип судна.
      </p>

      <Alerts error={error} />

      <form onSubmit={handleSubmit} className="card card-body mb-4">
        <label htmlFor="file" className="form-label">Фото судна</label>
        <div className="d-flex gap-2 flex-wrap">
          <input id="file" type="file" className="form-control" style={{ maxWidth: 420 }}
                 accept="image/jpeg,image/png,image/webp" onChange={(e) => setFile(e.target.files[0] ?? null)} />
          <button type="submit" className="btn btn-primary" disabled={!file || sending}>
            {sending ? 'Распознаём…' : 'Найти'}
          </button>
        </div>
        <div className="form-text">JPEG, PNG или WebP, до 10 МБ. Фото не сохраняется.</div>
      </form>

      {result && (
        <div className="card card-body">
          {!result.mlAvailable ? (
            <div className="alert alert-warning mb-0">
              ML-сервис недоступен, распознать фото не получилось. Попробуйте позже.
            </div>
          ) : (
            <>
              {result.imo ? (
                <div className="mb-3">
                  <div>Найден номер <strong>IMO {result.imo}</strong>.</div>
                  <div className="text-secondary">Судна с таким номером в реестре нет.</div>
                  {user.admin && <Link className="btn btn-sm btn-primary mt-2" to={newVesselLink}>Добавить судно</Link>}
                </div>
              ) : (
                <div className="mb-3">Номер IMO на фото не найден: он не виден или слишком мелкий.</div>
              )}

              {result.typeCode && (
                <div>
                  <span className="text-secondary">Тип по виду судна: </span>
                  <strong>{result.typeName}</strong>{' '}
                  <span className="badge text-bg-light border">{percent(result.confidence)}</span>
                  {!result.imo && <div className="mt-2"><Link to="/vessels">Посмотреть суда в реестре</Link></div>}
                </div>
              )}
            </>
          )}
        </div>
      )}
    </main>
  )
}
