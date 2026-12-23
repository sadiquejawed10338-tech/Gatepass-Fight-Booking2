import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { ArrowLeftRight, Minus, Plus } from 'lucide-react'
import { api } from '../api/client.js'
import Loading from '../components/Loading.jsx'
import { addDays, formatDate, formatTime, inr, todayISO } from '../utils/format.js'

export default function Home() {
  const navigate = useNavigate()
  const [airports, setAirports] = useState([])
  const [form, setForm] = useState({ from: 'DEL', to: 'BOM', date: addDays(todayISO(), 1), passengers: 1 })
  const [error, setError] = useState('')
  const [board, setBoard] = useState({ loading: true, flights: [], error: '' })

  useEffect(() => {
    api.airports().then(setAirports).catch(() => {})
    api
      .upcoming(8)
      .then((flights) => setBoard({ loading: false, flights, error: '' }))
      .catch((e) => setBoard({ loading: false, flights: [], error: e.message }))
  }, [])

  const set = (patch) => setForm((f) => ({ ...f, ...patch }))
  const swap = () => set({ from: form.to, to: form.from })

  const goSearch = (params) => navigate(`/search?${new URLSearchParams(params)}`)

  const submit = (e) => {
    e.preventDefault()
    if (form.from === form.to) return setError('Departure and arrival airports must be different.')
    if (form.date < todayISO()) return setError('Choose today or a later date.')
    setError('')
    goSearch(form)
  }

  return (
    <div className="page">
      <section className="hero">
        <h1>Where are you flying?</h1>
        <p className="hero-sub">Pick a route and date. Seats are held the moment you book.</p>

        <form className="searchbar" onSubmit={submit} noValidate>
          <div className="field">
            <label htmlFor="from">From</label>
            <select id="from" value={form.from} onChange={(e) => set({ from: e.target.value })}>
              {airports.map((a) => (
                <option key={a.code} value={a.code}>{a.city} ({a.code})</option>
              ))}
            </select>
          </div>

          <button type="button" className="swap" onClick={swap} aria-label="Swap departure and arrival">
            <ArrowLeftRight size={18} />
          </button>

          <div className="field">
            <label htmlFor="to">To</label>
            <select id="to" value={form.to} onChange={(e) => set({ to: e.target.value })}>
              {airports.map((a) => (
                <option key={a.code} value={a.code}>{a.city} ({a.code})</option>
              ))}
            </select>
          </div>

          <div className="field">
            <label htmlFor="date">Date</label>
            <input id="date" type="date" min={todayISO()} value={form.date} onChange={(e) => set({ date: e.target.value })} />
          </div>

          <div className="field">
            <span className="label" id="pax-label">Travellers</span>
            <div className="stepper" role="group" aria-labelledby="pax-label">
              <button type="button" onClick={() => set({ passengers: Math.max(1, form.passengers - 1) })} aria-label="Fewer travellers" disabled={form.passengers <= 1}>
                <Minus size={16} />
              </button>
              <output aria-live="polite">{form.passengers}</output>
              <button type="button" onClick={() => set({ passengers: Math.min(9, form.passengers + 1) })} aria-label="More travellers" disabled={form.passengers >= 9}>
                <Plus size={16} />
              </button>
            </div>
          </div>

          <button type="submit" className="btn btn-primary btn-lg searchbar-go">Search flights</button>
        </form>
        {error && <p className="form-error" role="alert">{error}</p>}
      </section>

      <section className="board" aria-labelledby="board-title">
        <div className="board-head">
          <h2 id="board-title">Departing soon</h2>
          <p>Live from the flight database. Choose a row to see that route.</p>
        </div>

        {board.loading && <Loading label="Loading departures" />}
        {board.error && <p className="board-error">{board.error}</p>}

        {!board.loading && !board.error && (
          <div className="board-scroll">
            <table className="board-table">
              <thead>
                <tr>
                  <th scope="col">Time</th>
                  <th scope="col">Flight</th>
                  <th scope="col">Route</th>
                  <th scope="col">Date</th>
                  <th scope="col" className="num">Fare</th>
                  <th scope="col"><span className="sr-only">Action</span></th>
                </tr>
              </thead>
              <tbody>
                {board.flights.map((f) => (
                  <tr key={f.id}>
                    <td className="board-time">{formatTime(f.departureTime)}</td>
                    <td>{f.flightNo}</td>
                    <td>{f.originCity} to {f.destinationCity}</td>
                    <td>{formatDate(f.departureTime)}</td>
                    <td className="num">{inr(f.fare)}</td>
                    <td className="board-action">
                      <button
                        className="board-btn"
                        onClick={() => goSearch({ from: f.origin, to: f.destination, date: f.departureTime.slice(0, 10), passengers: 1 })}
                      >
                        See flights
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  )
}
