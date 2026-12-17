
import { useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, useNavigate } from 'react-router-dom'
import { apiRequest } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import LanguageSwitcher from '../components/LanguageSwitcher'

export default function LoginPage() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const { refreshUser } = useAuth()

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError('')
    setLoading(true)

    try {
      await apiRequest<{ message: string }>('/auth/login', {
        method: 'POST',
        csrf: true,
        body: JSON.stringify({ email, password }),
      })

      await refreshUser()

      navigate('/dashboard', { replace: true })
    } catch {
      setError('loginError')
    } finally {
      setLoading(false)
    }
  }

  return (
      <main className="auth-container">
        <section className="auth-card">
          <div className="auth-topbar">
            <LanguageSwitcher />
          </div>

          <div className="auth-logo">🎓</div>

          <h1>{t('appName')}</h1>
          <p className="auth-subtitle">{t('subtitle')}</p>

          <h2>{t('login')}</h2>

          <form onSubmit={handleSubmit}>
            <label htmlFor="login-email">{t('email')}</label>
            <input
                id="login-email"
                type="email"
                placeholder="student@example.com"
                autoComplete="email"
                value={email}
                onChange={(event) => setEmail(event.target.value)}
                required
            />

            <label htmlFor="login-password">{t('password')}</label>
            <input
                id="login-password"
                type="password"
                autoComplete="current-password"
                value={password}
                onChange={(event) => setPassword(event.target.value)}
                required
            />

            {error && (
                <p className="auth-error" role="alert">
                  {t(error)}
                </p>
            )}

            <button type="submit" disabled={loading}>
              {loading ? t('loggingIn') : t('loginButton')}
            </button>
          </form>

          <p className="auth-footer">
            {t('noAccount')}{' '}
            <Link to="/register">{t('registerButton')}</Link>
          </p>
        </section>
      </main>
  )
}
