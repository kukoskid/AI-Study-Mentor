import { useState, useEffect, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import {
  Sparkles,
  CalendarDays,
  Target,
  Send,
  BookOpen,
  RefreshCw,
  ClipboardCheck,
} from 'lucide-react'
import {
  getTopicMastery,
  getStudyPlan,
  getCoachRecommendations,
  type TopicMastery,
  type CoachResponse,
  type StudyPlan,
} from '../api/coach'
import {
  executeAgentTask,
  sendAgentMessage,
  type AgentTaskResponse,
} from '../api/agent'
import { Busy, Failure, Score } from './Shared'
import QuizPanel from './QuizPanel'
import { Answer } from './TutorChat'

export default function StudyCoachPanel({
  courseId,
  assistant,
}: {
  courseId: string
  assistant: boolean
}) {
  const { t } = useTranslation()
  const [topics, setTopics] = useState<TopicMastery[]>()
  const [plan, setPlan] = useState<StudyPlan>()
  const [coach, setCoach] = useState<CoachResponse>()
  const [result, show] = useState<AgentTaskResponse>()
  const [prompt, type] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, fail] = useState<unknown>()
  const [version, reload] = useState(0)
  const [notice, notify] = useState(false)
  useEffect(() => {
    let active = true
    queueMicrotask(() => {
      if (active)
        getTopicMastery(courseId)
          .then((data) => {
            if (active) setTopics(data)
          })
          .catch((e) => {
            if (active) fail(e)
          })
    })
    return () => {
      active = false
    }
  }, [courseId, version])
  const total = topics?.reduce((a, b) => a + b.assessmentCount, 0) ?? 0
  const score =
    topics && total
      ? topics.reduce((a, b) => a + b.masteryScore * b.assessmentCount, 0) /
        total
      : 0
  async function run(
    action: 'recommend' | 'plan' | 'ask' | 'quiz' | 'explain',
    topic?: string,
  ) {
    if (busy) return
    fail(null)
    setBusy(true)
    notify(false)
    try {
      if (action === 'recommend')
        setCoach(await getCoachRecommendations(courseId))
      else if (action === 'plan') setPlan(await getStudyPlan(courseId))
      else {
        const response =
          action === 'ask'
            ? await sendAgentMessage(courseId, prompt.trim())
            : await executeAgentTask(
                courseId,
                action === 'quiz' ? 'GENERATE_QUIZ' : 'TUTOR_QUESTION',
                undefined,
                topic,
              )
        show(response)
        if (action === 'ask') {
          setCoach(response.coachResponse ?? undefined)
          setPlan(response.studyPlanResponse ?? undefined)
        }
      }
    } catch (e) {
      fail(e)
    } finally {
      setBusy(false)
    }
  }
  function submit(e: FormEvent) {
    e.preventDefault()
    if (prompt.trim()) void run('ask')
  }
  function refresh() {
    setTopics(undefined)
    setCoach(undefined)
    setPlan(undefined)
    fail(null)
    reload((v) => v + 1)
  }
  return (
    <div className="stack">
      {assistant ? (
        <form onSubmit={submit} className="hero stack">
          <h2>
            <Sparkles />
            {t('assistant')}
          </h2>
          <p>{t('agentHelp')}</p>
          <div className="composer">
            <input
              aria-label={t('yourQuestion')}
              value={prompt}
              onChange={(e) => type(e.target.value)}
              required
              maxLength={2000}
              placeholder={t('askAgent')}
              disabled={busy}
            />
            <button
              disabled={busy || !prompt.trim()}
              aria-label={t('sendQuestion')}
            >
              <Send />
            </button>
          </div>
          <div className="actions">
            {['quizPrompt', 'recommendPrompt', 'planPrompt'].map((key) => (
              <button
                className="chip"
                type="button"
                key={key}
                disabled={busy}
                onClick={() => type(t(key))}
              >
                {t(key)}
              </button>
            ))}
          </div>
        </form>
      ) : (
        <section className="hero row">
          <div>
            <div className="eyebrow">{t('coach')}</div>
            <h2>{t('mastery')}</h2>
            <p>{total ? t('assessed', { count: total }) : t('firstQuiz')}</p>
          </div>
          {total > 0 && <Score value={score} />}
        </section>
      )}
      <div className="columns coach">
        <section className="stack card">
          <div className="row">
            <h3>
              <Target />
              {t('topics')}
            </h3>
            <button
              aria-label={t('refresh')}
              disabled={busy}
              className="ghost"
              onClick={refresh}
            >
              <RefreshCw />
            </button>
          </div>
          {notice && topics && (
            <p role="status" className="success">
              {t('refreshed')}
            </p>
          )}
          {!topics && !error ? (
            <Busy />
          ) : !topics?.length ? (
            <p>{t('firstQuiz')}</p>
          ) : (
            topics.map((topic) => (
              <article className="item" key={topic.topicName}>
                <div className="row">
                  <strong>{topic.topicName}</strong>
                  <strong>{topic.masteryScore}%</strong>
                </div>
                <progress
                  className={topic.masteryScore < 50 ? 'low' : ''}
                  aria-label={topic.topicName}
                  max={100}
                  value={topic.masteryScore}
                />
                <div className="row">
                  <small>
                    {t('assessed', { count: topic.assessmentCount })}
                  </small>
                  <span className="tag">
                    {t(
                      topic.masteryScore >= 80
                        ? 'strong'
                        : topic.masteryScore >= 50
                          ? 'growing'
                          : 'practice',
                    )}
                  </span>
                </div>
              </article>
            ))
          )}
        </section>
        <section className="stack">
          {!assistant && (
            <div className="actions">
              <button
                disabled={busy || !total}
                onClick={() => void run('recommend')}
              >
                <Sparkles />
                {t('recommend')}
              </button>
              <button
                className="secondary"
                disabled={busy || !total}
                onClick={() => void run('plan')}
              >
                <CalendarDays />
                {t('plan')}
              </button>
            </div>
          )}
          {busy && <Busy label="generating" />}
          {!!error && <Failure error={error} />}
          {result?.tutorResponse && (
            <article className="card stack">
              <h3>
                <BookOpen />
                {t('tutor')}
              </h3>
              <Answer
                text={result.tutorResponse.answer}
                sources={result.tutorResponse.sources}
              />
            </article>
          )}
          {result?.quizResponse && (
            <article className="card row">
              <h3>
                <ClipboardCheck />
                {t('assessment')}
              </h3>
              <QuizPanel
                courseId={courseId}
                key={result.quizResponse.quizId}
                initialQuiz={result.quizResponse}
                onQuizCompleted={() => {
                  refresh()
                  notify(true)
                }}
              />
            </article>
          )}
          {!busy && !coach && !plan && !result && (
            <div className="empty">
              <Sparkles />
              <h3>{t('nextStep')}</h3>
              <p>{t(assistant ? 'agentHelp' : 'coachHelp')}</p>
            </div>
          )}
          {coach && (
            <article className="card stack">
              <h3>{t('recommend')}</h3>
              <p>{coach.summary}</p>
              {coach.recommendations
                .toSorted(
                  (a, b) =>
                    ['HIGH', 'MEDIUM', 'LOW'].indexOf(a.priority) -
                    ['HIGH', 'MEDIUM', 'LOW'].indexOf(b.priority),
                )
                .map((r, i) => (
                  <div className="item" key={i}>
                    <div className="row">
                      <strong>{r.topicName}</strong>
                      <span className={'tag ' + r.priority}>
                        {t(r.priority)}
                      </span>
                    </div>
                    <p>{r.reason}</p>
                    <p>{r.suggestedAction}</p>
                    <div className="actions">
                      <button
                        className="secondary"
                        disabled={busy}
                        onClick={() => void run('explain', r.topicName)}
                      >
                        {t('explain')}
                      </button>
                      <button
                        disabled={busy}
                        onClick={() => void run('quiz', r.topicName)}
                      >
                        {t('targeted')}
                      </button>
                    </div>
                  </div>
                ))}
            </article>
          )}
          {plan && (
            <article className="card stack">
              <h3>{plan.title}</h3>
              <p>{plan.goal}</p>
              {plan.tasks.map((task, i) => (
                <section className="item" key={i}>
                  <div className="row">
                    <small>
                      {t('day')} {task.day} · {task.durationMinutes}{' '}
                      {t('minutes')}
                    </small>
                    <strong>{task.topicName}</strong>
                  </div>
                  <p>{task.activity}</p>
                  <small>{task.expectedOutcome}</small>
                </section>
              ))}
            </article>
          )}
        </section>
      </div>
    </div>
  )
}
