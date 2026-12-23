// Times arrive from the API as local airport time without a zone ("2026-12-25T08:30:00"),
// so they are shown exactly as written: no timezone conversion.

const pad = (n) => String(n).padStart(2, '0')

export const formatTime = (iso) => iso.slice(11, 16)

export function formatDate(iso, withWeekday = true) {
  const [y, m, d] = iso.slice(0, 10).split('-').map(Number)
  return new Date(y, m - 1, d).toLocaleDateString('en-IN', {
    weekday: withWeekday ? 'short' : undefined,
    day: 'numeric',
    month: 'short',
  })
}

export function formatLongDate(iso) {
  const [y, m, d] = iso.slice(0, 10).split('-').map(Number)
  return new Date(y, m - 1, d).toLocaleDateString('en-IN', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
    year: 'numeric',
  })
}

export const formatDuration = (minutes) => `${Math.floor(minutes / 60)}h ${pad(minutes % 60)}m`

const inrFormat = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 })
export const inr = (n) => inrFormat.format(n)

export const toISODate = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
export const todayISO = () => toISODate(new Date())

export function addDays(iso, n) {
  const [y, m, d] = iso.split('-').map(Number)
  return toISODate(new Date(y, m - 1, d + n))
}

export const hasDeparted = (iso) => new Date(iso) <= new Date()
