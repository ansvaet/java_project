import { useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { del, get } from '../api.js'
import { useAuth } from '../auth.jsx'
import { Alerts, Loading, dash, useAlerts, useLoad } from '../components/common.jsx'

export default function VesselList() {
  const { user } = useAuth()
  const alerts = useAlerts()
  const { data, error, loading, reload } = useLoad(() => Promise.all([get('/vessels'), get('/types')]), [])
  const [query, setQuery] = useState('')
  const [typeCode, setTypeCode] = useState('')

  const [vessels, types] = data ?? [[], []]
  const shown = useMemo(() => {
    const q = query.trim().toLowerCase()
    return vessels.filter((v) =>
      (!typeCode || v.type.code === typeCode) &&
      (!q || v.name.toLowerCase().includes(q) || v.imo?.includes(q) || v.mmsi?.includes(q)))
  }, [vessels, query, typeCode])

  async function handleDelete(vessel) {
    if (!window.confirm(`Удалить судно «${vessel.name}»?`)) return
    try {
      await del(`/vessels/${vessel.id}`)
      alerts.showMessage('Судно удалено')
      reload()
    } catch (err) {
      alerts.showError(err.message)
    }
  }

  return (
    <main className="container py-4">
      <div className="d-flex justify-content-between align-items-center mb-3">
        <h1 className="h3 mb-0">Суда</h1>
        {user.admin && <Link to="/vessels/new" className="btn btn-primary">Добавить судно</Link>}
      </div>

      <Alerts message={alerts.message} error={alerts.error ?? error?.message} />

      <form className="row g-2 mb-3" onSubmit={(e) => e.preventDefault()} role="search">
        <div className="col-sm-6 col-lg-4">
          <input className="form-control" placeholder="Название, IMO или MMSI" aria-label="Поиск"
                 value={query} onChange={(e) => setQuery(e.target.value)} />
        </div>
        <div className="col-sm-4 col-lg-3">
          <select className="form-select" aria-label="Тип" value={typeCode} onChange={(e) => setTypeCode(e.target.value)}>
            <option value="">Все типы</option>
            {types.map((t) => <option key={t.id} value={t.code}>{t.name}</option>)}
          </select>
        </div>
      </form>

      {loading && <Loading />}
      {!loading && !error && vessels.length === 0 && <div className="alert alert-light border">Судов пока нет.</div>}
      {!loading && vessels.length > 0 && shown.length === 0 && (
        <div className="alert alert-light border">Ничего не найдено.</div>
      )}

      {shown.length > 0 && (
        <div className="table-responsive">
          <table className="table table-hover bg-white align-middle">
            <thead>
              <tr>
                <th>Название</th>
                <th>IMO</th>
                <th>Тип</th>
                <th>Флаг</th>
                <th>Год постройки</th>
                <th>Владелец</th>
                <th>Порт приписки</th>
                <th>Статус</th>
                {user.admin && <th />}
              </tr>
            </thead>
            <tbody>
              {shown.map((v) => (
                <tr key={v.id}>
                  <td><Link to={`/vessels/${v.id}`}>{v.name}</Link></td>
                  <td>{dash(v.imo)}</td>
                  <td>{v.type.name}</td>
                  <td>{dash(v.flag)}</td>
                  <td>{dash(v.buildYear)}</td>
                  <td>{dash(v.owner?.name)}</td>
                  <td>{dash(v.homePort?.name)}</td>
                  <td>{v.statusName}</td>
                  {user.admin && (
                    <td className="text-end text-nowrap">
                      <Link to={`/vessels/${v.id}/edit`} className="btn btn-sm btn-outline-primary me-1">Изменить</Link>
                      <button type="button" className="btn btn-sm btn-outline-danger" onClick={() => handleDelete(v)}>
                        Удалить
                      </button>
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </main>
  )
}
