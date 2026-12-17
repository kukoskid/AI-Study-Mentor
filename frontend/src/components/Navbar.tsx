import { NavLink, useLocation } from 'react-router-dom'

export default function Navbar() {
  const location = useLocation()

  const courseMatch = location.pathname.match(
    /^\/courses\/([^/]+)/
  )

  const courseId = courseMatch?.[1]

  return (
    <nav className="app-navbar" aria-label="Главна навигација">
      <NavLink
        to="/dashboard"
        className={({ isActive }) =>
          `app-nav-link ${isActive ? 'active' : ''}`
        }
      >
        🏠 Курсови
      </NavLink>

      {courseId && (
        <NavLink
          to={`/courses/${courseId}`}
          className={({ isActive }) =>
            `app-nav-link ${isActive ? 'active' : ''}`
          }
        >
          📚 Материјали · AI Tutor · Квизови
        </NavLink>
      )}
    </nav>
  )
}
