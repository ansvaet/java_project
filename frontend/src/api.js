// All calls to the backend. The login token is an HttpOnly cookie: JavaScript never sees it,
// the browser attaches it to every /api request by itself.

export class ApiError extends Error {
  constructor(status, message, errors) {
    super(message)
    this.status = status
    // Field errors from the backend: { fieldName: 'message' }
    this.errors = errors ?? {}
  }
}

let onUnauthorized = () => {}

/** Called by AuthProvider: what to do when the session has expired. */
export function setUnauthorizedHandler(handler) {
  onUnauthorized = handler
}

const STATUS_MESSAGES = {
  401: 'Нужно войти в систему',
  403: 'Недостаточно прав',
  404: 'Не найдено',
  413: 'Файл слишком большой',
}

export async function api(path, { method = 'GET', body, form } = {}) {
  const init = { method, credentials: 'include', headers: {} }
  if (body !== undefined) {
    init.headers['Content-Type'] = 'application/json'
    init.body = JSON.stringify(body)
  } else if (form) {
    init.body = form
  }

  let res
  try {
    res = await fetch('/api' + path, init)
  } catch {
    throw new ApiError(0, 'Нет связи с сервером')
  }

  if (!res.ok) {
    if (res.status === 401 && !path.startsWith('/auth/')) {
      onUnauthorized()
    }
    let data = {}
    try {
      data = await res.json()
    } catch {
      // empty or non-JSON body
    }
    const message = data.detail || STATUS_MESSAGES[res.status] || `Ошибка сервера (${res.status})`
    throw new ApiError(res.status, message, data.errors)
  }
  return res.status === 204 ? null : res.json()
}

export const get = (path) => api(path)
export const post = (path, body) => api(path, { method: 'POST', body })
export const put = (path, body) => api(path, { method: 'PUT', body })
export const del = (path) => api(path, { method: 'DELETE' })

export function upload(path, file) {
  const form = new FormData()
  form.append('file', file)
  return api(path, { method: 'POST', form })
}
