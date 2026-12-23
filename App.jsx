import { Route, Routes, Link } from 'react-router-dom'
import Navbar from './components/Navbar.jsx'
import ChatWidget from './components/ChatWidget.jsx'
import ProtectedRoute from './components/ProtectedRoute.jsx'
import EmptyState from './components/EmptyState.jsx'
import Home from './pages/Home.jsx'
import Results from './pages/Results.jsx'
import Book from './pages/Book.jsx'
import Confirmation from './pages/Confirmation.jsx'
import MyTrips from './pages/MyTrips.jsx'
import Auth from './pages/Auth.jsx'

export default function App() {
  return (
    <>
      <a href="#main" className="skip-link">Skip to content</a>
      <Navbar />
      <main id="main">
        <Routes>
          <Route path="/" element={<Home />} />
          <Route path="/search" element={<Results />} />
          <Route path="/login" element={<Auth mode="login" />} />
          <Route path="/register" element={<Auth mode="register" />} />
          <Route path="/book/:flightId" element={<ProtectedRoute><Book /></ProtectedRoute>} />
          <Route path="/confirmation/:id" element={<ProtectedRoute><Confirmation /></ProtectedRoute>} />
          <Route path="/trips" element={<ProtectedRoute><MyTrips /></ProtectedRoute>} />
          <Route
            path="*"
            element={
              <div className="page">
                <EmptyState title="Page not found" action={<Link to="/" className="btn btn-primary">Go to search</Link>}>
                  The page you were looking for does not exist.
                </EmptyState>
              </div>
            }
          />
        </Routes>
      </main>
      <ChatWidget />
    </>
  )
}
