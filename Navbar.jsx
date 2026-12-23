import { Link, NavLink, useNavigate } from 'react-router-dom'
import { Plane } from 'lucide-react'
import { useAuth } from '../context/AuthContext.jsx'

export default function Navbar() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  return (
    <header className="topbar">
      <div className="topbar-inner">
        <Link to="/" className="brand" aria-label="Gatepass home">
          <span className="brand-mark">
            <Plane size={18} strokeWidth={2.4} />
          </span>
          <span className="brand-name">Gatepass</span>
        </Link>

        <nav className="topnav" aria-label="Main">
          <NavLink to="/" end>Search</NavLink>
          <NavLink to="/trips">My trips</NavLink>
        </nav>

        <div className="topbar-user">
          {user ? (
            <>
              <span className="user-name">{user.name.split(' ')[0]}</span>
              <button
                className="btn btn-light btn-sm"
                onClick={() => {
                  logout()
                  navigate('/')
                }}
              >
                Sign out
              </button>
            </>
          ) : (
            <>
              <Link to="/login" className="btn btn-light btn-sm">Sign in</Link>
              <Link to="/register" className="btn btn-yellow btn-sm">Create account</Link>
            </>
          )}
        </div>
      </div>
    </header>
  )
}
