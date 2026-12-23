import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { api } from '../api/client.js'
import EmptyState from '../components/EmptyState.jsx'
import Loading from '../components/Loading.jsx'
import { useToast } from '../context/ToastContext.jsx'
import { formatDuration, formatLongDate, formatTime, hasDeparted, inr } from '../utils/format.js'

const NAME_RE = /^[\p{L} .'-]+$/u

export default function Book() {
  const { flightId } = useParams()
  const [params] = useSearchParams()
  const navigate = useNavigate()
  const notify = useToast()
  const count = Math.min(9, Math.max(1, Number(params.get('passengers')) || 1))

  const [flight, setFlight] = useState(null)
  const [loadError, setLoadError] = useState('')
  const [names, setNames] = useState(Array(count).fill(''))
  const [errors, setErrors] = useState([])
  const [submitError, setSubmitError] = useState('')
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    api.flight(flightId).then(setFlight).catch((e) => setLoadError(e.message))
  }, [flightId])

  if (loadError) return <div className="page"><EmptyState title="Flight not found" action={<Link to="/" className="btn btn-primary">Back to search</Link>}>{loadError}</EmptyState></div>
  if (!flight) return <div className="page"><Loading label="Loading flight" /></div>

  const departed = hasDeparted(flight.departureTime)
  const total = Number(flight.fare) * count

  const validate = () =>
    names.map((n) => {
      const v = n.trim()
      if (v.length < 2) return 'Enter the full name (at least 2 letters).'
      if (v.length > 60) return 'Name is too long (60 characters max).'
      if (!NAME_RE.test(v)) return 'Use letters, spaces, . \' and - only.'
      return ''
    })

  const submit = async (e) => {
    e.preventDefault()
    setSubmitError('')
    const found = validate()
    setErrors(found)
    if (found.some(Boolean)) return
    setBusy(true)
    try {
      const booking = await api.book({ flightId: flight.id, passengerNames: names.map((n) => n.trim()) })
      notify(`Booked. Your reference is ${booking.pnr}.`)
      navigate(`/confirmation/${booking.id}`, { replace: true })
    } catch (err) {
      setSubmitError(err.message)
      // refresh seat count so the page reflects reality after "only N seats left"
      api.flight(flightId).then(setFlight).catch(() => {})
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="page page-narrow">
      <h1>Confirm your booking</h1>

      <section className="summary" aria-label="Flight summary">
        <div className="summary-route">
          <div>
            <strong>{formatTime(flight.departureTime)}</strong>
            <span>{flight.originCity} ({flight.origin})</span>
          </div>
          <div className="summary-mid">{formatDuration(flight.durationMinutes)}</div>
          <div>
            <strong>{formatTime(flight.arrivalTime)}</strong>
            <span>{flight.destinationCity} ({flight.destination})</span>
          </div>
        </div>
        <p className="summary-meta">
          {formatLongDate(flight.departureTime)}. {flight.airline}, flight {flight.flightNo}. {flight.seatsAvailable} seats left.
        </p>
      </section>

      <form onSubmit={submit} noValidate className="passenger-form">
        <h2>{count === 1 ? 'Traveller' : 'Travellers'}</h2>
        {names.map((n, i) => (
          <div className="field field-block" key={i}>
            <label htmlFor={`pax-${i}`}>Full name of traveller {i + 1}</label>
            <input
              id={`pax-${i}`}
              type="text"
              autoComplete="name"
              maxLength={60}
              value={n}
              aria-invalid={Boolean(errors[i])}
              aria-describedby={errors[i] ? `pax-err-${i}` : undefined}
              onChange={(e) => setNames((arr) => arr.map((x, j) => (j === i ? e.target.value : x)))}
            />
            {errors[i] && <span id={`pax-err-${i}`} className="field-error">{errors[i]}</span>}
          </div>
        ))}

        <div className="fare">
          <div className="fare-line"><span>{inr(flight.fare)} x {count}</span><span>{inr(total)}</span></div>
          <div className="fare-total"><span>Total to pay</span><strong>{inr(total)}</strong></div>
          <p className="fare-note">The final fare is calculated on the server when you confirm.</p>
        </div>

        {submitError && <p className="form-error" role="alert">{submitError}</p>}
        {departed && <p className="form-error" role="alert">This flight has already departed.</p>}

        <div className="form-actions">
          <Link to={-1} onClick={(e) => { e.preventDefault(); navigate(-1) }} className="btn btn-ghost">Back</Link>
          <button className="btn btn-primary btn-lg" disabled={busy || departed}>
            {busy ? 'Booking…' : `Confirm and book ${count === 1 ? 'seat' : 'seats'}`}
          </button>
        </div>
      </form>
    </div>
  )
}
