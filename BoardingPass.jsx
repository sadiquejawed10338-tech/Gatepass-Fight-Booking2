import { Plane } from 'lucide-react'
import { formatDuration, formatLongDate, formatTime, hasDeparted, inr } from '../utils/format.js'

export default function BoardingPass({ booking, onCancel }) {
  const f = booking.flight
  const cancelled = booking.status === 'CANCELLED'
  const canCancel = !cancelled && !hasDeparted(f.departureTime)

  return (
    <article className={`pass ${cancelled ? 'pass-cancelled' : ''}`} aria-label={`Ticket ${booking.pnr}`}>
      <div className="pass-main">
        <div className="pass-route">
          <div className="pass-place">
            <span className="pass-code">{f.origin}</span>
            <span className="pass-city">{f.originCity}</span>
          </div>
          <div className="pass-link" aria-hidden="true">
            <i />
            <Plane size={20} />
            <i />
          </div>
          <div className="pass-place pass-place-end">
            <span className="pass-code">{f.destination}</span>
            <span className="pass-city">{f.destinationCity}</span>
          </div>
        </div>

        <dl className="pass-facts">
          <div><dt>Date</dt><dd>{formatLongDate(f.departureTime)}</dd></div>
          <div><dt>Departs</dt><dd>{formatTime(f.departureTime)}</dd></div>
          <div><dt>Arrives</dt><dd>{formatTime(f.arrivalTime)}</dd></div>
          <div><dt>Duration</dt><dd>{formatDuration(f.durationMinutes)}</dd></div>
          <div><dt>Flight</dt><dd>{f.flightNo}</dd></div>
          <div className="pass-names">
            <dt>{booking.passengerCount > 1 ? `Travellers (${booking.passengerCount})` : 'Traveller'}</dt>
            <dd>{booking.passengerNames.join(', ')}</dd>
          </div>
        </dl>
      </div>

      <div className="pass-stub">
        <div>
          <span className="stub-label">Booking reference</span>
          <span className="pass-pnr">{booking.pnr}</span>
        </div>
        <div>
          <span className={`status status-${booking.status.toLowerCase()}`}>
            {cancelled ? 'Cancelled' : 'Confirmed'}
          </span>
          <span className="stub-total">{inr(booking.totalFare)}</span>
        </div>
        {canCancel && onCancel && (
          <button className="btn btn-outline-danger btn-sm" onClick={() => onCancel(booking)}>
            Cancel ticket
          </button>
        )}
      </div>
    </article>
  )
}
