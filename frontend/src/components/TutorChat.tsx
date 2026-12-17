import {
  useEffect,
  useRef,
  useState,
  type FormEvent,
  type KeyboardEvent,
} from 'react'
import { useTranslation } from 'react-i18next'

import {
  createChatSession,
  deleteChatSession,
  getChatSession,
  getChatSessions,
  sendChatMessage,
  type ChatMessage,
  type ChatSession,
} from '../api/tutor'

type TutorChatProps = {
  courseId: string
}

export default function TutorChat({ courseId }: TutorChatProps) {
  const { t } = useTranslation()

  const [sessions, setSessions] = useState<ChatSession[]>([])
  const [activeSessionId, setActiveSessionId] = useState<string | null>(null)
  const [messages, setMessages] = useState<ChatMessage[]>([])
  const [question, setQuestion] = useState('')
  const [sending, setSending] = useState(false)
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  const messagesEndRef = useRef<HTMLDivElement | null>(null)
  const requestVersion = useRef(0)
  const operationLock = useRef(false)

  useEffect(() => {
    const version = ++requestVersion.current

    setLoading(true)
    setSessions([])
    setMessages([])
    setActiveSessionId(null)
    setError('')
    setQuestion('')

    async function loadSessions() {
      try {
        const result = await getChatSessions(courseId)

        if (requestVersion.current !== version) return

        setSessions(result)

        if (result.length > 0) {
          const detail = await getChatSession(
            courseId,
            result[0].id,
          )

          if (requestVersion.current !== version) return

          setActiveSessionId(detail.session.id)
          setMessages(detail.messages)
        }
      } catch {
        if (requestVersion.current === version) {
          setError('chatHistoryLoadError')
        }
      } finally {
        if (requestVersion.current === version) {
          setLoading(false)
        }
      }
    }

    void loadSessions()

    return () => {
      requestVersion.current++
    }
  }, [courseId])

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({
      behavior: 'smooth',
    })
  }, [messages, sending])

  async function refreshSessions() {
    const result = await getChatSessions(courseId)
    setSessions(result)
  }

  async function handleNewChat() {
    if (operationLock.current || loading) return

    operationLock.current = true
    setBusy(true)
    setError('')

    try {
      const session = await createChatSession(courseId)

      setSessions((previous) => [session, ...previous])
      setActiveSessionId(session.id)
      setMessages([])
      setQuestion('')
    } catch {
      setError('chatCreateError')
    } finally {
      setBusy(false)
      operationLock.current = false
    }
  }

  async function handleOpenSession(sessionId: string) {
    if (
      operationLock.current ||
      loading ||
      sessionId === activeSessionId
    ) {
      return
    }

    operationLock.current = true
    setBusy(true)
    setError('')

    try {
      const detail = await getChatSession(courseId, sessionId)

      setActiveSessionId(detail.session.id)
      setMessages(detail.messages)
      setQuestion('')
    } catch {
      setError('chatHistoryLoadError')
    } finally {
      setBusy(false)
      operationLock.current = false
    }
  }

  async function handleDeleteSession(sessionId: string) {
    if (operationLock.current || loading) return

    if (!window.confirm(t('chatDeleteConfirm'))) {
      return
    }

    operationLock.current = true
    setBusy(true)
    setError('')

    try {
      await deleteChatSession(courseId, sessionId)

      const remaining = sessions.filter(
        (session) => session.id !== sessionId,
      )

      setSessions(remaining)

      if (activeSessionId === sessionId) {
        setActiveSessionId(null)
        setMessages([])
        setQuestion('')

        if (remaining.length > 0) {
          const detail = await getChatSession(
            courseId,
            remaining[0].id,
          )

          setActiveSessionId(detail.session.id)
          setMessages(detail.messages)
        }
      }
    } catch {
      setError('chatDeleteError')
    } finally {
      setBusy(false)
      operationLock.current = false
    }
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    const trimmedQuestion = question.trim()

    if (
      !trimmedQuestion ||
      operationLock.current ||
      loading
    ) {
      return
    }

    operationLock.current = true
    setSending(true)
    setError('')

    const previousMessages = messages
    const previousQuestion = question

    let sessionId = activeSessionId

    try {
      if (!sessionId) {
        const session = await createChatSession(courseId)

        sessionId = session.id
        setActiveSessionId(session.id)
        setSessions((previous) => [session, ...previous])
        setMessages([])
      }

      const optimisticMessage: ChatMessage = {
        id: `pending-${Date.now()}`,
        role: 'USER',
        content: trimmedQuestion,
        sources: [],
        createdAt: new Date().toISOString(),
      }

      setMessages((previous) => [
        ...previous,
        optimisticMessage,
      ])
      setQuestion('')

      await sendChatMessage(
        courseId,
        sessionId,
        trimmedQuestion,
      )

      // Read saved messages from PostgreSQL.
      const detail = await getChatSession(courseId, sessionId)

      setMessages(detail.messages)
      await refreshSessions()
    } catch {
      setError('tutorAskError')
      setQuestion(previousQuestion)

      // Restore previously displayed messages.
      setMessages(previousMessages)
    } finally {
      setSending(false)
      operationLock.current = false
    }
  }

  function handleKeyDown(
    event: KeyboardEvent<HTMLTextAreaElement>,
  ) {
    if (event.key === 'Enter' && !event.shiftKey) {
      event.preventDefault()

      if (
        !sending &&
        !busy &&
        !loading &&
        question.trim()
      ) {
        event.currentTarget.form?.requestSubmit()
      }
    }
  }

  const disabled = loading || busy || sending

  return (
    <section className="course-detail-panel tutor-panel">
      <div className="tutor-heading">
        <div>
          <h2>{t('aiTutor')}</h2>
          <p>{t('aiTutorDescription')}</p>
        </div>

        <button
          type="button"
          className="primary-button"
          onClick={() => void handleNewChat()}
          disabled={disabled}
        >
          {t('newChat')}
        </button>
      </div>

      <div className="tutor-history-layout">
        <aside className="tutor-history">
          <h3>{t('chatHistory')}</h3>

          {loading ? (
            <p>{t('chatLoading')}</p>
          ) : sessions.length === 0 ? (
            <p className="tutor-history-empty">
              {t('noChatHistory')}
            </p>
          ) : (
            <ul className="tutor-session-list">
              {sessions.map((session) => (
                <li
                  key={session.id}
                  className={
                    session.id === activeSessionId
                      ? 'tutor-session-item active'
                      : 'tutor-session-item'
                  }
                >
                  <button
                    type="button"
                    className="tutor-session-open"
                    onClick={() =>
                      void handleOpenSession(session.id)
                    }
                    disabled={disabled}
                    title={session.title}
                  >
                    {session.title}
                  </button>

                  <button
                    type="button"
                    className="tutor-session-delete"
                    onClick={() =>
                      void handleDeleteSession(session.id)
                    }
                    disabled={disabled}
                    aria-label={`${t('deleteChat')}: ${session.title}`}
                    title={t('deleteChat')}
                  >
                    ×
                  </button>
                </li>
              ))}
            </ul>
          )}
        </aside>

        <div className="tutor-conversation">
          <div
            className="tutor-messages"
            role="log"
            aria-live="polite"
            aria-label={t('aiTutor')}
          >
            {loading ? (
              <div className="tutor-empty">
                <p>{t('chatLoading')}</p>
              </div>
            ) : messages.length === 0 ? (
              <div className="tutor-empty">
                <span>💬</span>
                <h3>{t('tutorWelcome')}</h3>
                <p>{t('tutorWelcomeDescription')}</p>
              </div>
            ) : (
              messages.map((message) => (
                <article
                  key={message.id}
                  className={`tutor-message tutor-message-${
                    message.role === 'USER'
                      ? 'user'
                      : 'assistant'
                  }`}
                >
                  <div className="tutor-message-label">
                    {message.role === 'USER'
                      ? t('you')
                      : t('aiTutor')}
                  </div>

                  <p className="tutor-message-content">
                    {message.content}
                  </p>

                  {message.sources?.length > 0 && (
                    <div className="tutor-sources">
                      <strong>{t('tutorSources')}</strong>

                      <ul>
                        {message.sources.map((source, index) => (
                          <li
                            key={`${source.documentId}-${source.pageNumber}-${index}`}
                          >
                            <span>
                              📄 {source.documentTitle}
                            </span>

                            <span>
                              {t('pageNumber', {
                                page: source.pageNumber,
                              })}
                            </span>

                            <span>
                              {t('sourceSimilarity', {
                                percent: Math.round(
                                  source.similarity * 100,
                                ),
                              })}
                            </span>
                          </li>
                        ))}
                      </ul>
                    </div>
                  )}
                </article>
              ))
            )}

            {sending && (
              <div className="tutor-thinking" role="status">
                <span className="tutor-spinner" />
                {t('tutorThinking')}
              </div>
            )}

            <div ref={messagesEndRef} />
          </div>

          {error && (
            <p className="dashboard-error" role="alert">
              {t(error)}
            </p>
          )}

          <form
            className="tutor-form"
            onSubmit={(event) => void handleSubmit(event)}
          >
            <label
              htmlFor="tutor-question"
              className="tutor-input-label"
            >
              {t('yourQuestion')}
            </label>

            <textarea
              id="tutor-question"
              value={question}
              onChange={(event) =>
                setQuestion(event.target.value)
              }
              onKeyDown={handleKeyDown}
              placeholder={t('tutorPlaceholder')}
              rows={3}
              maxLength={2000}
              disabled={disabled}
              required
            />

            <div className="tutor-form-footer">
              <span>{t('tutorInputHint')}</span>

              <button
                type="submit"
                className="primary-button"
                disabled={disabled || !question.trim()}
              >
                {sending
                  ? t('tutorThinking')
                  : t('sendQuestion')}
              </button>
            </div>
          </form>
        </div>
      </div>
    </section>
  )
}
