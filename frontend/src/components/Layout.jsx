import { Link, NavLink, Outlet } from 'react-router-dom'
import { useAuth } from '../auth.jsx'

const LINKS = [
  ['/vessels', 'Суда'],
  ['/companies', 'Компании'],
  ['/ports', 'Порты'],
  ['/identify', 'Поиск по фото'],
]

export default function Layout() {
  const { user, logout } = useAuth()

  return (
    <>
      <nav className="navbar navbar-expand bg-dark" data-bs-theme="dark">
        <div className="container">
          <Link className="navbar-brand" to="/vessels">Реестр судов</Link>
          <ul className="navbar-nav me-auto">
            {LINKS.map(([to, label]) => (
              <li className="nav-item" key={to}>
                <NavLink className="nav-link" to={to}>{label}</NavLink>
              </li>
            ))}
          </ul>
          <div className="d-flex align-items-center gap-3">
            <span className="navbar-text">
              {user.username}
              {user.admin && <span className="badge text-bg-warning ms-1">админ</span>}
            </span>
            <button type="button" className="btn btn-sm btn-outline-light" onClick={logout}>Выйти</button>
          </div>
        </div>
      </nav>
      <Outlet />
    </>
  )
}
