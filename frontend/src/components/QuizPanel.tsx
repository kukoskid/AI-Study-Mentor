import { useEffect, useRef, useState } from 'react'
import {
  generateQuiz,
  generatePdfQuiz,
  generateFinalQuiz,
  submitQuiz,
  analyzeQuizMistakes,
  type AiMistakeAnalysisResponse,
  type QuizResponse,
  type QuizResultResponse,
} from '../api/quiz'
import './QuizPanel.css'

type QuizPanelProps = {
  courseId: string
  materialId?: string
  documentId?: string
  onQuizCompleted?: () => void
  initialQuiz?: QuizResponse
}

export default function QuizPanel({
  courseId,
  materialId,
  documentId,
  onQuizCompleted,
  initialQuiz,
}: QuizPanelProps) {
  const [quiz, setQuiz] = useState<QuizResponse | null>(initialQuiz ?? null)
  const [result, setResult] = useState<QuizResultResponse | null>(null)
  const [analysis, setAnalysis] = useState<AiMistakeAnalysisResponse | null>(null)
  const [analyzing, setAnalyzing] = useState(false)
  const [analysisError, setAnalysisError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const [submitError, setSubmitError] = useState<string | null>(null)
  const [answers, setAnswers] = useState<Record<string, number>>({})
  const [currentIndex, setCurrentIndex] = useState(0)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const dialogRef = useRef<HTMLDialogElement>(null)

  useEffect(() => {
    const dialog = dialogRef.current
    if (!dialog) return

    if (quiz && !dialog.open) {
      dialog.showModal()
    } else if (!quiz && dialog.open) {
      dialog.close()
    }
  }, [quiz])

  function closeQuiz() {
    dialogRef.current?.close()
    setQuiz(null)
    setResult(null)
    setAnalysis(null)
    setAnalysisError(null)
    setSubmitError(null)
    setAnswers({})
    setCurrentIndex(0)
  }

  async function handleGenerate() {
    setLoading(true)
    setError(null)
    setQuiz(null)
    setResult(null)
    setAnalysis(null)
    setAnalysisError(null)
    setSubmitError(null)
    setAnswers({})
    setCurrentIndex(0)

    try {
      const result = documentId
        ? await generatePdfQuiz(courseId, documentId)
        : materialId
          ? await generateQuiz(courseId, materialId)
          : await generateFinalQuiz(courseId)

      setQuiz(result)
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Не успеа генерирањето на квизот.',
      )
    } finally {
      setLoading(false)
    }
  }

  async function handleSubmit() {
    if (!quiz || submitting || result) return

    const allAnswered = quiz.questions.every(
      (q) => answers[q.questionId] !== undefined,
    )

    if (!allAnswered) {
      setSubmitError('Одговори на сите прашања пред да го завршиш тестот.')
      return
    }

    setSubmitting(true)
    setSubmitError(null)

    try {
      const submitted = await submitQuiz(
        quiz.quizId,
        quiz.questions.map((q) => ({
          questionId: q.questionId,
          selectedAnswerIndex: answers[q.questionId],
        })),
      )

      setResult(submitted)
      onQuizCompleted?.()

      // Automatically generate and persist the AI analysis.
      // Do not block the quiz result while Ollama is processing.
      setAnalyzing(true)
      setAnalysis(null)
      setAnalysisError(null)

      void analyzeQuizMistakes(submitted.attemptId)
        .then((response) => {
          setAnalysis(response)
        })
        .catch(() => {
          setAnalysisError(
            'AI анализата не е достапна во моментов. Можеш да се обидеш повторно.',
          )
        })
        .finally(() => {
          setAnalyzing(false)
        })
    } catch (err) {
      setSubmitError(
        err instanceof Error
          ? err.message
          : 'Не успеа оценувањето на тестот.',
      )
    } finally {
      setSubmitting(false)
    }
  }

  async function handleAnalyzeMistakes() {
    if (!result || analyzing || analysis) return

    setAnalyzing(true)
    setAnalysisError(null)

    try {
      const response = await analyzeQuizMistakes(result.attemptId)
      setAnalysis(response)
    } catch (err) {
      setAnalysisError(
        err instanceof Error
          ? err.message
          : 'Не успеа AI анализата на грешките.',
      )
    } finally {
      setAnalyzing(false)
    }
  }

  const question = quiz?.questions[currentIndex]
  const total = quiz?.questions.length ?? 0
  const answered = quiz
    ? quiz.questions.filter((q) => answers[q.questionId] !== undefined).length
    : 0
  const progress = total > 0 ? ((currentIndex + 1) / total) * 100 : 0

  return (
    <section className="quiz-panel">
      {!initialQuiz && (
<button
        type="button"
        onClick={handleGenerate}
        disabled={loading}
      >
        {loading
          ? 'Се генерира квиз...'
          : !materialId && !documentId
            ? 'Генерирај финален квиз'
            : 'Генерирај квиз'}
      </button>
      )}

      {error && <p role="alert">{error}</p>}

      <dialog
        ref={dialogRef}
        className="quiz-dialog"
        aria-label="Квиз"
        onClose={() => {
          setQuiz(null)
          setAnswers({})
          setCurrentIndex(0)
        }}
      >
        {quiz && question && (
          <div className="quiz-dialog-content">
            <header className="quiz-dialog-header">
              <div>
                <span className="quiz-dialog-eyebrow">AI STUDY MENTOR</span>
                <h2>{quiz.title}</h2>
              </div>

              <button
                type="button"
                className="quiz-dialog-close"
                onClick={closeQuiz}
                aria-label="Затвори квиз"
              >
                ×
              </button>
            </header>

            {result ? (
              <div className="quiz-dialog-question">
                <h3>Резултат од тестот</h3>
                <p>
                  <strong>{result.score}/{result.totalQuestions}</strong>
                  {' '}точни одговори —{' '}
                  <strong>{result.percentage.toFixed(1)}%</strong>
                </p>

                <div className="quiz-progress">
                  <div style={{ width: `${result.percentage}%` }} />
                </div>

                {result.questions.map((item, index) => (
                  <div
                    key={item.questionId}
                    style={{
                      marginTop: '20px',
                      padding: '16px',
                      border: '1px solid #d1d5db',
                      borderRadius: '12px',
                    }}
                  >
                    <h4>{index + 1}. {item.question}</h4>
                    <p>
                      {item.correct
                        ? 'Точен одговор'
                        : 'Неточен одговор'}
                    </p>
                    <p>
                      <strong>Твој одговор:</strong>{' '}
                      {item.options[item.selectedAnswerIndex]}
                    </p>
                    <p>
                      <strong>Точен одговор:</strong>{' '}
                      {item.options[item.correctAnswerIndex]}
                    </p>
                    <p>
                      <strong>Објаснување:</strong> {item.explanation}
                    </p>
                  </div>
                ))}

                <section
                  aria-label="AI анализа на грешките"
                  style={{ marginTop: '24px' }}
                >
                  <h3>AI анализа на резултатот</h3>

                  {!analysis && (
                    <button
                      type="button"
                      className="quiz-nav-primary"
                      onClick={handleAnalyzeMistakes}
                      disabled={analyzing}
                    >
                      {analyzing
                        ? 'Се анализираат грешките...'
                        : 'Анализирај ги грешките со AI'}
                    </button>
                  )}

                  {analysisError && (
                    <p role="alert">{analysisError}</p>
                  )}

                  {analysis && (
                    <div className="quiz-ai-analysis" aria-live="polite">
                      <p>{analysis.summary}</p>

                      {analysis.weakConcepts.length > 0 && (
                        <div className="quiz-ai-section">
                          <h4>Концепти за подобрување</h4>

                          <ul className="quiz-ai-concepts">
                            {analysis.weakConcepts.map((item, index) => (
                              <li key={`${item.concept}-${index}`}>
                                <div className="quiz-ai-concept-header">
                                  <strong>{item.concept}</strong>
                                  <span
                                    className={`quiz-ai-priority quiz-ai-priority-${item.priority.toLowerCase()}`}
                                  >
                                    {item.priority === 'HIGH'
                                      ? 'Висок приоритет'
                                      : item.priority === 'MEDIUM'
                                        ? 'Среден приоритет'
                                        : 'Низок приоритет'}
                                  </span>
                                </div>
                                <p>{item.reason}</p>
                              </li>
                            ))}
                          </ul>
                        </div>
                      )}

                      {analysis.recommendations.length > 0 && (
                        <div className="quiz-ai-section">
                          <h4>Препораки за учење</h4>
                          <ol className="quiz-ai-recommendations">
                            {analysis.recommendations.map((item, index) => (
                              <li key={index}>{item}</li>
                            ))}
                          </ol>
                        </div>
                      )}
                    </div>
                  )}
                </section>

                <footer className="quiz-dialog-footer">
                  <button
                    type="button"
                    className="quiz-nav-primary"
                    onClick={closeQuiz}
                  >
                    Затвори резултат
                  </button>
                </footer>
              </div>
            ) : (
              <>
                <div className="quiz-dialog-meta">
                  <span>Прашање {currentIndex + 1} од {total}</span>
                  <span>Одговорени: {answered}/{total}</span>
                </div>

                <div
                  className="quiz-progress"
                  role="progressbar"
                  aria-valuenow={currentIndex + 1}
                  aria-valuemin={0}
                  aria-valuemax={total}
                  aria-label="Напредок низ прашањата"
                >
                  <div style={{ width: `${progress}%` }} />
                </div>

                <div className="quiz-dialog-question">
                  <h3>{question.question}</h3>

                  <div className="quiz-options">
                    {question.options.map((option, optionIndex) => {
                      const selected =
                        answers[question.questionId] === optionIndex

                      return (
                        <label
                          key={`${question.questionId}-${optionIndex}`}
                          className={`quiz-option ${selected ? 'quiz-option-selected' : ''}`}
                        >
                          <input
                            type="radio"
                            name={`question-${question.questionId}`}
                            checked={selected}
                            onChange={() =>
                              setAnswers((previous) => ({
                                ...previous,
                                [question.questionId]: optionIndex,
                              }))
                            }
                          />
                          <span className="quiz-option-letter">
                            {String.fromCharCode(65 + optionIndex)}
                          </span>
                          <span>{option}</span>
                        </label>
                      )
                    })}
                  </div>
                </div>

                {submitError && <p role="alert">{submitError}</p>}

                <footer className="quiz-dialog-footer">
                  <button
                    type="button"
                    className="quiz-nav-secondary"
                    disabled={currentIndex === 0 || submitting}
                    onClick={() => setCurrentIndex((i) => i - 1)}
                  >
                    Претходно
                  </button>

                  {currentIndex < total - 1 ? (
                    <button
                      type="button"
                      className="quiz-nav-primary"
                      disabled={submitting}
                      onClick={() => setCurrentIndex((i) => i + 1)}
                    >
                      Следно
                    </button>
                  ) : (
                    <button
                      type="button"
                      className="quiz-nav-primary"
                      disabled={submitting || answered !== total}
                      onClick={handleSubmit}
                    >
                      {submitting ? 'Се оценува...' : 'Заврши тест'}
                    </button>
                  )}
                </footer>
              </>
            )}
          </div>
        )}
      </dialog>
    </section>
  )
}
