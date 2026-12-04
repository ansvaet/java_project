import { Link } from 'react-router-dom'
import { del, get } from '../api.js'
import { useAuth } from '../auth.jsx'
import { Alerts, Loading, dash, useAlerts, useLoad } from '../components/common.jsx'

export default function PortList() {
  const { user } = useAuth()
  const alerts = useAlerts()
  const { data: ports, error, loading, reload } = useLoad(() => get('/ports'), [])

  async function handleDelete(port) {
    if (!window.confirm(`Удалить порт «${port.name}»?`)) return
    try {
      await del(`/ports/${port.id}`)
      alerts.showMessage('Порт удалён')
      reload()
    } catch (err) {
      alerts.showError(err.message)
    }
  }

  return (
    <main className="container py-4">
      <div className="d-flex justify-content-between align-items-center mb-3">
        <h1 className="h3 mb-0">Порты</h1>
        {user.admin && <Link to="/ports/new" className="btn btn-primary">Добавить порт</Link>}
      </div>

      <Alerts message={alerts.message} error={alerts.error ?? error?.message} />
      {loading && <Loading />}
      {ports?.length === 0 && <div className="alert alert-light border">Портов пока нет.</div>}

      {ports?.length > 0 && (
        <div className="table-responsive">
          <table className="table table-hover bg-white align-middle">
            <thead>
              <tr>
                <th>Название</th>
                <th>Страна</th>
                <th>UN/LOCODE</th>
                {user.admin && <th />}
              </tr>
            </thead>
            <tbody>
              {ports.map((p) => (
                <tr key={p.id}>
                  <td>{p.name}</td>
                  <td>{p.country}</td>
                  <td>{dash(p.unlocode)}</td>
                  {user.admin && (
                    <td className="text-end text-nowrap">
                      <Link to={`/ports/${p.id}/edit`} className="btn btn-sm btn-outline-primary me-1">Изменить</Link>
                      <button type="button" className="btn btn-sm btn-outline-danger" onClick={() => handleDelete(p)}>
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
