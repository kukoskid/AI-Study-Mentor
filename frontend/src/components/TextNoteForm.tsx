import { useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { createMaterial } from '../api/materials'

type TextNoteFormProps = {
  courseId: string
  onSaved: () => Promise<void>
}

export default function TextNoteForm({
  courseId,
  onSaved,
}: TextNoteFormProps) {
  const { t } = useTranslation()

  const [title, setTitle] = useState('')
  const [content, setContent] = useState('')
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState(false)
  const [success, setSuccess] = useState(false)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    const trimmedTitle = title.trim()
    const trimmedContent = content.trim()

    if (!trimmedTitle || !trimmedContent || saving) return

    setSaving(true)
    setError(false)
    setSuccess(false)

    try {
      await createMaterial(courseId, trimmedTitle, trimmedContent)

      setTitle('')
      setContent('')
      setSuccess(true)

      await onSaved()
    } catch {
      setError(true)
    } finally {
      setSaving(false)
    }
  }

  return (
    <section className="course-detail-panel">
      <h2>{t('addTextNote')}</h2>

      <p className="course-detail-description">
        {t('addTextNoteDescription')}
      </p>

      <form className="text-note-form" onSubmit={handleSubmit}>
        <label htmlFor="note-title">
          {t('noteTitle')}
        </label>

        <input
          id="note-title"
          type="text"
          value={title}
          onChange={(event) => setTitle(event.target.value)}
          placeholder={t('noteTitlePlaceholder')}
          maxLength={255}
          disabled={saving}
          required
        />

        <label htmlFor="note-content">
          {t('noteContent')}
        </label>

        <textarea
          id="note-content"
          value={content}
          onChange={(event) => setContent(event.target.value)}
          placeholder={t('noteContentPlaceholder')}
          rows={8}
          disabled={saving}
          required
        />

        {error && (
          <p className="dashboard-error" role="alert">
            {t('noteSaveError')}
          </p>
        )}

        {success && (
          <p className="pdf-success" role="status">
            {t('noteSaved')}
          </p>
        )}

        <button
          type="submit"
          className="primary-button"
          disabled={saving || !title.trim() || !content.trim()}
        >
          {saving ? t('savingNote') : t('saveNote')}
        </button>
      </form>
    </section>
  )
}
