import { Link } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { LogOut } from 'lucide-react'
import { useState } from 'react'
import { useAuth } from '../auth/useAuth'
import LanguageSwitcher from './LanguageSwitcher'
export default function Navbar() {
  const { user, logout } = useAuth()
  const { t } = useTranslation()
  const [failed, setFailed] = useState(false)
  return (
    <header className="top">
      <div className="wrap row">
        <Link to="/" className="brand">
          <img src="/mentor.svg" alt="" />
          AI Study Mentor
        </Link>
        <div className="row">
          <LanguageSwitcher />
          {user && (
            <>
              <span className="avatar" title={user.fullName}>
                {user.fullName.slice(0, 1).toUpperCase()}
              </span>
              <button
                className="ghost"
                aria-label={t('logout')}
                title={t('logout')}
                onClick={() => void logout().catch(() => setFailed(true))}
              >
                <LogOut />
              </button>
            </>
          )}
          {failed && <span role="alert">{t('logoutError')}</span>}
        </div>
      </div>
    </header>
  )
}
