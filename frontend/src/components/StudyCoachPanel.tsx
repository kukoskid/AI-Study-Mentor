import { useCallback, useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import QuizPanel from './QuizPanel'
import { executeAgentTask, type AgentTaskResponse, type AgentTaskType } from '../api/agent'

import {
  getTopicMastery,
  getCoachRecommendations,
  getStudyPlan,
  type TopicMastery,
  type CoachResponse,
  type StudyPlan,
} from '../api/coach'

type Props = {
  courseId: string
}

export default function StudyCoachPanel({ courseId }: Props) {
  const { i18n } = useTranslation()
  const mk = i18n.language.startsWith('mk')

  const [topics, setTopics] = useState<TopicMastery[]>([])
  const [recommendations, setRecommendations] =
    useState<CoachResponse | null>(null)
  const [plan, setPlan] = useState<StudyPlan | null>(null)

  const [loading, setLoading] = useState(false)
  const [generating, setGenerating] = useState<
    'recommendations' | 'plan' | null
  >(null)
  const [error, setError] = useState('')

  const [agentLoading, setAgentLoading] = useState<string | null>(null)
  const [agentResult, setAgentResult] = useState<AgentTaskResponse | null>(null)
  const [agentError, setAgentError] = useState('')

  async function handleAgentAction(
    topicName: string,
    taskType: AgentTaskType,
  ) {
    setAgentLoading(`${taskType}:${topicName}`)
    setAgentResult(null)
    setAgentError('')

    try {
      const result = await executeAgentTask(
        courseId,
        taskType,
        undefined,
        topicName,
      )
      setAgentResult(result)
    } catch {
      setAgentError(
        mk
          ? 'Не успеа извршувањето на агентот.'
          : 'Agent execution failed.',
      )
    } finally {
      setAgentLoading(null)
    }
  }


  const loadMastery = useCallback(async () => {
    setLoading(true)
    setError('')

    try {
      const result = await getTopicMastery(courseId)
      setTopics(result)
    } catch {
      setError(
        mk
          ? 'Не успеавме да го вчитаме напредокот.'
          : 'Failed to load learning progress.',
      )
    } finally {
      setLoading(false)
    }
  }, [courseId, mk])

  useEffect(() => {
    void loadMastery()
  }, [loadMastery])

  async function loadRecommendations() {
    setGenerating('recommendations')
    setError('')

    try {
      const result = await getCoachRecommendations(courseId)
      setRecommendations(result)
    } catch {
      setError(
        mk
          ? 'Не успеавме да ги генерираме препораките.'
          : 'Failed to generate recommendations.',
      )
    } finally {
      setGenerating(null)
    }
  }

  async function loadPlan() {
    setGenerating('plan')
    setError('')

    try {
      const result = await getStudyPlan(courseId)
      setPlan(result)
    } catch {
      setError(
        mk
          ? 'Не успеавме да го генерираме планот.'
          : 'Failed to generate the study plan.',
      )
    } finally {
      setGenerating(null)
    }
  }

  return (
    <section className="study-coach-panel">
      <h2>{mk ? 'AI Ментор за учење' : 'AI Study Coach'}</h2>

      <p>
        {mk
          ? 'Следи го совладувањето на темите и добиј персонализирани насоки.'
          : 'Track topic mastery and get personalized learning guidance.'}
      </p>

      <div style={{ marginBottom: 20 }}>
        <h3>{mk ? 'Напредок по теми' : 'Topic mastery'}</h3>

        <button
          type="button"
          onClick={() => void loadMastery()}
          disabled={loading}
        >
          {loading
            ? (mk ? 'Се вчитува...' : 'Loading...')
            : (mk ? 'Освежи напредок' : 'Refresh progress')}
        </button>

        {!loading && topics.length === 0 && (
          <p>
            {mk
              ? 'Сè уште нема податоци. Реши квиз за да започне следењето на напредокот.'
              : 'No progress data yet. Complete a quiz to start tracking mastery.'}
          </p>
        )}

        {topics.map((topic) => {
          const score = Math.max(
            0,
            Math.min(100, Number(topic.masteryScore) || 0),
          )

          return (
            <div key={topic.topicName} style={{ marginTop: 16 }}>
              <strong>{topic.topicName}</strong>

              <div>
                {score.toFixed(1)}% ·{' '}
                {topic.assessmentCount}{' '}
                {mk ? 'одговори' : 'answers'}
              </div>

              <progress
                value={score}
                max={100}
                style={{ width: '100%' }}
                aria-label={topic.topicName}
              />
            </div>
          )
        })}
      </div>

      <div style={{ marginBottom: 24 }}>
        <h3>{mk ? 'AI препораки' : 'AI recommendations'}</h3>

        <button
          type="button"
          onClick={() => void loadRecommendations()}
          disabled={generating !== null || topics.length === 0}
        >
          {generating === 'recommendations'
            ? (mk ? 'Се генерира...' : 'Generating...')
            : (mk ? 'Генерирај препораки' : 'Generate recommendations')}
        </button>

        {recommendations && (
          <div style={{ marginTop: 16 }}>
            <p>{recommendations.summary}</p>

            {recommendations.recommendations.map((item, index) => (
              <article
                key={`${item.topicName}-${index}`}
                style={{ marginBottom: 16 }}
              >
                <h4>{item.topicName}</h4>
                <p>
                  <strong>
                    {mk ? 'Приоритет:' : 'Priority:'}
                  </strong>{' '}
                  {item.priority}
                </p>
                <p>{item.reason}</p>
                <p>
                  <strong>
                    {mk ? 'Следен чекор:' : 'Next step:'}
                  </strong>{' '}
                  {item.suggestedAction}
                </p>

                <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
                  <button
                    type="button"
                    disabled={agentLoading !== null}
                    onClick={() => void handleAgentAction(
                      item.topicName,
                      'TUTOR_QUESTION',
                    )}
                  >
                    {agentLoading === `TUTOR_QUESTION:${item.topicName}`
                      ? (mk ? 'Се објаснува...' : 'Explaining...')
                      : (mk ? 'Објасни ја темата' : 'Explain topic')}
                  </button>

                  <button
                    type="button"
                    disabled={agentLoading !== null}
                    onClick={() => void handleAgentAction(
                      item.topicName,
                      'GENERATE_QUIZ',
                    )}
                  >
                    {agentLoading === `GENERATE_QUIZ:${item.topicName}`
                      ? (mk ? 'Се генерира...' : 'Generating...')
                      : (mk ? 'Генерирај квиз' : 'Generate quiz')}
                  </button>
                </div>
              </article>
            ))}
          </div>
        )}
      </div>

      <div>
        <h3>
          {mk ? 'Персонализиран план за учење' : 'Personalized study plan'}
        </h3>

        <button
          type="button"
          onClick={() => void loadPlan()}
          disabled={generating !== null || topics.length === 0}
        >
          {generating === 'plan'
            ? (mk ? 'Се генерира...' : 'Generating...')
            : (mk ? 'Генерирај план' : 'Generate study plan')}
        </button>

        {plan && (
          <div style={{ marginTop: 16 }}>
            <h4>{plan.title}</h4>
            <p>{plan.goal}</p>

            {plan.tasks.length === 0 && (
              <p>
                {mk
                  ? 'Нема предложени задачи.'
                  : 'No study tasks suggested.'}
              </p>
            )}

            {plan.tasks.map((task, index) => (
              <article
                key={`${task.day}-${task.topicName}-${index}`}
                style={{ marginBottom: 16 }}
              >
                <h4>
                  {mk ? 'Ден' : 'Day'} {task.day}: {task.topicName}
                </h4>

                <p>{task.activity}</p>

                <p>
                  {task.durationMinutes}{' '}
                  {mk ? 'минути' : 'minutes'}
                </p>

                <p>
                  <strong>
                    {mk ? 'Очекуван резултат:' : 'Expected outcome:'}
                  </strong>{' '}
                  {task.expectedOutcome}
                </p>
              </article>
            ))}
          </div>
        )}
      </div>

      {agentResult && (
        <section
          aria-live="polite"
          style={{ marginTop: 24 }}
        >
          <h3>
            {mk ? 'Резултат од агентот' : 'Agent result'}
          </h3>

          {agentResult.tutorResponse && (
            <div style={{ whiteSpace: 'pre-wrap' }}>
              {agentResult.tutorResponse.answer}
            </div>
          )}

          {agentResult.quizResponse && (
            <div>
              <p>
                {mk
                  ? 'Тематскиот квиз е подготвен за решавање.'
                  : 'Your topic quiz is ready.'}
              </p>

              <QuizPanel
                key={agentResult.quizResponse.quizId}
                courseId={courseId}
                initialQuiz={agentResult.quizResponse}
                onQuizCompleted={() => {
                  void loadMastery()
                  setRecommendations(null)
                  setPlan(null)
                }}
              />
            </div>
          )}
        </section>
      )}

      {agentError && (
        <p role="alert">{agentError}</p>
      )}

      {error && (
        <p role="alert" style={{ marginTop: 16 }}>
          {error}
        </p>
      )}
    </section>
  )
}
