import { useState, useEffect } from 'react'
import { useTranslation } from 'react-i18next'
import { CheckCircle, XCircle } from 'lucide-react'
import {
  generateQuiz,
  generatePdfQuiz,
  generateFinalQuiz,
  submitQuiz,
  analyzeQuizMistakes,
  type QuizResponse,
  type QuizResultResponse,
  type QuizReviewResponse,
  type AiMistakeAnalysisResponse,
} from '../api/quiz'
import { Modal, Busy, Failure, Score } from './Shared'
import './QuizPanel.css'

type Props = {
  courseId: string
  materialId?: string
  documentId?: string
  initialQuiz?: QuizResponse
  onQuizCompleted?: () => void
}
export default function QuizPanel({
  courseId,
  materialId,
  documentId,
  initialQuiz,
  onQuizCompleted,
}: Props) {
  const { t } = useTranslation()
  const [quiz, setQuiz] = useState(initialQuiz)
  const [open, show] = useState(!!initialQuiz)
  const [busy, setBusy] = useState(false)
  const [error, fail] = useState<unknown>()
  const [index, go] = useState(0)
  const [answers, answer] = useState<Record<string, number>>({})
  const [result, setResult] = useState<QuizResultResponse>()
  async function generate() {
    setBusy(true)
    fail(null)
    try {
      const q = documentId
        ? await generatePdfQuiz(courseId, documentId)
        : materialId
          ? await generateQuiz(courseId, materialId)
          : await generateFinalQuiz(courseId)
      setQuiz(q)
      show(true)
      go(0)
      answer({})
      setResult(undefined)
    } catch (err) {
      fail(err)
    } finally {
      setBusy(false)
    }
  }
  async function submit() {
    if (!quiz || busy || result) return
    setBusy(true)
    fail(null)
    try {
      const r = await submitQuiz(
        quiz.quizId,
        quiz.questions.map((q) => ({
          questionId: q.questionId,
          selectedAnswerIndex: answers[q.questionId],
        })),
        quiz.quizId,
      )
      setResult(r)
      onQuizCompleted?.()
    } catch (err) {
      fail(err)
    } finally {
      setBusy(false)
    }
  }
  const q = quiz?.questions[index]
  const count = Object.keys(answers).length
  return (
    <div className="actions">
      {quiz && (
        <button onClick={() => show(true)} disabled={busy}>
          {t(result ? 'review' : 'resume')}
        </button>
      )}
      {!initialQuiz && (!quiz || result) && (
        <button disabled={busy} onClick={() => void generate()}>
          {busy ? <Busy label="generating" /> : t('generate')}
        </button>
      )}
      {!open && !!error && <Failure error={error} />}
      {quiz && q && open && (
        <Modal title={quiz.title} locked={busy} close={() => show(false)}>
          {result ? (
            <Review result={result} automatic />
          ) : (
            <section className="stack">
              <div className="row">
                <small>
                  {t('answered')} {count}/{quiz.questions.length}
                </small>
                <progress value={count} max={quiz.questions.length} />
              </div>
              <div className="actions">
                {quiz.questions.map((item, i) => (
                  <button
                    key={item.questionId}
                    className={
                      index === i
                        ? ''
                        : answers[item.questionId] !== undefined
                          ? 'answered'
                          : 'secondary'
                    }
                    aria-current={i === index ? 'step' : undefined}
                    onClick={() => go(i)}
                  >
                    {i + 1}
                  </button>
                ))}
              </div>
              <fieldset>
                <legend>{q.question}</legend>
                {q.options.map((option, i) => (
                  <label key={i} className="option">
                    <input
                      type="radio"
                      name="choice"
                      checked={answers[q.questionId] === i}
                      disabled={busy}
                      onChange={() => answer({ ...answers, [q.questionId]: i })}
                    />
                    {option}
                  </label>
                ))}
              </fieldset>
              {!!error && <Failure error={error} />}
              <div className="row">
                <button
                  className="secondary"
                  disabled={!index || busy}
                  onClick={() => go(index - 1)}
                >
                  {t('previous')}
                </button>
                {index < quiz.questions.length - 1 ? (
                  <button onClick={() => go(index + 1)}>{t('next')}</button>
                ) : (
                  <button
                    disabled={busy || count !== quiz.questions.length}
                    onClick={() => void submit()}
                  >
                    {busy ? <Busy /> : t('submit')}
                  </button>
                )}
              </div>
            </section>
          )}
        </Modal>
      )}
    </div>
  )
}

export function Review({
  result,
  automatic = false,
}: {
  result: QuizResultResponse | QuizReviewResponse
  automatic?: boolean
}) {
  const { t } = useTranslation()
  return (
    <section className="stack">
      <div className="row">
        <div>
          <h3>{t('result')}</h3>
          {result.score} / {result.totalQuestions} {t('correct')}
        </div>
        <Score value={(100 * result.score) / result.totalQuestions} />
      </div>
      <Analysis
        key={result.attemptId}
        id={result.attemptId}
        automatic={automatic}
      />
      {result.questions.map((q, i) => (
        <article className="item" key={q.questionId}>
          <h3>
            {i + 1}. {q.question}
          </h3>
          {q.options.map((o, j) => (
            <div
              className={
                j === q.correctAnswerIndex
                  ? 'right'
                  : j === q.selectedAnswerIndex
                    ? 'wrong'
                    : 'answer'
              }
              key={j}
            >
              {o}{' '}
              {j === q.correctAnswerIndex ? (
                <CheckCircle aria-label={t('correct')} />
              ) : j === q.selectedAnswerIndex ? (
                <XCircle aria-label={t('wrong')} />
              ) : null}
              {j === q.selectedAnswerIndex && <small>{t('selected')}</small>}
            </div>
          ))}
          <p>{q.explanation}</p>
        </article>
      ))}
    </section>
  )
}
const pending = new Map<string, Promise<AiMistakeAnalysisResponse>>()
function Analysis({ id, automatic }: { id: string; automatic: boolean }) {
  const { t } = useTranslation()
  const [data, setData] = useState<AiMistakeAnalysisResponse>()
  const [error, fail] = useState<unknown>()
  const [run, request] = useState(automatic)
  useEffect(() => {
    if (!run) return
    let active = true
    const task =
      pending.get(id) ??
      analyzeQuizMistakes(id).finally(() => pending.delete(id))
    pending.set(id, task)
    task
      .then((v) => {
        if (active) setData(v)
      })
      .catch((e) => {
        if (active) fail(e)
      })
      .finally(() => {
        if (active) request(false)
      })
    return () => {
      active = false
    }
  }, [id, run])
  return (
    <div className="tint stack">
      <h3>{t('analysis')}</h3>
      {!!error && <Failure error={error} />}
      {data ? (
        <>
          <p>{data.summary}</p>
          {data.weakConcepts.map((v, i) => (
            <div key={i}>
              <strong>{v.concept}</strong> · {t(v.priority)}
              <p>{v.reason}</p>
            </div>
          ))}
          {data.recommendations.map((v, i) => (
            <div key={i}>{v}</div>
          ))}
        </>
      ) : run ? (
        <Busy label="generating" />
      ) : (
        <button
          onClick={() => {
            fail(null)
            request(true)
          }}
        >
          {t(error ? 'retry' : 'analyze')}
        </button>
      )}
    </div>
  )
}
