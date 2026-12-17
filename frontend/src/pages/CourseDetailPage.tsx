import { useState, useEffect } from 'react'
import { Link, useParams, useSearchParams } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import {
  ArrowLeft,
  FileText,
  NotebookPen,
  MessagesSquare,
  ListChecks,
  ChartNoAxesCombined,
  Sparkles,
} from 'lucide-react'
import { getCourses, type Course } from '../api/courses'
import { getMaterials, type StudyMaterial } from '../api/materials'
import { getCourseDocuments, type CourseDocument } from '../api/documents'
import { Busy, Failure } from '../components/Shared'
import Library from '../components/Library'
import TutorChat from '../components/TutorChat'
import QuizPanel from '../components/QuizPanel'
import QuizHistory from '../components/QuizHistory'
import StudyCoachPanel from '../components/StudyCoachPanel'
const tabs = [
  ['pdf', FileText],
  ['notes', NotebookPen],
  ['tutor', MessagesSquare],
  ['quizzes', ListChecks],
  ['coach', ChartNoAxesCombined],
  ['assistant', Sparkles],
] as const
export default function CourseDetailPage() {
  const { courseId = '' } = useParams()
  return <Workspace key={courseId} id={courseId} />
}
function Workspace({ id }: { id: string }) {
  const { t } = useTranslation()
  const [params, change] = useSearchParams()
  const section =
    tabs.find(([key]) => key === params.get('section'))?.[0] ?? 'pdf'
  const [course, setCourse] = useState<Course>()
  const [docs, setDocs] = useState<CourseDocument[]>([])
  const [notes, setNotes] = useState<StudyMaterial[]>([])
  const [error, fail] = useState<unknown>()
  const [refresh, tick] = useState(0)
  const [revision, revise] = useState(0)
  useEffect(() => {
    let active = true
    queueMicrotask(() => {
      if (!active) return
      Promise.all([getCourses(), getMaterials(id), getCourseDocuments(id)])
        .then(([list, materials, documents]) => {
          if (!active) return
          const found = list.find((c) => c.id === id)
          if (!found) throw Error()
          setCourse(found)
          setDocs(documents)
          setNotes(materials)
        })
        .catch((e) => {
          if (active) fail(e)
        })
    })
    return () => {
      active = false
    }
  }, [id, refresh])
  const completed = () => revise((v) => v + 1)
  return (
    <main className="wrap workspace stack">
      <Link className="back" to="/dashboard">
        <ArrowLeft />
        {t('myCourses')}
      </Link>
      {error ? (
        <>
          <Failure error={error} />
          <button
            onClick={() => {
              fail(null)
              tick((v) => v + 1)
            }}
          >
            {t('retry')}
          </button>
        </>
      ) : !course ? (
        <div className="skeleton">
          <Busy />
        </div>
      ) : (
        <>
          <div>
            <h1>{course.title}</h1>
            {course.description && <p>{course.description}</p>}
          </div>
          <nav aria-label={t('courseDetails')}>
            {tabs.map(([key, Icon]) => (
              <button
                aria-current={key === section ? 'page' : undefined}
                key={key}
                onClick={() => change({ section: key })}
              >
                <Icon />
                {t(key)}
              </button>
            ))}
          </nav>
          {(section === 'pdf' || section === 'notes') && (
            <Library
              key={section}
              pdf={section === 'pdf'}
              id={id}
              docs={docs}
              notes={notes}
              setDocs={setDocs}
              setNotes={setNotes}
            />
          )}
          {section === 'tutor' && <TutorChat courseId={id} />}
          {section === 'quizzes' && (
            <div className="columns">
              <section className="stack">
                <h2>{t('quizzes')}</h2>
                {!docs.length && !notes.length ? (
                  <p className="empty">{t('addSource')}</p>
                ) : (
                  <div className="hero stack">
                    <div className="eyebrow">{t('allSources')}</div>
                    <h2>{t('finalQuiz')}</h2>
                    <QuizPanel courseId={id} onQuizCompleted={completed} />
                  </div>
                )}
                {docs.map((d) => (
                  <div className="card row" key={d.id}>
                    <h3>
                      <FileText />
                      {d.title}
                    </h3>
                    <QuizPanel
                      courseId={id}
                      documentId={d.id}
                      onQuizCompleted={completed}
                    />
                  </div>
                ))}
                {notes.map((n) => (
                  <div className="card row" key={n.id}>
                    <h3>
                      <NotebookPen />
                      {n.title}
                    </h3>
                    <QuizPanel
                      courseId={id}
                      materialId={n.id}
                      onQuizCompleted={completed}
                    />
                  </div>
                ))}
              </section>
              <QuizHistory courseId={id} refreshSignal={revision} />
            </div>
          )}
          {(section === 'coach' || section === 'assistant') && (
            <StudyCoachPanel
              key={section}
              courseId={id}
              assistant={section === 'assistant'}
            />
          )}
        </>
      )}
    </main>
  )
}
