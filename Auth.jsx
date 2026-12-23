import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'

export default function Auth({ mode }) {
  const isRegister = mode === 'register'
  const { user, login, register } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const from = location.state?.from
  const [form, setForm] = useState({ name: '', email: '', password: '' })
  const [fieldErrors, setFieldErrors] = useState({})
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const destination = from ? `${from.pathname}${from.search || ''}` : '/'
  if (user) return <Navigate to={destination} replace />

  const set = (k) => (e) => setForm((f) => ({ ...f, [k]: e.target.value }))

  const submit = async (e) => {
    e.preventDefault()
    setError('')
    setFieldErrors({})
    setBusy(true)
    try {
      if (isRegister) await register(form.name, form.email, form.password)
      else await login(form.email, form.password)
      navigate(destination, { replace: true })
    } catch (err) {
      setError(err.message)
      setFieldErrors(err.fieldErrors || {})
    } finally {
      setBusy(false)
    }
  }

  const field = (id, label, type, extra = {}) => (
    <div className="field field-block">
      <label htmlFor={id}>{label}</label>
      <input
        id={id}
        type={type}
        value={form[id]}
        onChange={set(id)}
        aria-invalid={Boolean(fieldErrors[id])}
        aria-describedby={fieldErrors[id] ? `${id}-err` : undefined}
        required
        {...extra}
      />
      {fieldErrors[id] && <span id={`${id}-err`} className="field-error">{fieldErrors[id]}</span>}
    </div>
  )

  return (
    <div className="page page-auth">
      <div className="auth-panel">
        <h1>{isRegister ? 'Create your account' : 'Sign in'}</h1>
        <p className="lede">
          {from ? 'Sign in to finish booking your seat.' : isRegister ? 'Book flights and ask the assistant about your tickets.' : 'Welcome back.'}
        </p>

        <form onSubmit={submit} noValidate>
          {isRegister && field('name', 'Full name', 'text', { autoComplete: 'name', maxLength: 60 })}
          {field('email', 'Email', 'email', { autoComplete: 'email', maxLength: 120 })}
          {field('password', 'Password', 'password', {
            autoComplete: isRegister ? 'new-password' : 'current-password',
            maxLength: 72,
          })}
          {isRegister && <p className="hint">At least 8 characters, with a letter and a number.</p>}
          {error && <p className="form-error" role="alert">{error}</p>}
          <button className="btn btn-primary btn-lg btn-block" disabled={busy}>
            {busy ? 'Please wait…' : isRegister ? 'Create account' : 'Sign in'}
          </button>
        </form>

        <p className="auth-switch">
          {isRegister ? 'Already have an account?' : 'New to Gatepass?'}{' '}
          <Link to={isRegister ? '/login' : '/register'} state={location.state}>
            {isRegister ? 'Sign in' : 'Create an account'}
          </Link>
        </p>
      </div>
    </div>
  )
}
