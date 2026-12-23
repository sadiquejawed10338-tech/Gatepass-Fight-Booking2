// The one place that talks to the backend. Pages never call fetch() directly.
const BASE = import.meta.env.VITE_API_URL || 'http://localhost:8080/api'
const TOKEN_KEY = 'gatepass.token'

export const tokenStore = {
  get: () => localStorage.getItem(TOKEN_KEY),
  set: (t) => localStorage.setItem(TOKEN_KEY, t),
  clear: () => localStorage.removeItem(TOKEN_KEY),
}

export class ApiError extends Error {
  constructor(status, message, fieldErrors) {
    super(message)
    this.status = status
    this.fieldErrors = fieldErrors || {}
  }
}

async function request(path, { method = 'GET', body, auth = true } = {}) {
  const headers = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  const token = tokenStore.get()
  if (auth && token) headers.Authorization = `Bearer ${token}`

  let res
  try {
    res = await fetch(`${BASE}${path}`, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    })
  } catch {
    throw new ApiError(0, 'Cannot reach the server. Check that the backend is running.')
  }

  const data = await res.json().catch(() => null)
  if (!res.ok) {
    // An expired or invalid token on a protected call signs the user out everywhere in the app.
    if (res.status === 401 && auth && token) window.dispatchEvent(new Event('gatepass:unauthorized'))
    throw new ApiError(res.status, data?.message || 'Something went wrong. Please try again.', data?.fieldErrors)
  }
  return data
}

const qs = (params) => new URLSearchParams(params).toString()

export const api = {
  register: (body) => request('/auth/register', { method: 'POST', body, auth: false }),
  login: (body) => request('/auth/login', { method: 'POST', body, auth: false }),
  me: () => request('/auth/me'),

  airports: () => request('/flights/airports', { auth: false }),
  upcoming: (limit = 8) => request(`/flights/upcoming?limit=${limit}`, { auth: false }),
  search: (params) => request(`/flights/search?${qs(params)}`, { auth: false }),
  flight: (id) => request(`/flights/${id}`, { auth: false }),

  book: (body) => request('/bookings', { method: 'POST', body }),
  myBookings: () => request('/bookings'),
  booking: (id) => request(`/bookings/${id}`),
  cancel: (id) => request(`/bookings/${id}`, { method: 'DELETE' }),

  chat: (body) => request('/chat', { method: 'POST', body }),
}
