import { useRef, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { del, get, post, upload } from '../api.js'
import { useAuth } from '../auth.jsx'
import { Alerts, Loading, dash, dateTime, percent, useAlerts, useLoad } from '../components/common.jsx'

export default function VesselView() {
  const { id } = useParams()
  const { user } = useAuth()
  const alerts = useAlerts()
  const { data, error, loading, reload } = useLoad(
    () => Promise.all([get(`/vessels/${id}`), get(`/vessels/${id}/photos`)]), [id])

  if (loading) return <main className="container py-4"><Loading /></main>
  if (error) return <main className="container py-4"><Alerts error={error.message} /></main>

  const [vessel, photos] = data

  /** Runs a change, then shows its message and reloads the page data. */
  async function act(action, message) {
    try {
      const result = await action()
      alerts.showMessage(typeof message === 'function' ? message(result) : message)
      reload()
    } catch (err) {
      alerts.showError(err.message)
    }
  }

  return (
    <main className="container py-4">
      <div className="d-flex justify-content-between align-items-center mb-3 gap-2 flex-wrap">
        <div>
          <Link to="/vessels" className="small text-decoration-none">← Все суда</Link>
          <h1 className="h3 mb-0">{vessel.name}</h1>
        </div>
        {user.admin && <Link to={`/vessels/${id}/edit`} className="btn btn-outline-primary">Изменить</Link>}
      </div>

      <Alerts message={alerts.message} error={alerts.error} />

      <div className="card card-body mb-4">
        <dl className="row mb-0">
          <dt className="col-sm-3">Тип</dt>
          <dd className="col-sm-9">{vessel.type.name}</dd>
          <dt className="col-sm-3">Статус</dt>
          <dd className="col-sm-9">{vessel.statusName}</dd>
          <dt className="col-sm-3">IMO / MMSI</dt>
          <dd className="col-sm-9">{dash(vessel.imo)} / {dash(vessel.mmsi)}</dd>
          <dt className="col-sm-3">Позывной, флаг</dt>
          <dd className="col-sm-9">{dash(vessel.callSign)}, {dash(vessel.flag)}</dd>
          <dt className="col-sm-3">Год постройки</dt>
          <dd className="col-sm-9">{dash(vessel.buildYear)}</dd>
          <dt className="col-sm-3">Длина × ширина, м</dt>
          <dd className="col-sm-9">{dash(vessel.lengthM)} × {dash(vessel.beamM)}</dd>
          <dt className="col-sm-3">Валовая вместимость</dt>
          <dd className="col-sm-9">{dash(vessel.grossTonnage)}</dd>
          <dt className="col-sm-3">Владелец</dt>
          <dd className="col-sm-9">{dash(vessel.owner?.name)}</dd>
          <dt className="col-sm-3">Порт приписки</dt>
          <dd className="col-sm-9 mb-0">{dash(vessel.homePort?.name)}</dd>
        </dl>
      </div>

      <h2 className="h5 mb-3">Фотографии</h2>

      {user.admin && (
        <UploadForm
          onUpload={(file) => act(() => upload(`/vessels/${id}/photos`, file), uploadMessage)}
        />
      )}

      {photos.length === 0 && <div className="alert alert-light border">Фотографий пока нет.</div>}

      <div className="row row-cols-1 row-cols-sm-2 row-cols-lg-3 g-3">
        {photos.map((p) => (
          <div className="col" key={p.id}>
            <PhotoCard
              photo={p}
              vessel={vessel}
              admin={user.admin}
              onApplyType={() => act(() => post(`/vessels/${id}/photos/${p.id}/apply-type`),
                (v) => `Тип судна изменён на «${v.type.name}»`)}
              onApplyImo={() => act(() => post(`/vessels/${id}/photos/${p.id}/apply-imo`),
                (v) => `Номер IMO ${v.imo} записан в реестр`)}
              onDelete={() => window.confirm('Удалить фото?') &&
                act(() => del(`/vessels/${id}/photos/${p.id}`), 'Фото удалено')}
            />
          </div>
        ))}
      </div>
    </main>
  )
}

function uploadMessage(photo) {
  let text = photo.predictedTypeCode
    ? `Фото загружено. Модель считает: ${photo.predictedTypeName} (${percent(photo.predictedConfidence)})`
    : 'Фото загружено. ML-сервис недоступен, тип не определён'
  if (photo.detectedImo) text += `. На фото найден IMO ${photo.detectedImo}`
  return text
}

function UploadForm({ onUpload }) {
  const input = useRef(null)
  const [file, setFile] = useState(null)
  const [sending, setSending] = useState(false)

  async function handleSubmit(e) {
    e.preventDefault()
    if (!file) return
    setSending(true)
    await onUpload(file)
    setSending(false)
    setFile(null)
    input.current.value = ''
  }

  return (
    <form onSubmit={handleSubmit} className="card card-body mb-3">
      <label htmlFor="file" className="form-label">Загрузить фото — модель определит тип судна и прочитает IMO</label>
      <div className="d-flex gap-2 flex-wrap">
        <input id="file" ref={input} type="file" className="form-control" style={{ maxWidth: 420 }}
               accept="image/jpeg,image/png,image/webp" onChange={(e) => setFile(e.target.files[0] ?? null)} />
        <button type="submit" className="btn btn-primary" disabled={!file || sending}>
          {sending ? 'Распознаём…' : 'Загрузить'}
        </button>
      </div>
      <div className="form-text">JPEG, PNG или WebP, до 10 МБ</div>
    </form>
  )
}

function PhotoCard({ photo: p, vessel, admin, onApplyType, onApplyImo, onDelete }) {
  const imoOwnedByOther = p.imoOwner && p.imoOwner.id !== vessel.id
  const canApplyType = p.predictedTypeCode && p.predictedTypeCode !== vessel.type.code
  const canApplyImo = p.detectedImo && !vessel.imo && !p.imoOwner

  return (
    <div className="card h-100">
      <img src={p.url} alt={p.originalName ?? 'Фото судна'} className="card-img-top"
           style={{ objectFit: 'cover', height: 200 }} />
      <div className="card-body">
        {p.predictedTypeCode ? (
          <div>
            <span className="text-secondary small">Модель: </span>
            <strong>{p.predictedTypeName}</strong>{' '}
            <span className="badge text-bg-light border">{percent(p.predictedConfidence)}</span>
            {p.predictedTypeCode === vessel.type.code && (
              <div className="small text-success">совпадает с типом в реестре</div>
            )}
          </div>
        ) : (
          <div className="small text-secondary">Тип не определён: ML-сервис был недоступен</div>
        )}

        {p.detectedImo && (
          <div className="small mt-2">
            <span className="text-secondary">IMO на фото: </span>
            <strong>{p.detectedImo}</strong>
            {p.detectedImo === vessel.imo && <div className="text-success">совпадает с реестром</div>}
            {vessel.imo && p.detectedImo !== vessel.imo && (
              <div className="text-danger">в реестре другой номер: {vessel.imo}</div>
            )}
            {imoOwnedByOther && (
              <div>это номер судна <Link to={`/vessels/${p.imoOwner.id}`}>{p.imoOwner.name}</Link></div>
            )}
          </div>
        )}
        <div className="small text-secondary mt-1">{dateTime(p.uploadedAt)}</div>
      </div>

      {admin && (
        <div className="card-footer d-flex gap-2 flex-wrap">
          {canApplyType && <button type="button" className="btn btn-sm btn-success" onClick={onApplyType}>Применить тип</button>}
          {canApplyImo && <button type="button" className="btn btn-sm btn-success" onClick={onApplyImo}>Записать IMO</button>}
          <button type="button" className="btn btn-sm btn-outline-danger" onClick={onDelete}>Удалить</button>
        </div>
      )}
    </div>
  )
}
