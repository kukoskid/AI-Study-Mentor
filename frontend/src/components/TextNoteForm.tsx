import { useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { createMaterial, type StudyMaterial } from '../api/materials'
import { Busy, Failure } from './Shared'
export default function TextNoteForm({
  courseId,
  onSaved,
  locked,
}: {
  courseId: string
  onSaved: (n: StudyMaterial) => void
  locked: boolean
}) {
  const { t } = useTranslation()
  const [busy, setBusy] = useState(false)
  const [error, fail] = useState<unknown>()
  async function save(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    const form = e.currentTarget
    const data = new FormData(form)
    setBusy(true)
    fail(null)
    try {
      const note = await createMaterial(
        courseId,
        String(data.get('title')).trim(),
        String(data.get('content')).trim(),
      )
      onSaved(note)
      form.reset()
    } catch (err) {
      fail(err)
    } finally {
      setBusy(false)
    }
  }
  return (
    <form className="card stack" onSubmit={save}>
      <h3>{t('addTextNote')}</h3>
      <label>
        {t('noteTitle')}
        <input required maxLength={255} name="title" disabled={busy} />
      </label>
      <label>
        {t('noteContent')}
        <textarea
          required
          rows={8}
          maxLength={50000}
          name="content"
          disabled={busy}
        />
      </label>
      {!!error && <Failure error={error} />}
      <button disabled={busy || locked}>
        {busy ? <Busy label="savingNote" /> : t('saveNote')}
      </button>
    </form>
  )
}
