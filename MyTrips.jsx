import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/client.js'
import BoardingPass from '../components/BoardingPass.jsx'
import ConfirmDialog from '../components/ConfirmDialog.jsx'
import EmptyState from '../components/EmptyState.jsx'
import Loading from '../components/Loading.jsx'
import { useToast } from '../context/ToastContext.jsx'
import { formatDate, formatTime } from '../utils/format.js'

export default function MyTrips() {
  const notify = useToast()
  const [state, setState] = useState({ loading: true, bookings: [], error: '' })
  const [toCancel, setToCancel] = useState(null)
  const [busy, setBusy] = useState(false)

  const load = useCallback(() => {
    api
      .myBookings()
      .then((bookings) => setState({ loading: false, bookings, error: '' }))
      .catch((e) => setState({ loading: false, bookings: [], error: e.message }))
  }, [])

  useEffect(load, [load])

  const confirmCancel = async () => {
    setBusy(true)
    try {
      const updated = await api.cancel(toCancel.id)
      setState((s) => ({ ...s, bookings: s.bookings.map((b) => (b.id === updated.id ? updated : b)) }))
      notify(`Ticket ${updated.pnr} cancelled. Seats released.`)
      setToCancel(null)
    } catch (e) {
      notify(e.message, 'error')
      setToCancel(null)
      load()
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="page page-narrow">
      <h1>My trips</h1>
      {state.loading && <Loading label="Loading your tickets" />}
      {state.error && <p className="form-error" role="alert">{state.error}</p>}

      {!state.loading && !state.error && state.bookings.length === 0 && (
        <EmptyState title="No trips yet" action={<Link to="/" className="btn btn-primary">Search flights</Link>}>
          Tickets you book will appear here.
        </EmptyState>
      )}

      <div className="pass-list">
        {state.bookings.map((b) => (
          <BoardingPass key={b.id} booking={b} onCancel={setToCancel} />
        ))}
      </div>

      {toCancel && (
        <ConfirmDialog
          title={`Cancel ticket ${toCancel.pnr}?`}
          confirmLabel="Cancel ticket"
          busy={busy}
          onConfirm={confirmCancel}
          onClose={() => setToCancel(null)}
        >
          <p>
            {toCancel.flight.originCity} to {toCancel.flight.destinationCity} on {formatDate(toCancel.flight.departureTime)} at{' '}
            {formatTime(toCancel.flight.departureTime)}. The {toCancel.passengerCount === 1 ? 'seat is' : 'seats are'} released
            straight away and this cannot be undone.
          </p>
        </ConfirmDialog>
      )}
    </div>
  )
}
