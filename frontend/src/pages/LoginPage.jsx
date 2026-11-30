import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

export default function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const fromCheckout = location.state?.from === '/checkout'
  const [error, setError] = useState('')

  async function onSubmit(e) {
    e.preventDefault()
    setError('')
    const form = new FormData(e.target)
    const username = String(form.get('username') || '').trim()
    const password = String(form.get('password') || '')
    try {
      const user = await login(username, password)
      if (fromCheckout) navigate('/checkout', { replace: true })
      else navigate(user.role === 'ADMIN' ? '/admin' : '/')
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <div className="page-wrap">
    <div className="form-card">
      <h1>Sign in</h1>
      <p className="muted">Demo: alice / password · admin / admin123</p>
      <form onSubmit={onSubmit} className="stack" autoComplete="on">
        <label>
          Username
          <input name="username" defaultValue="alice" autoComplete="username" required />
        </label>
        <label>
          Password
          <input
            name="password"
            type="password"
            defaultValue="password"
            autoComplete="current-password"
            required
          />
        </label>
        {error && <p className="error">{error}</p>}
        <button type="submit">Sign in</button>
      </form>
      <p>Need an account? <Link to="/register" state={location.state}>Register</Link></p>
    </div>
    </div>
  )
}
