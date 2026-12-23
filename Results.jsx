import { useEffect, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { ChevronLeft, ChevronRight } from 'lucide-react'
import { api } from '../api/client.js'
import { useAuth } from '../context/AuthContext.jsx'
import EmptyState from '../components/EmptyState.jsx'
import FlightRow from '../components/FlightRow.jsx'
import Loading from '../components/Loading.jsx'
import { addDays, formatLongDate, todayISO } from '../utils/format.js'

export default function Results() {
  const [params] = useSearchParams()
  const navigate = useNavigate()
  const { user } = useAuth()
  const [state, setState] = useState({ loading: true, flights: [], error: '' })

  const from = params.get('from') || ''
  const to = params.get('to') || ''
  const date = params.get('date') || ''
  const passengers = Math.min(9, Math.max(1, Number(params.get('passengers')) || 1))

  useEffect(() => {
    let ignore = false
    setState({ loading: true, flights: [], error: '' })
    api
      .search({ from, to, date, passengers })
      .then((flights) => !ignore && setState({ loading: false, flights, error: '' }))
      .catch((e) => !ignore && setState({ loading: false, flights: [], error: e.message }))
    return () => {
      ignore = true
    }
  }, [from, to, date, passengers])

  const goDate = (d) => navigate(`/search?${new URLSearchParams({ from, to, date: d, passengers })}`)

  const select = (flight) => {
    const target = `/book/${flight.id}?passengers=${passengers}`
    if (!user) return navigate('/login', { state: { from: { pathname: `/book/${flight.id}`, search: `?passengers=${passengers}` } } })
    navigate(target)
  }

  const cheapest = state.flights.length ? Math.min(...state.flights.map((f) => Number(f.fare))) : null

  return (
    <div className="page">
      <div className="results-head">
        <div>
          <h1 className="results-route">{from.toUpperCase()} to {to.toUpperCase()}</h1>
          <p className="results-sub">
            {date && formatLongDate(date)}, {passengers} {passengers === 1 ? 'traveller' : 'travellers'}
          </p>
        </div>
        <div className="daynav" role="group" aria-label="Change date">
          <button className="btn btn-light btn-sm" disabled={date <= todayISO()} onClick={() => goDate(addDays(date, -1))}>
            <ChevronLeft size={16} /> Previous day
          </button>
          <button className="btn btn-light btn-sm" onClick={() => goDate(addDays(date, 1))}>
            Next day <ChevronRight size={16} />
          </button>
          <Link to="/" className="btn btn-ghost btn-sm">Change search</Link>
        </div>
      </div>

      {state.loading && <Loading label="Finding flights" />}

      {state.error && (
        <EmptyState title="We couldn't search flights" action={<Link to="/" className="btn btn-primary">Back to search</Link>}>
          {state.error}
        </EmptyState>
      )}

      {!state.loading && !state.error && state.flights.length === 0 && (
        <EmptyState
          title="No flights match"
          action={<button className="btn btn-primary" onClick={() => goDate(addDays(date, 1))}>Try the next day</button>}
        >
          There are no flights with {passengers} free {passengers === 1 ? 'seat' : 'seats'} on this route and date.
        </EmptyState>
      )}

      {!state.loading && state.flights.length > 0 && (
        <>
          <p className="results-count" aria-live="polite">
            {state.flights.length} {state.flights.length === 1 ? 'flight' : 'flights'}, fares from {new Intl.NumberFormat('en-IN').format(cheapest)} INR
          </p>
          <ul className="flight-list">
            {state.flights.map((f) => (
              <FlightRow key={f.id} flight={f} passengers={passengers} onSelect={select} />
            ))}
          </ul>
        </>
      )}
    </div>
  )
}
