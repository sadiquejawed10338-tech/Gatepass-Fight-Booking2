import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api } from '../api/client.js'
import BoardingPass from '../components/BoardingPass.jsx'
import EmptyState from '../components/EmptyState.jsx'
import Loading from '../components/Loading.jsx'

export default function Confirmation() {
  const { id } = useParams()
  const [booking, setBooking] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    api.booking(id).then(setBooking).catch((e) => setError(e.message))
  }, [id])

  if (error) return <div className="page"><EmptyState title="Ticket not found" action={<Link to="/trips" className="btn btn-primary">My trips</Link>}>{error}</EmptyState></div>
  if (!booking) return <div className="page"><Loading label="Loading your ticket" /></div>

  return (
    <div className="page page-narrow">
      <h1>You&rsquo;re booked</h1>
      <p className="lede">Keep your reference <strong>{booking.pnr}</strong>. You can also ask the assistant about this ticket any time.</p>
      <BoardingPass booking={booking} />
      <div className="form-actions">
        <Link to="/trips" className="btn btn-primary">View my trips</Link>
        <Link to="/" className="btn btn-ghost">Book another flight</Link>
      </div>
    </div>
  )
}
