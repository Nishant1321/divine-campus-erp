import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import BrandLogo from '../components/BrandLogo'

export default function LoginPage() {
  const { login, user } = useAuth()
  const navigate = useNavigate()
  const [username, setUsername] = useState('admin@collegeA.com')
  const [password, setPassword] = useState('password')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    if (user) navigate('/', { replace: true })
  }, [user, navigate])

  const onSubmit = async (e) => {
    e.preventDefault()
    setError('')
    setLoading(true)
    try {
      await login(username, password)
      navigate('/')
    } catch (err) {
      setError(err.response?.data?.message || 'Login failed')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="login-page">
      <div className="login-aurora" aria-hidden="true" />
      <div className="login-aurora login-aurora--late" aria-hidden="true" />

      <section className="login-hero">
        <div className="brand-lockup">
          <BrandLogo variant="full" />
        </div>
        <p className="eyebrow">Multi-tenant campus ERP</p>
        <h1>Divine Campus Infotech</h1>
        <p className="lede">
          One platform for every college. Tenant isolation is enforced by JWT on the server —
          never by what the browser claims.
        </p>
        <div className="login-trust">
          <span className="trust-chip">JWT + RBAC</span>
          <span className="trust-chip">Per-tenant data</span>
          <span className="trust-chip">Live updates</span>
        </div>
      </section>

      <form className="login-card" onSubmit={onSubmit}>
        <h2>Sign in</h2>
        <p className="hint">Use your campus credentials to enter your tenant workspace.</p>
        <label>
          Username
          <input
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            autoComplete="username"
            required
          />
        </label>
        <label>
          Password
          <input
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            autoComplete="current-password"
            required
          />
        </label>
        {error && <p className="error">{error}</p>}
        <button type="submit" disabled={loading}>
          {loading ? (
            <span className="btn-loading">
              <span className="spinner" aria-hidden="true" />
              Signing in…
            </span>
          ) : (
            'Sign in'
          )}
        </button>
        <p className="hint">Demo: admin@collegeA.com / password</p>
      </form>
    </div>
  )
}
