const TOKEN_KEY = 'estore_token'
const GUEST_KEY = 'estore_guest_key'

export function getToken() {
  return localStorage.getItem(TOKEN_KEY)
}

export function setToken(token) {
  if (token) localStorage.setItem(TOKEN_KEY, token)
  else localStorage.removeItem(TOKEN_KEY)
}

export function getGuestKey() {
  return localStorage.getItem(GUEST_KEY)
}

export function setGuestKey(key) {
  if (key) localStorage.setItem(GUEST_KEY, key)
}

async function request(path, options = {}) {
  const headers = {
    'Content-Type': 'application/json',
    ...(options.headers || {}),
  }

  const token = getToken()
  if (token) headers.Authorization = `Bearer ${token}`

  const guestKey = getGuestKey()
  if (guestKey) headers['X-Guest-Key'] = guestKey

  const res = await fetch(path, { ...options, headers })
  const exposedGuest = res.headers.get('X-Guest-Key')
  if (exposedGuest) setGuestKey(exposedGuest)

  if (res.status === 204) return null

  const text = await res.text()
  let data = null
  if (text) {
    try {
      data = JSON.parse(text)
    } catch {
      data = { message: text }
    }
  }

  if (!res.ok) {
    const message = data?.message || res.statusText || 'Request failed'
    const error = new Error(message)
    error.status = res.status
    error.data = data
    throw error
  }
  return data
}

export const api = {
  get: (path) => request(path),
  post: (path, body) => request(path, { method: 'POST', body: JSON.stringify(body) }),
  put: (path, body) => request(path, { method: 'PUT', body: JSON.stringify(body) }),
  del: (path) => request(path, { method: 'DELETE' }),
}
