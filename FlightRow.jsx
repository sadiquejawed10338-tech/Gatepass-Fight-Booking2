import { Plane } from 'lucide-react'
import { formatDuration, formatTime, inr } from '../utils/format.js'

export default function FlightRow({ flight, passengers, onSelect }) {
  const low = flight.seatsAvailable <= 6
  return (
    <li className="flight-row">
      <div className="fr-times">
        <div className="fr-time">
          <strong>{formatTime(flight.departureTime)}</strong>
          <span>{flight.origin}</span>
        </div>
        <div className="fr-line" aria-hidden="true">
          <span>{formatDuration(flight.durationMinutes)}</span>
          <i />
          <Plane size={14} />
        </div>
        <div className="fr-time">
          <strong>{formatTime(flight.arrivalTime)}</strong>
          <span>{flight.destination}</span>
        </div>
      </div>

      <div className="fr-meta">
        <span className="fr-flightno">{flight.flightNo}</span>
        <span>{flight.airline}</span>
        <span className={low ? 'seats seats-low' : 'seats'}>
          {low ? `Only ${flight.seatsAvailable} seats left` : `${flight.seatsAvailable} seats available`}
        </span>
      </div>

      <div className="fr-price">
        <strong>{inr(flight.fare)}</strong>
        <span>per traveller</span>
        {passengers > 1 && <span className="fr-total">{inr(flight.fare * passengers)} for {passengers}</span>}
      </div>

      <button className="btn btn-primary fr-select" onClick={() => onSelect(flight)}>
        Select
      </button>
    </li>
  )
}
