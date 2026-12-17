import {
  useState,
  type Dispatch,
  type SetStateAction,
  type FormEvent,
} from 'react'
import { useTranslation } from 'react-i18next'
import { Trash2, FileText, UploadCloud, NotebookPen } from 'lucide-react'
import { deleteDocument, type CourseDocument } from '../api/documents'
import {
  deleteMaterial,
  uploadDocument,
  type StudyMaterial,
} from '../api/materials'
import { Busy, Failure, Modal } from './Shared'
import TextNoteForm from './TextNoteForm'
type Props = {
  pdf: boolean
  id: string
  docs: CourseDocument[]
  notes: StudyMaterial[]
  setDocs: Dispatch<SetStateAction<CourseDocument[]>>
  setNotes: Dispatch<SetStateAction<StudyMaterial[]>>
}
export default function Library({
  pdf,
  id,
  docs,
  notes,
  setDocs,
  setNotes,
}: Props) {
  const { t } = useTranslation()
  const [error, fail] = useState<unknown>()
  const [busy, setBusy] = useState(false)
  const [notice, notify] = useState('')
  const [target, choose] = useState<CourseDocument | StudyMaterial>()
  async function upload(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    const form = e.currentTarget
    const file = new FormData(form).get('file')
    notify('')
    fail(null)
    if (!(file instanceof File) || !file.name) return fail('selectPdf')
    if (!file.name.toLowerCase().endsWith('.pdf')) return fail('onlyPdf')
    if (!file.size) return fail('emptyPdf')
    if (file.size > 10485760) return fail('pdfTooLarge')
    setBusy(true)
    try {
      const result = await uploadDocument(id, file)
      setDocs((current) => [
        {
          id: result.documentId,
          title: file.name,
          processingStatus: 'COMPLETED',
          chunkCount: result.embeddedChunks,
        },
        ...current,
      ])
      form.reset()
      notify('pdfIndexed')
    } catch (err) {
      fail(err)
    } finally {
      setBusy(false)
    }
  }
  async function remove() {
    if (!target) return
    setBusy(true)
    notify('')
    fail(null)
    try {
      if (pdf) {
        await deleteDocument(id, target.id)
        setDocs((current) => current.filter((d) => d.id !== target.id))
      } else {
        await deleteMaterial(id, target.id)
        setNotes((current) => current.filter((n) => n.id !== target.id))
      }
      notify('deleted')
    } catch (err) {
      fail(err)
    } finally {
      setBusy(false)
      choose(undefined)
    }
  }
  const list = pdf ? docs : notes
  return (
    <div className="columns">
      <section className="stack">
        <h2>
          {t(pdf ? 'pdf' : 'notes')} <small>{list.length}</small>
        </h2>
        {notice && (
          <p className="success" role="status">
            {t(notice)}
          </p>
        )}
        {!!error && <Failure error={error} />}
        {!list.length && (
          <div className="empty">
            {pdf ? <FileText /> : <NotebookPen />}
            <p>{t(pdf ? 'emptyDocs' : 'emptyNotes')}</p>
          </div>
        )}
        {list.map((item) => (
          <article className="card" key={item.id}>
            <div className="row">
              <h3>
                {pdf ? <FileText /> : <NotebookPen />}
                {item.title}
              </h3>
              <button
                className="ghost danger"
                disabled={busy}
                aria-label={t('delete') + ' ' + item.title}
                onClick={() => choose(item)}
              >
                <Trash2 />
              </button>
            </div>
            {'content' in item ? (
              <details>
                <summary>{t('read')}</summary>
                <p className="copy">{item.content}</p>
              </details>
            ) : (
              <p>
                <span className="tag">{t(item.processingStatus)}</span>{' '}
                {t('indexedChunks', { count: item.chunkCount })}
              </p>
            )}
          </article>
        ))}
      </section>
      {pdf ? (
        <form className="card stack" onSubmit={upload}>
          <UploadCloud />
          <h3>{t('uploadPdf')}</h3>
          <label>
            {t('choosePdf')}
            <input
              name="file"
              type="file"
              accept="application/pdf,.pdf"
              required
              disabled={busy}
            />
          </label>
          <small>{t('pdfLimits')}</small>
          <button disabled={busy}>
            {busy ? <Busy label="processingPdf" /> : t('uploadAndIndex')}
          </button>
        </form>
      ) : (
        <TextNoteForm
          courseId={id}
          locked={busy}
          onSaved={(note) => {
            setNotes((current) => [note, ...current])
            notify('noteSaved')
            fail(null)
          }}
        />
      )}
      {target && (
        <Modal
          locked={busy}
          title={t('delete')}
          close={() => choose(undefined)}
        >
          <p>{target.title}</p>
          <p>{t('deleteConfirm')}</p>
          <div className="row">
            <button
              className="secondary"
              disabled={busy}
              onClick={() => choose(undefined)}
            >
              {t('cancel')}
            </button>
            <button
              className="red"
              disabled={busy}
              onClick={() => void remove()}
            >
              {t('delete')}
            </button>
          </div>
        </Modal>
      )}
    </div>
  )
}
