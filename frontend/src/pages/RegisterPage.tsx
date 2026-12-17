
import { useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, useNavigate } from 'react-router-dom'
import { apiRequest } from '../api/client'
import LanguageSwitcher from '../components/LanguageSwitcher'

export default function RegisterPage() {
  const { t } = useTranslation()
  const navigate = useNavigate()

  const [fullName, setFullName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError('')

    if (password !== confirmPassword) {
      setError('passwordMismatch')
      return
    }

    setLoading(true)

    try {
      await apiRequest('/auth/register', {
        method: 'POST',
        csrf: true,
        body: JSON.stringify({ fullName, email, password }),
      })

      navigate('/login', { replace: true })
    } catch {
      setError('registerError')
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

          <h2>{t('register')}</h2>

          <form onSubmit={handleSubmit}>
            <label htmlFor="register-name">{t('fullName')}</label>
            <input
                id="register-name"
                type="text"
                autoComplete="name"
                maxLength={150}
                value={fullName}
                onChange={(event) => setFullName(event.target.value)}
                required
            />

            <label htmlFor="register-email">{t('email')}</label>
            <input
                id="register-email"
                type="email"
                autoComplete="email"
                value={email}
                onChange={(event) => setEmail(event.target.value)}
                required
            />

            <label htmlFor="register-password">{t('password')}</label>
            <input
                id="register-password"
                type="password"
                autoComplete="new-password"
                placeholder={t('passwordPlaceholder')}
                minLength={8}
                maxLength={72}
                value={password}
                onChange={(event) => setPassword(event.target.value)}
                required
            />

            <label htmlFor="register-confirm-password">
              {t('confirmPassword')}
            </label>
            <input
                id="register-confirm-password"
                type="password"
                autoComplete="new-password"
                minLength={8}
                maxLength={72}
                value={confirmPassword}
                onChange={(event) => setConfirmPassword(event.target.value)}
                required
            />

            {error && (
                <p className="auth-error" role="alert">
                  {t(error)}
                </p>
            )}

            <button type="submit" disabled={loading}>
              {loading ? t('registering') : t('registerButton')}
            </button>
          </form>

          <p className="auth-footer">
            {t('haveAccount')}{' '}
            <Link to="/login">{t('loginButton')}</Link>
          </p>
        </section>
      </main>
  )
}
