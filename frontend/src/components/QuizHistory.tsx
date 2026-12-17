import { useState, useEffect } from 'react'
import { useTranslation } from 'react-i18next'
import { RefreshCw } from 'lucide-react'
import {
  getQuizHistory,
  getQuizReview,
  type QuizHistoryItem,
  type QuizReviewResponse,
} from '../api/quiz'
import { Busy, Failure, Modal } from './Shared'
import { Review } from './QuizPanel'
import './QuizHistory.css'
export default function QuizHistory({
  courseId,
  refreshSignal,
}: {
  courseId: string
  refreshSignal: number
}) {
  const { t } = useTranslation()
  const [items, setItems] = useState<QuizHistoryItem[]>()
  const [revision, reload] = useState(0)
  const [review, setReview] = useState<QuizReviewResponse>()
  const [busy, setBusy] = useState(false)
  const [error, fail] = useState<unknown>()
  useEffect(() => {
    let active = true
    queueMicrotask(() => {
      if (active)
        getQuizHistory(courseId)
          .then((v) => {
            if (active) {
              setItems(v)
              fail(null)
            }
          })
          .catch((e) => {
            if (active) fail(e)
          })
    })
    return () => {
      active = false
    }
  }, [courseId, refreshSignal, revision])
  async function open(id: string) {
    setBusy(true)
    fail(null)
    try {
      setReview(await getQuizReview(id))
    } catch (e) {
      fail(e)
    } finally {
      setBusy(false)
    }
  }
  return (
    <section className="stack card">
      <div className="row">
        <h3>{t('history')}</h3>
        <button
          className="ghost"
          aria-label={t('refresh')}
          onClick={() => {
            setItems(undefined)
            reload((v) => v + 1)
          }}
        >
          <RefreshCw />
        </button>
      </div>
      {!!error && <Failure error={error} />}
      {(busy || (!items && !error)) && <Busy />}
      {items?.length === 0 && <p>{t('emptyHistory')}</p>}
      {items?.map((item) => (
        <button
          className="history"
          key={item.attemptId}
          disabled={busy}
          onClick={() => void open(item.attemptId)}
        >
          <span>
            {item.quizTitle}
            <small>
              {new Date(item.submittedAt).toLocaleString(t('dateLocale'))}
            </small>
          </span>
          <strong>{Math.round(item.percentage)}%</strong>
        </button>
      ))}
      {review && (
        <Modal title={review.quizTitle} close={() => setReview(undefined)}>
          <Review result={review} />
        </Modal>
      )}
    </section>
  )
}
