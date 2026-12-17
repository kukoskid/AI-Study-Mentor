import { useState, type FormEvent } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { Eye, EyeOff, ArrowRight } from 'lucide-react'
import { apiRequest, ApiError } from '../api/client'
import { useAuth } from '../auth/useAuth'
import { Busy, Failure } from '../components/Shared'
export default function LoginPage({
  register = false,
}: {
  register?: boolean
}) {
  const { t } = useTranslation()
  const { user, refreshUser, loading } = useAuth()
  const navigate = useNavigate()
  const [visible, show] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, fail] = useState<unknown>()
  if (user) return <Navigate to="/dashboard" replace />
  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    const form = new FormData(e.currentTarget)
    const password = String(form.get('password'))
    if (register && password !== form.get('confirm'))
      return fail('passwordMismatch')
    if (new TextEncoder().encode(password).length > 72)
      return fail('passwordLong')
    setBusy(true)
    fail(null)
    try {
      const email = String(form.get('email')).trim()
      const body = register
        ? { email, password, fullName: String(form.get('fullName')).trim() }
        : { email, password }
      await apiRequest(register ? '/auth/register' : '/auth/login', {
        method: 'POST',
        csrf: true,
        body: JSON.stringify(body),
      })
      if (!register) await refreshUser()
      navigate(register ? '/login?created=1' : '/dashboard', { replace: true })
    } catch (err) {
      fail(err instanceof ApiError && err.status === 401 ? 'loginError' : err)
    } finally {
      setBusy(false)
    }
  }
  return (
    <main className="auth wrap">
      <aside className="hero">
        <div className="eyebrow">{t('studySpace')}</div>
        <h1>{t('motto')}</h1>
        <p>{t('intro')}</p>
        <img alt="" src="/study.svg" />
      </aside>
      <form onSubmit={submit} className="stack">
        <h2>{t(register ? 'register' : 'loginButton')}</h2>
        {!register && location.search === '?created=1' && (
          <p className="success" role="status">
            {t('registered')}
          </p>
        )}
        {register && (
          <label>
            {t('fullName')}
            <input
              required
              autoComplete="name"
              name="fullName"
              maxLength={150}
            />
          </label>
        )}
        <label>
          {t('email')}
          <input
            required
            name="email"
            autoComplete="email"
            type="email"
            maxLength={255}
          />
        </label>
        <div>
          <label htmlFor="pw">{t('password')}</label>
          <div className="password">
            <input
              required
              id="pw"
              name="password"
              type={visible ? 'text' : 'password'}
              autoComplete={register ? 'new-password' : 'current-password'}
              minLength={register ? 8 : 1}
              maxLength={72}
              placeholder={register ? t('passwordPlaceholder') : undefined}
            />
            <button
              type="button"
              aria-label={t(visible ? 'hide' : 'show')}
              className="ghost"
              onClick={() => show(!visible)}
            >
              {visible ? <EyeOff /> : <Eye />}
            </button>
          </div>
        </div>
        {register && (
          <label>
            {t('confirmPassword')}
            <input
              required
              name="confirm"
              type={visible ? 'text' : 'password'}
              autoComplete="new-password"
            />
          </label>
        )}
        {!!error && <Failure error={error} />}
        <button disabled={loading || busy}>
          {busy ? (
            <Busy label={register ? 'registering' : 'loggingIn'} />
          ) : (
            t(register ? 'registerButton' : 'loginButton')
          )}
          <ArrowRight />
        </button>
        <p>
          {t(register ? 'haveAccount' : 'noAccount')}{' '}
          <Link to={register ? '/login' : '/register'}>
            {t(register ? 'loginButton' : 'registerButton')}
          </Link>
        </p>
      </form>
    </main>
  )
}
