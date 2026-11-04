const SESSION_KEY = 'daylive_admin_session'
const USE_MOCK = import.meta.env.VITE_USE_MOCK !== 'false'
export const API_BASE = import.meta.env.VITE_API_BASE || '/admin-api'

export const session = {
  read() {
    try {
      return JSON.parse(localStorage.getItem(SESSION_KEY) || 'null')
    } catch {
      return null
    }
  },
  write(data) {
    localStorage.setItem(SESSION_KEY, JSON.stringify(data))
  },
  clear() {
    localStorage.removeItem(SESSION_KEY)
  },
  token() {
    return this.read()?.accessToken || ''
  }
}

export function httpError(code, message) {
  const err = new Error(message)
  err.code = code
  return err
}

export async function request(path, { method = 'GET', body, query } = {}) {
  const url = new URL(API_BASE + path, window.location.origin)
  if (query) {
    Object.entries(query).forEach(([k, v]) => {
      if (v !== '' && v !== null && v !== undefined) url.searchParams.set(k, v)
    })
  }
  const headers = { 'Content-Type': 'application/json' }
  const token = session.token()
  if (token) headers.Authorization = `Bearer ${token}`

  const res = await fetch(url.toString().replace(window.location.origin, ''), {
    method,
    headers,
    body: body ? JSON.stringify(body) : undefined
  })
  if (res.status === 401) {
    session.clear()
    throw httpError(40001, '登录态已失效，请重新登录')
  }
  const payload = await res.json().catch(() => null)
  if (!res.ok || (payload && payload.code !== 0)) {
    throw httpError(payload?.code ?? res.status, payload?.message || '请求失败')
  }
  return payload?.data ?? payload
}

export { USE_MOCK }
