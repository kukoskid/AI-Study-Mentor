
import {
  useCallback,
  useEffect,
  useState,
  type FormEvent,
} from 'react'
import { useTranslation } from 'react-i18next'
import { Link, useNavigate } from 'react-router-dom'

import { useAuth } from '../auth/AuthContext'
import LanguageSwitcher from '../components/LanguageSwitcher'

import {
  createCourse,
  getCourses,
  type Course,
} from '../api/courses'

export default function DashboardPage() {
  const { t } = useTranslation()
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  const [courses, setCourses] = useState<Course[]>([])
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [loggingOut, setLoggingOut] = useState(false)

  const [error, setError] = useState('')
  const [formError, setFormError] = useState('')

  const [showForm, setShowForm] = useState(false)
  const [title, setTitle] = useState('')
  const [description, setDescription] = useState('')

  const loadCourses = useCallback(async () => {
    setLoading(true)
    setError('')

    try {
      const result = await getCourses()
      setCourses(result)
    } catch {
      setError('coursesLoadError')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    void loadCourses()
  }, [loadCourses])

  async function handleCreateCourse(
      event: FormEvent<HTMLFormElement>,
  ) {
    event.preventDefault()
    setFormError('')

    if (!title.trim()) {
      setFormError('courseTitleRequired')
      return
    }

    setSaving(true)

    try {
      const created = await createCourse({
        title: title.trim(),
        description: description.trim(),
      })

      setCourses((previous) => [created, ...previous])
      setTitle('')
      setDescription('')
      setShowForm(false)
    } catch {
      setFormError('courseCreateError')
    } finally {
      setSaving(false)
    }
  }

  async function handleLogout() {
    setLoggingOut(true)
    setError('')

    try {
      await logout()
      navigate('/login', { replace: true })
    } catch {
      setError('logoutError')
    } finally {
      setLoggingOut(false)
    }
  }

  return (
      <main className="dashboard-page">
        <header className="dashboard-header">
          <div className="dashboard-brand">
            <span className="dashboard-brand-icon">🎓</span>
            <strong>AI Study Mentor</strong>
          </div>

          <div className="dashboard-actions">
            <LanguageSwitcher />

            <button
                type="button"
                className="dashboard-logout"
                disabled={loggingOut}
                onClick={handleLogout}
            >
              {t('logout')}
            </button>
          </div>
        </header>

        <div className="dashboard-content">
          <section className="dashboard-welcome">
            <div>
              <p className="dashboard-eyebrow">
                {t('dashboard')}
              </p>

              <h1>
                {t('welcomeUser', {
                  name: user?.fullName ?? '',
                })}
              </h1>

              <p>{t('dashboardIntro')}</p>
            </div>
          </section>

          <section className="courses-section">
            <div className="courses-heading">
              <div>
                <h2>{t('myCourses')}</h2>
                <p>{t('coursesDescription')}</p>
              </div>

              <button
                  type="button"
                  className="primary-button"
                  onClick={() => {
                    setShowForm((previous) => !previous)
                    setFormError('')
                  }}
              >
                {showForm ? t('cancel') : t('newCourse')}
              </button>
            </div>

            {showForm && (
                <form
                    className="course-form"
                    onSubmit={handleCreateCourse}
                >
                  <h3>{t('createCourse')}</h3>

                  <label htmlFor="course-title">
                    {t('courseTitle')}
                  </label>

                  <input
                      id="course-title"
                      type="text"
                      value={title}
                      onChange={(event) =>
                          setTitle(event.target.value)
                      }
                      maxLength={200}
                      required
                  />

                  <label htmlFor="course-description">
                    {t('courseDescription')}
                  </label>

                  <textarea
                      id="course-description"
                      value={description}
                      onChange={(event) =>
                          setDescription(event.target.value)
                      }
                      rows={4}
                  />

                  {formError && (
                      <p className="dashboard-error" role="alert">
                        {t(formError)}
                      </p>
                  )}

                  <button
                      type="submit"
                      className="primary-button"
                      disabled={saving}
                  >
                    {saving ? t('saving') : t('saveCourse')}
                  </button>
                </form>
            )}

            {error && (
                <div className="dashboard-error" role="alert">
                  {t(error)}

                  <button
                      type="button"
                      onClick={() => void loadCourses()}
                  >
                    {t('retry')}
                  </button>
                </div>
            )}

            {loading ? (
                <p className="dashboard-status">
                  {t('loadingCourses')}
                </p>
            ) : courses.length === 0 && !error ? (
                <div className="courses-empty">
                  <span>📚</span>

                  <h3>{t('noCourses')}</h3>

                  <p>{t('noCoursesDescription')}</p>
                </div>
            ) : (
                <div className="courses-grid">
                  {courses.map((course) => (
                      <Link
                          key={course.id}
                          to={`/courses/${course.id}`}
                          className="course-card course-card-link"
                      >
                        <div className="course-icon">📘</div>

                        <h3>{course.title}</h3>

                        <p>
                          {course.description?.trim() ||
                              t('noDescription')}
                        </p>

                        <span className="course-date">
                    {t('createdOn')}{' '}
                          {new Date(
                              course.createdAt,
                          ).toLocaleDateString(t('dateLocale'))}
                  </span>

                        <span className="course-open-label">
                    {t('openCourse')}
                  </span>
                      </Link>
                  ))}
                </div>
            )}
          </section>
        </div>
      </main>
  )
}
