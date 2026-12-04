import { Link } from 'react-router-dom'

export default function NotFound() {
  return (
    <main className="container py-4">
      <h1 className="h3">Страница не найдена</h1>
      <Link to="/vessels">К списку судов</Link>
    </main>
  )
}
