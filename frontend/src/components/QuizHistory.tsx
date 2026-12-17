import { useEffect, useState } from 'react'
import {
  getQuizHistory,
  getQuizReview,
  analyzeQuizMistakes,
  type AiMistakeAnalysisResponse,
  type QuizHistoryItem,
  type QuizReviewResponse,
} from '../api/quiz'
import './QuizHistory.css'

type QuizHistoryProps = {
  courseId: string
  refreshSignal?: number
}

export default function QuizHistory({ courseId, refreshSignal }: QuizHistoryProps) {
  const [history, setHistory] = useState<QuizHistoryItem[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [refreshKey, setRefreshKey] = useState(0)
  const [review, setReview] = useState<QuizReviewResponse | null>(null)
  const [analysis, setAnalysis] = useState<AiMistakeAnalysisResponse | null>(null)
  const [analysisLoading, setAnalysisLoading] = useState(false)
  const [analysisError, setAnalysisError] = useState<string | null>(null)
  const [reviewLoading, setReviewLoading] = useState(false)
  const [reviewError, setReviewError] = useState<string | null>(null)

  useEffect(() => {
    let cancelled = false

    getQuizHistory(courseId)
      .then((items) => {
        if (!cancelled) {
          setHistory(items)
          setError(null)
        }
      })
      .catch(() => {
        if (!cancelled) {
          setError('Не успеа вчитувањето на историјата.')
        }
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })

    return () => {
      cancelled = true
    }
  }, [courseId, refreshKey, refreshSignal])

  async function openReview(attemptId: string) {
    setReviewLoading(true)
    setReviewError(null)
    setReview(null)
    setAnalysis(null)
    setAnalysisError(null)

    try {
      const result = await getQuizReview(attemptId)
      setReview(result)
    } catch {
      setReviewError('Не успеа вчитувањето на тестот.')
    } finally {
      setReviewLoading(false)
    }
  }

  async function loadAnalysis(attemptId: string) {
    setAnalysisLoading(true)
    setAnalysisError(null)

    try {
      const result = await analyzeQuizMistakes(attemptId)
      setAnalysis(result)
    } catch {
      setAnalysisError('Не успеа вчитувањето на AI анализата.')
    } finally {
      setAnalysisLoading(false)
    }
  }

  function closeReview() {
    setReview(null)
    setReviewError(null)
    setAnalysis(null)
    setAnalysisError(null)
  }

  function refresh() {
    setLoading(true)
    setError(null)
    setRefreshKey((previous) => previous + 1)
  }

  return (
    <section className="quiz-history">
      <div className="quiz-history-header">
        <h3>Историја на квизови</h3>
        <button
          type="button"
          className="quiz-history-refresh"
          onClick={refresh}
          disabled={loading}
        >
          Освежи
        </button>
      </div>

      <p className="course-detail-description">
        Твоите претходни резултати
      </p>

      {loading ? (
        <p className="dashboard-status">Се вчитува...</p>
      ) : error ? (
        <p role="alert">{error}</p>
      ) : history.length === 0 ? (
        <p className="dashboard-status">
          Сè уште немаш завршено квиз во овој курс.
        </p>
      ) : (
        <div className="quiz-history-list">
          {history.map((item) => (
            <article
              key={item.attemptId}
              className="quiz-history-item"
            >
              <h4>{item.quizTitle}</h4>

              <div className="quiz-history-score">
                <span>
                  {item.score}/{item.totalQuestions} точни
                </span>
                <strong>{item.percentage.toFixed(0)}%</strong>
              </div>

              <div className="quiz-history-progress">
                <div
                  className="quiz-history-progress-fill"
                  style={{
                    width: `${Math.min(100, Math.max(0, item.percentage))}%`,
                  }}
                />
              </div>

              <p className="quiz-history-date">
                {new Date(item.submittedAt).toLocaleString('mk-MK')}
              </p>

              <button
                type="button"
                className="quiz-history-refresh"
                onClick={() => openReview(item.attemptId)}
                disabled={reviewLoading}
              >
                Прегледај тест
              </button>
            </article>
          ))}
        </div>
      )}

      <dialog
        className="quiz-dialog quiz-review-dialog"
        aria-label="Преглед на завршен тест"
        ref={(element) => {
          if (element && (reviewLoading || reviewError || review)) {
            if (!element.open) element.showModal()
          }
        }}
        onClose={closeReview}
      >
        <div className="quiz-dialog-content">
          <header className="quiz-dialog-header">
            <div>
              <span className="quiz-dialog-eyebrow">
                AI STUDY MENTOR
              </span>
              <h2>{review?.quizTitle ?? 'Преглед на тест'}</h2>
            </div>
            <button
              type="button"
              className="quiz-dialog-close"
              aria-label="Затвори"
              onClick={(event) => {
                event.currentTarget.closest('dialog')?.close()
              }}
            >
              ×
            </button>
          </header>

          {reviewLoading && (
            <p className="dashboard-status">Се вчитува тестот...</p>
          )}

          {reviewError && <p role="alert">{reviewError}</p>}

          {review && (
            <div className="quiz-review">
              <div className="quiz-review-summary">
                <span>Завршен тест</span>
                <strong>
                  {review.score}/{review.totalQuestions} точни
                </strong>
              </div>

              <p className="quiz-review-date">
                {new Date(review.submittedAt).toLocaleString('mk-MK')}
              </p>

              {review.questions.map((question, index) => (
                <article
                  key={question.questionId}
                  className="quiz-review-question"
                >
                  <div className="quiz-review-question-header">
                    <span>Прашање {index + 1}</span>
                    <strong className={
                      question.correct
                        ? 'quiz-review-status-correct'
                        : 'quiz-review-status-incorrect'
                    }>
                      {question.correct ? 'Точно' : 'Неточно'}
                    </strong>
                  </div>

                  <h3>{question.question}</h3>

                  <ul className="quiz-review-options">
                    {question.options.map((option, optionIndex) => (
                      <li
                        key={optionIndex}
                        className={
                          optionIndex === question.correctAnswerIndex
                            ? 'quiz-review-correct'
                            : optionIndex === question.selectedAnswerIndex
                              ? 'quiz-review-incorrect'
                              : ''
                        }
                      >
                        <span>{option}</span>
                        {optionIndex === question.correctAnswerIndex && (
                          <small>Точен одговор</small>
                        )}
                        {optionIndex === question.selectedAnswerIndex &&
                          optionIndex !== question.correctAnswerIndex && (
                            <small>Твој одговор</small>
                          )}
                        {optionIndex === question.selectedAnswerIndex &&
                          optionIndex === question.correctAnswerIndex && (
                            <small>Твој одговор</small>
                          )}
                      </li>
                    ))}
                  </ul>

                  <p className="quiz-review-explanation">
                    <strong>Објаснување:</strong> {question.explanation}
                  </p>
                </article>
              ))}

              <section className="quiz-review-ai-section">
                <h3>AI анализа на резултатот</h3>
                <button
                  type="button"
                  className="quiz-history-refresh"
                  onClick={() => loadAnalysis(review.attemptId)}
                  disabled={analysisLoading}
                >
                  {analysisLoading
                    ? 'Се вчитува анализата...'
                    : analysis
                      ? 'Освежи приказ'
                      : 'Прикажи AI анализа'}
                </button>

                {analysisError && (
                  <p role="alert">{analysisError}</p>
                )}

                {analysis && (
                  <div className="quiz-review-analysis">
                    <h4>Резиме</h4>
                    <p>{analysis.summary}</p>

                    {analysis.weakConcepts.length > 0 && (
                      <>
                        <h4>Концепти за подобрување</h4>
                        <ul>
                          {analysis.weakConcepts.map((concept, index) => (
                            <li key={index}>
                              <strong>{concept.concept}</strong>
                              <p>{concept.reason}</p>
                              <small>
                                Приоритет: {
                                  concept.priority === 'HIGH'
                                    ? 'Висок'
                                    : concept.priority === 'MEDIUM'
                                      ? 'Среден'
                                      : 'Низок'
                                }
                              </small>
                            </li>
                          ))}
                        </ul>
                      </>
                    )}

                    {analysis.recommendations.length > 0 && (
                      <>
                        <h4>Препораки за учење</h4>
                        <ul>
                          {analysis.recommendations.map((item, index) => (
                            <li key={index}>{item}</li>
                          ))}
                        </ul>
                      </>
                    )}
                  </div>
                )}
              </section>
            </div>
          )}
        </div>
      </dialog>
    </section>
  )
}
