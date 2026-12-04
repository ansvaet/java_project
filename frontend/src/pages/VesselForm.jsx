import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { get, post, put } from '../api.js'
import { Alerts, Field, Loading, useForm, useLoad } from '../components/common.jsx'
import { clean, validateVessel, vesselBody } from '../validation.js'

const EMPTY = {
  name: '', typeId: '', status: 'ACTIVE', ownerId: '', homePortId: '',
  imo: '', mmsi: '', callSign: '', flag: '', buildYear: '', grossTonnage: '', lengthM: '', beamM: '',
}

const str = (value) => (value == null ? '' : String(value))

function toForm(v) {
  return {
    name: v.name, typeId: str(v.type.id), status: v.status,
    ownerId: str(v.owner?.id), homePortId: str(v.homePort?.id),
    imo: str(v.imo), mmsi: str(v.mmsi), callSign: str(v.callSign), flag: str(v.flag),
    buildYear: str(v.buildYear), grossTonnage: str(v.grossTonnage), lengthM: str(v.lengthM), beamM: str(v.beamM),
  }
}

/** Create (/vessels/new, optionally ?imo=...&typeCode=... from search by photo) or edit (/vessels/:id/edit). */
export default function VesselForm() {
  const { id } = useParams()
  const [params] = useSearchParams()
  const navigate = useNavigate()
  const { values, setValues, errors, setErrors, onChange } = useForm(EMPTY)
  const [serverError, setServerError] = useState(null)
  const [sending, setSending] = useState(false)

  const { data, error, loading } = useLoad(() => Promise.all([
    get('/types'), get('/statuses'), get('/companies'), get('/ports'),
    id ? get(`/vessels/${id}`) : Promise.resolve(null),
  ]), [id])

  useEffect(() => {
    if (!data) return
    const [types, , , , vessel] = data
    if (vessel) {
      setValues(toForm(vessel))
    } else {
      const type = types.find((t) => t.code === params.get('typeCode'))
      setValues({ ...EMPTY, imo: params.get('imo') ?? '', typeId: type ? String(type.id) : '' })
    }
  }, [data, params, setValues])

  async function handleSubmit(e) {
    e.preventDefault()
    setServerError(null)
    const cleaned = clean(values)
    const found = validateVessel(cleaned)
    setErrors(found)
    if (Object.keys(found).length > 0) return

    setSending(true)
    try {
      const saved = id ? await put(`/vessels/${id}`, vesselBody(cleaned)) : await post('/vessels', vesselBody(cleaned))
      navigate(`/vessels/${saved.id}`, { state: { message: `Судно «${saved.name}» сохранено` } })
    } catch (err) {
      setErrors(err.errors)
      if (Object.keys(err.errors).length === 0) setServerError(err.message)
      setSending(false)
    }
  }

  if (loading) return <main className="container py-4"><Loading /></main>
  if (error) return <main className="container py-4"><Alerts error={error.message} /></main>

  const [types, statuses, companies, ports] = data
  const field = (name) => ({ name, value: values[name], onChange, error: errors[name] })

  return (
    <main className="container py-4" style={{ maxWidth: 720 }}>
      <h1 className="h3 mb-3">{id ? 'Редактирование судна' : 'Новое судно'}</h1>
      <Alerts error={serverError} />

      <form onSubmit={handleSubmit} className="card card-body" noValidate>
        <Field label="Название *" {...field('name')} />

        <div className="row g-3 mb-3">
          <Field label="Тип *" as="select" className="col-md-6" {...field('typeId')}>
            <option value="">— выберите —</option>
            {types.map((t) => <option key={t.id} value={t.id}>{t.name}</option>)}
          </Field>
          <Field label="Статус *" as="select" className="col-md-6" {...field('status')}>
            {statuses.map((s) => <option key={s.code} value={s.code}>{s.name}</option>)}
          </Field>
        </div>

        <div className="row g-3 mb-3">
          <div className="col-md-6">
            <Field label="Владелец" as="select" className="" {...field('ownerId')}>
              <option value="">— не указан —</option>
              {companies.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
            </Field>
            {companies.length === 0 && (
              <div className="form-text">Компаний нет — <Link to="/companies/new">добавить</Link></div>
            )}
          </div>
          <div className="col-md-6">
            <Field label="Порт приписки" as="select" className="" {...field('homePortId')}>
              <option value="">— не указан —</option>
              {ports.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
            </Field>
            {ports.length === 0 && (
              <div className="form-text">Портов нет — <Link to="/ports/new">добавить</Link></div>
            )}
          </div>
        </div>

        <div className="row g-3 mb-3">
          <Field label="IMO" className="col-md-4" placeholder="9074729" inputMode="numeric" {...field('imo')} />
          <Field label="MMSI" className="col-md-4" inputMode="numeric" {...field('mmsi')} />
          <Field label="Позывной" className="col-md-4" {...field('callSign')} />
        </div>

        <div className="row g-3 mb-3">
          <Field label="Флаг" className="col-md-4" placeholder="RU" {...field('flag')} />
          <Field label="Год постройки" className="col-md-4" inputMode="numeric" {...field('buildYear')} />
          <Field label="Валовая вместимость" className="col-md-4" inputMode="numeric" {...field('grossTonnage')} />
        </div>

        <div className="row g-3 mb-4">
          <Field label="Длина, м" className="col-md-6" inputMode="decimal" placeholder="182.50" {...field('lengthM')} />
          <Field label="Ширина, м" className="col-md-6" inputMode="decimal" {...field('beamM')} />
        </div>

        <div className="d-flex gap-2">
          <button type="submit" className="btn btn-primary" disabled={sending}>Сохранить</button>
          <Link to={id ? `/vessels/${id}` : '/vessels'} className="btn btn-outline-secondary">Отмена</Link>
        </div>
      </form>
    </main>
  )
}
