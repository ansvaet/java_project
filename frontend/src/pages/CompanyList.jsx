import { Link } from 'react-router-dom'
import { del, get } from '../api.js'
import { useAuth } from '../auth.jsx'
import { Alerts, Loading, dash, useAlerts, useLoad } from '../components/common.jsx'

export default function CompanyList() {
  const { user } = useAuth()
  const alerts = useAlerts()
  const { data: companies, error, loading, reload } = useLoad(() => get('/companies'), [])

  async function handleDelete(company) {
    if (!window.confirm(`Удалить компанию «${company.name}»?`)) return
    try {
      await del(`/companies/${company.id}`)
      alerts.showMessage('Компания удалена')
      reload()
    } catch (err) {
      alerts.showError(err.message)
    }
  }

  return (
    <main className="container py-4">
      <div className="d-flex justify-content-between align-items-center mb-3">
        <h1 className="h3 mb-0">Компании</h1>
        {user.admin && <Link to="/companies/new" className="btn btn-primary">Добавить компанию</Link>}
      </div>

      <Alerts message={alerts.message} error={alerts.error ?? error?.message} />
      {loading && <Loading />}
      {companies?.length === 0 && <div className="alert alert-light border">Компаний пока нет.</div>}

      {companies?.length > 0 && (
        <div className="table-responsive">
          <table className="table table-hover bg-white align-middle">
            <thead>
              <tr>
                <th>Название</th>
                <th>Страна</th>
                <th>Почта</th>
                <th>Телефон</th>
                {user.admin && <th />}
              </tr>
            </thead>
            <tbody>
              {companies.map((c) => (
                <tr key={c.id}>
                  <td>{c.name}</td>
                  <td>{dash(c.country)}</td>
                  <td>{dash(c.email)}</td>
                  <td>{dash(c.phone)}</td>
                  {user.admin && (
                    <td className="text-end text-nowrap">
                      <Link to={`/companies/${c.id}/edit`} className="btn btn-sm btn-outline-primary me-1">Изменить</Link>
                      <button type="button" className="btn btn-sm btn-outline-danger" onClick={() => handleDelete(c)}>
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
