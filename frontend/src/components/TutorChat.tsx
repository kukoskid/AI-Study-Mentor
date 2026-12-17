import { useState, useEffect, useRef, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { Send, Trash2, Plus, BookOpen, MessagesSquare } from 'lucide-react'
import {
  createChatSession,
  getChatSessions,
  getChatSession,
  sendChatMessage,
  deleteChatSession,
  type ChatSession,
  type ChatMessage,
  type TutorSource,
} from '../api/tutor'
import { Busy, Failure, Modal } from './Shared'

// A small text-only Markdown subset. Never create HTML, external images or links from a model response.
export function Answer({
  text,
  sources,
}: {
  text: string
  sources: TutorSource[]
}) {
  const { t } = useTranslation()
  return (
    <div className="copy">
      {text
        .split(/(\*\*[^*]+\*\*|`[^`]+`)/g)
        .map((part, i) =>
          i % 2 ? (
            part.startsWith('**') ? (
              <strong key={i}>{part.slice(2, -2)}</strong>
            ) : (
              <code key={i}>{part.slice(1, -1)}</code>
            )
          ) : (
            part
          ),
        )}
      {!!sources.length && (
        <details>
          <summary>
            {t('tutorSources')} · {sources.length}
          </summary>
          {sources.map((s, i) => (
            <p key={i}>
              <BookOpen /> {s.documentTitle} ·{' '}
              {t('pageNumber', { page: s.pageNumber })} ·{' '}
              {t('sourceSimilarity', {
                percent: Math.round(s.similarity * 100),
              })}
            </p>
          ))}
        </details>
      )}
    </div>
  )
}

export default function TutorChat({ courseId }: { courseId: string }) {
  const { t } = useTranslation()
  const [sessions, setSessions] = useState<ChatSession[]>([])
  const [id, select] = useState<string>()
  const [messages, setMessages] = useState<ChatMessage[]>([])
  const [question, type] = useState('')
  const [sending, send] = useState(false)
  const [busy, setBusy] = useState(true)
  const [error, fail] = useState<unknown>()
  const [target, choose] = useState<ChatSession>()
  const feed = useRef<HTMLDivElement>(null)
  const locked = sending || busy
  useEffect(() => {
    let active = true
    queueMicrotask(async () => {
      if (!active) return
      try {
        const list = await getChatSessions(courseId)
        if (!active) return
        setSessions(list)
        if (list.length) {
          const detail = await getChatSession(courseId, list[0].id)
          if (active) {
            select(detail.session.id)
            setMessages(detail.messages)
          }
        }
      } catch (e) {
        if (active) fail(e)
      } finally {
        if (active) setBusy(false)
      }
    })
    return () => {
      active = false
    }
  }, [courseId])
  useEffect(() => {
    const el = feed.current
    if (el) el.scrollTop = el.scrollHeight
  }, [messages, sending])
  async function open(key?: string) {
    if (locked) return
    fail(null)
    setBusy(true)
    try {
      const list = key ? (await getChatSession(courseId, key)).messages : []
      select(key)
      setMessages(list)
      type('')
    } catch (e) {
      fail(e)
    } finally {
      setBusy(false)
    }
  }
  async function remove() {
    if (!target) return
    setBusy(true)
    fail(null)
    try {
      await deleteChatSession(courseId, target.id)
      setSessions(sessions.filter((s) => s.id !== target.id))
      if (id === target.id) {
        select(undefined)
        setMessages([])
        type('')
      }
    } catch (e) {
      fail(e)
    } finally {
      setBusy(false)
      choose(undefined)
    }
  }
  async function submit(e: FormEvent) {
    e.preventDefault()
    const q = question.trim()
    if (!q || locked) return
    send(true)
    fail(null)
    try {
      const session = id
        ? sessions.find((s) => s.id === id)
        : await createChatSession(courseId)
      if (!session) throw Error()
      if (!id) {
        select(session.id)
        setSessions([session, ...sessions])
      }
      const reply = await sendChatMessage(courseId, session.id, q)
      setMessages([
        ...messages,
        {
          role: 'USER',
          content: q,
          sources: [],
          createdAt: new Date().toISOString(),
          id: 'q-' + reply.id,
        },
        reply,
      ])
      setSessions([
        { ...session, title: messages.length ? session.title : q.slice(0, 80) },
        ...sessions.filter((s) => s.id !== session.id),
      ])
      type('')
    } catch (err) {
      fail(err)
    } finally {
      send(false)
    }
  }
  return (
    <div className="chat card">
      <aside className="stack">
        <button disabled={locked} onClick={() => void open()}>
          <Plus />
          {t('newChat')}
        </button>
        <small>{t('chatHistory')}</small>
        <div className="threads">
          {sessions.map((s) => (
            <div
              key={s.id}
              className={'thread ' + (id === s.id ? 'chosen' : '')}
            >
              <button
                className="ghost"
                disabled={locked}
                aria-pressed={id === s.id}
                onClick={() => void open(s.id)}
              >
                {s.title}
              </button>
              <button
                className="ghost danger"
                disabled={locked}
                aria-label={t('deleteChat') + ' ' + s.title}
                onClick={() => choose(s)}
              >
                <Trash2 />
              </button>
            </div>
          ))}
        </div>
      </aside>
      <section className="stack">
        <h2>
          <MessagesSquare />
          {t('aiTutor')}
        </h2>
        <div
          className="feed"
          ref={feed}
          role="log"
          aria-label={t('chatHistory')}
        >
          {busy ? (
            <Busy />
          ) : (
            !messages.length &&
            !sending && (
              <div className="empty">
                <BookOpen />
                <h3>{t('tutorWelcome')}</h3>
                <p>{t('tutorWelcomeDescription')}</p>
              </div>
            )
          )}
          {messages.map((m) => (
            <article key={m.id} className={'bubble ' + m.role}>
              <small>{t(m.role === 'USER' ? 'you' : 'aiTutor')}</small>
              <Answer text={m.content} sources={m.sources} />
            </article>
          ))}
          {sending && (
            <>
              <div className="bubble USER">{question}</div>
              <Busy label="tutorThinking" />
            </>
          )}
        </div>
        {!!error && <Failure error={error} />}
        <form onSubmit={submit}>
          <div className="composer">
            <textarea
              aria-label={t('yourQuestion')}
              required
              maxLength={2000}
              placeholder={t('tutorPlaceholder')}
              value={question}
              onChange={(e) => type(e.target.value)}
              disabled={locked}
              onKeyDown={(e) => {
                if (
                  e.key === 'Enter' &&
                  !e.shiftKey &&
                  !e.nativeEvent.isComposing
                ) {
                  e.preventDefault()
                  e.currentTarget.form?.requestSubmit()
                }
              }}
            />
            <button
              aria-label={t('sendQuestion')}
              disabled={locked || !question.trim()}
            >
              <Send />
            </button>
          </div>
          <small>{t('tutorInputHint')}</small>
        </form>
      </section>
      {target && (
        <Modal
          title={t('deleteChat')}
          locked={busy}
          close={() => choose(undefined)}
        >
          <p>{t('chatDeleteConfirm')}</p>
          <button className="red" disabled={busy} onClick={() => void remove()}>
            {t('delete')}
          </button>
        </Modal>
      )}
    </div>
  )
}
