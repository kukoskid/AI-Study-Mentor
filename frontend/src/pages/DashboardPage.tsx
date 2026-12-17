import { useState, useEffect, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { BookOpen, ArrowUpRight, Plus, Pencil, History } from 'lucide-react'
import { useAuth } from '../auth/useAuth'
import {
  getCourses,
  getProgress,
  updateCourse,
  createCourse,
  type Course,
  type Progress,
} from '../api/courses'
import { Failure, Busy, Modal } from '../components/Shared'
export default function DashboardPage() {
  const { user } = useAuth()
  const { t } = useTranslation()
  const [courses, setCourses] = useState<Course[]>()
  const [progress, setProgress] = useState<Progress[]>()
  const [editing, edit] = useState<Course | null>()
  const [busy, setBusy] = useState(false)
  const [error, fail] = useState<unknown>()
  const [saveError, setSaveError] = useState<unknown>()
  const [notice, setNotice] = useState(false)
  useEffect(() => {
    let active = true
    queueMicrotask(() => {
      if (!active) return
      getCourses()
        .then((data) => {
          if (active) setCourses(data)
        })
        .catch((e) => {
          if (active) fail(e)
        })
      getProgress()
        .then((data) => {
          if (active) setProgress(data)
        })
        .catch((e) => {
          if (active) fail(e)
        })
    })
    return () => {
      active = false
    }
  }, [])
  async function save(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    const form = new FormData(e.currentTarget)
    const data = {
      title: String(form.get('title')).trim(),
      description: String(form.get('description')).trim(),
    }
    if (!data.title) return setSaveError('error400')
    setBusy(true)
    try {
      const result = editing
        ? await updateCourse(editing.id, data)
        : await createCourse(data)
      setCourses((previous) => [
        result,
        ...(previous ?? []).filter((item) => item.id !== result.id),
      ])
      edit(undefined)
      setNotice(true)
    } catch (err) {
      setSaveError(err)
    } finally {
      setBusy(false)
    }
  }
  function open(value: Course | null) {
    setSaveError(null)
    setNotice(false)
    edit(value)
  }
  const attempts = progress?.reduce((sum, p) => sum + p.attempts, 0)
  const average =
    attempts && progress
      ? Math.round(
          progress.reduce((sum, p) => sum + p.average * p.attempts, 0) /
            attempts,
        ) + '%'
      : '—'
  return (
    <main className="wrap stack dashboard">
      <section className="hero row">
        <div>
          <div className="eyebrow">{t('studySpace')}</div>
          <h1>{t('welcomeUser', { name: user?.fullName.split(' ')[0] })}</h1>
          <p>{t('dashboardIntro')}</p>
          <div className="stats">
            {[
              [courses?.length, t('courses')],
              [attempts, t('completed')],
              [average, t('average')],
            ].map(([v, label]) => (
              <div key={label}>
                <strong>{v ?? '—'}</strong>
                {label}
              </div>
            ))}
          </div>
        </div>
        <img alt="" src="/study.svg" />
      </section>
      <div className="row">
        <h2>{t('myCourses')}</h2>
        <button disabled={!courses} onClick={() => open(null)}>
          <Plus />
          {t('addCourse')}
        </button>
      </div>
      {!!error && (
        <>
          <Failure error={error} />
          <button onClick={() => location.reload()}>{t('retry')}</button>
        </>
      )}
      {notice && (
        <p role="status" className="success">
          {t('courseSaved')}
        </p>
      )}
      {!courses && !error ? (
        <div className="skeleton">
          <Busy />
        </div>
      ) : courses?.length === 0 ? (
        <section className="empty">
          <BookOpen />
          <h3>{t('noCourses')}</h3>
          <p>{t('noCoursesDescription')}</p>
        </section>
      ) : (
        <div className="cards">
          {courses?.map((c, i) => {
            const stat = progress?.find((p) => p.courseId === c.id)
            return (
              <article key={c.id} className="card course">
                <div className="row">
                  <span className={'tile tone' + (i % 4)}>
                    <BookOpen />
                  </span>
                  <button
                    className="ghost"
                    aria-label={t('edit') + ' ' + c.title}
                    onClick={() => open(c)}
                  >
                    <Pencil />
                  </button>
                </div>
                <h3>
                  <Link to={'/courses/' + c.id}>{c.title}</Link>
                </h3>
                <p>{c.description || t('noDescription')}</p>
                <div className="row footer">
                  <small>
                    {stat
                      ? stat.attempts +
                        ' ' +
                        t('completed') +
                        ' · ' +
                        Math.round(stat.average) +
                        '%'
                      : new Date(c.createdAt).toLocaleDateString(
                          t('dateLocale'),
                        )}
                  </small>
                  <ArrowUpRight />
                </div>
              </article>
            )
          })}
        </div>
      )}
      {!!progress?.length && (
        <section className="card stack">
          <h3>
            <History />
            {t('latest')}
          </h3>
          {progress.slice(0, 4).map((p) => (
            <Link
              key={p.courseId}
              className="row item"
              to={'/courses/' + p.courseId + '?section=quizzes'}
            >
              {p.lastQuiz}
              <small>
                {new Date(p.lastActivity).toLocaleDateString(t('dateLocale'))}
              </small>
            </Link>
          ))}
        </section>
      )}
      {editing !== undefined && (
        <Modal
          locked={busy}
          title={t(editing ? 'edit' : 'createCourse')}
          close={() => edit(undefined)}
        >
          <form onSubmit={save} className="stack">
            <label>
              {t('courseTitle')}
              <input
                name="title"
                required
                defaultValue={editing?.title}
                maxLength={200}
              />
            </label>
            <div>
              <label htmlFor="description">{t('courseDescription')}</label>
              <textarea
                id="description"
                name="description"
                defaultValue={editing?.description ?? ''}
                maxLength={2000}
              />
            </div>
            {!!saveError && <Failure error={saveError} />}
            <button disabled={busy}>{busy ? <Busy /> : t('saveCourse')}</button>
          </form>
        </Modal>
      )}
    </main>
  )
}
