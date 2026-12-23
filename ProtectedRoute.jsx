import { Navigate, useLocation } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'
import Loading from './Loading.jsx'

export default function ProtectedRoute({ children }) {
  const { user, ready } = useAuth()
  const location = useLocation()
  if (!ready) return <Loading label="Checking your session" />
  if (!user) return <Navigate to="/login" state={{ from: location }} replace />
  return children
}
