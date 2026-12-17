import { deleteDocument, getCourseDocuments, type CourseDocument } from '../api/documents'

import {
  useCallback,
  useEffect,
  useRef,
  useState,
  type ChangeEvent,
  type FormEvent,
} from 'react'
import { useTranslation } from 'react-i18next'
import { Link, useParams } from 'react-router-dom'

import { getCourses, type Course } from '../api/courses'

import {
  getMaterials,
  deleteMaterial,
  uploadDocument,
  type DocumentUploadResponse,
  type StudyMaterial,
} from '../api/materials'

import LanguageSwitcher from '../components/LanguageSwitcher'
import TutorChat from '../components/TutorChat'
import StudyCoachPanel from '../components/StudyCoachPanel'
import QuizPanel from '../components/QuizPanel'
import QuizHistory from '../components/QuizHistory'
import TextNoteForm from '../components/TextNoteForm'

const MAX_PDF_SIZE = 10 * 1024 * 1024

export default function CourseDetailPage() {
  const { t } = useTranslation()
  const { courseId } = useParams<{ courseId: string }>()

  const [quizHistoryRefresh, setQuizHistoryRefresh] = useState(0)

  const handleQuizCompleted = () => {
    setQuizHistoryRefresh((previous) => previous + 1)
  }

  const [course, setCourse] = useState<Course | null>(null)
  const [documents, setDocuments] = useState<CourseDocument[]>([])
  const [documentsLoading, setDocumentsLoading] = useState(false)
  const [documentsError, setDocumentsError] = useState(false)
  const [materials, setMaterials] = useState<StudyMaterial[]>([])
  const [activeSection, setActiveSection] =
    useState<'pdf' | 'notes' | 'tutor' | 'quizzes' | 'coach'>('pdf')


  const [loading, setLoading] = useState(true)
  const [uploading, setUploading] = useState(false)

  const [file, setFile] = useState<File | null>(null)

  const [error, setError] = useState('')
  const [uploadError, setUploadError] = useState('')

  const [uploadResult, setUploadResult] =
      useState<DocumentUploadResponse | null>(null)

  const fileInputRef = useRef<HTMLInputElement | null>(null)

  const [deletingMaterialId, setDeletingMaterialId] =
      useState<string | null>(null)

  const [deleteError, setDeleteError] = useState('')

  const [deletingDocumentId, setDeletingDocumentId] =
    useState<string | null>(null)

  async function handleDeleteDocument(document: CourseDocument) {
    if (!courseId || deletingDocumentId) return

    const confirmed = window.confirm(
      `Дали сигурно сакаш да го избришеш PDF документот "${document.title}"?`
    )

    if (!confirmed) return

    setDeletingDocumentId(document.id)
    setDeleteError('')

    try {
      await deleteDocument(courseId, document.id)

      setDocuments((previous) =>
        previous.filter((item) => item.id !== document.id)
      )
    } catch (error) {
      setDeleteError(
        error instanceof Error
          ? error.message
          : 'Неуспешно бришење на PDF документот.'
      )
    } finally {
      setDeletingDocumentId(null)
    }
  }


  async function handleDeleteMaterial(material: StudyMaterial) {
    if (!courseId || deletingMaterialId) return

    const confirmed = window.confirm(
      `Дали сигурно сакаш да го избришеш материјалот "${material.title}"?`
    )

    if (!confirmed) return

    setDeletingMaterialId(material.id)
    setDeleteError('')

    try {
      await deleteMaterial(courseId, material.id)

      setMaterials((previous) =>
        previous.filter((item) => item.id !== material.id)
      )
    } catch {
      setDeleteError('Не успеа бришењето на материјалот.')
    } finally {
      setDeletingMaterialId(null)
    }
  }

  const loadCourse = useCallback(async () => {
    if (!courseId) {
      setCourse(null)
      setError('courseNotFound')
      setLoading(false)
      return
    }

    setLoading(true)
    setError('')

    try {
      const [coursesResult, materialsResult] =
          await Promise.all([
            getCourses(),
            getMaterials(courseId),
          ])

      const currentCourse =
          coursesResult.find(
              (item) => item.id === courseId,
          ) ?? null

      setCourse(currentCourse)
      setMaterials(materialsResult)

      if (!currentCourse) {
        setError('courseNotFound')
      }
    } catch {
      setError('courseLoadError')
    } finally {
      setLoading(false)
    }
  }, [courseId])

  useEffect(() => {
    void loadCourse()
  }, [loadCourse])

  useEffect(() => {
    if (courseId && course?.id === courseId) {
      void loadDocuments(courseId)
    }
  }, [courseId, course?.id])

  function handleFileChange(
      event: ChangeEvent<HTMLInputElement>,
  ) {
    const selectedFile =
        event.target.files?.[0] ?? null

    setFile(selectedFile)
    setUploadError('')
    setUploadResult(null)
  }

  async function handleUpload(
      event: FormEvent<HTMLFormElement>,
  ) {
    event.preventDefault()

    setUploadError('')
    setUploadResult(null)

    if (!courseId || !file) {
      setUploadError('selectPdf')
      return
    }

    if (!file.name.toLowerCase().endsWith('.pdf')) {
      setUploadError('onlyPdf')
      return
    }

    if (file.size === 0) {
      setUploadError('emptyPdf')
      return
    }

    if (file.size > MAX_PDF_SIZE) {
      setUploadError('pdfTooLarge')
      return
    }

    setUploading(true)

    try {
      const result = await uploadDocument(
          courseId,
          file,
      )

      setUploadResult(result)
      setFile(null)

      await loadDocuments(courseId)

      if (fileInputRef.current) {
        fileInputRef.current.value = ''
      }
    } catch {
      setUploadError('pdfUploadError')
    } finally {
      setUploading(false)
    }
  }

  async function loadDocuments(courseId: string) {
    setDocumentsLoading(true)
    setDocumentsError(false)

    try {
      const result = await getCourseDocuments(courseId)
      setDocuments(result)
    } catch {
      setDocumentsError(true)
    } finally {
      setDocumentsLoading(false)
    }
  }

  return (
      <main className="dashboard-page">
        <header className="dashboard-header">
          <div className="dashboard-brand">
          <span className="dashboard-brand-icon">
            🎓
          </span>

            <strong>AI Study Mentor</strong>
          </div>

          <div className="dashboard-actions">
            <LanguageSwitcher />

            <Link
                className="course-back-link"
                to="/dashboard"
            >
              {t('backToDashboard')}
            </Link>
          </div>
        </header>

        <div className="dashboard-content">
          {loading ? (
              <p className="dashboard-status">
                {t('loadingCourse')}
              </p>
          ) : error ? (
              <section className="course-detail-panel">
                <p
                    className="dashboard-error"
                    role="alert"
                >
                  {t(error)}
                </p>

                <button
                    type="button"
                    className="primary-button"
                    onClick={() => void loadCourse()}
                >
                  {t('retry')}
                </button>
              </section>
          ) : course ? (
              <>
                {/* COURSE INFORMATION */}
                <section className="dashboard-welcome">
                  <p className="dashboard-eyebrow">
                    {t('courseDetails')}
                  </p>

                  <h1>{course.title}</h1>

                  <p>
                    {course.description?.trim() ||
                        t('noDescription')}
                  </p>
                </section>

                {/* COURSE NAVIGATION */}
                <nav
                  className="course-navbar"
                  aria-label="Навигација во курсот"
                >
                  {([
                    ['pdf', 'PDF документи'],
                    ['notes', 'Белешки'],
                    ['tutor', 'AI Tutor'],
                    ['quizzes', 'Квизови'],
                    ['coach', 'Study Coach'],
                  ] as const).map(([value, label]) => (
                    <button
                      key={value}
                      type="button"
                      className={
                        activeSection === value
                          ? 'course-nav-item active'
                          : 'course-nav-item'
                      }
                      aria-pressed={activeSection === value}
                      onClick={() => {
                        setActiveSection(value)
                      }}
                    >
                      {label}
                    </button>
                  ))}
                </nav>

                {/* PDF UPLOAD */}
                {activeSection === 'pdf' && (
                <section className="course-detail-panel">
                  <h2>{t('uploadPdf')}</h2>

                  <p className="course-detail-description">
                    {t('uploadPdfDescription')}
                  </p>

                  <form
                      className="pdf-upload-form"
                      onSubmit={handleUpload}
                  >
                    <label htmlFor="course-pdf-file">
                      {t('choosePdf')}
                    </label>

                    <input
                        ref={fileInputRef}
                        id="course-pdf-file"
                        type="file"
                        accept=".pdf,application/pdf"
                        onChange={handleFileChange}
                        disabled={uploading}
                    />

                    {file && (
                        <p className="selected-pdf">
                          {t('selectedFile')}: {file.name}
                        </p>
                    )}

                    <p className="pdf-hint">
                      {t('pdfMaxSize')}
                    </p>

                    {uploadError && (
                        <p
                            className="dashboard-error"
                            role="alert"
                        >
                          {t(uploadError)}
                        </p>
                    )}

                    <button
                        type="submit"
                        className="primary-button"
                        disabled={uploading || !file}
                    >
                      {uploading
                          ? t('processingPdf')
                          : t('uploadAndIndex')}
                    </button>
                  </form>

                  {uploadResult && (
                      <div
                          className="pdf-success"
                          role="status"
                      >
                        <strong>
                          {t('pdfIndexed')}
                        </strong>

                        <p>
                          {t('indexedChunks', {
                            count:
                            uploadResult.embeddedChunks,
                          })}
                        </p>

                        <p>
                          {t('documentId')}:{' '}
                          {uploadResult.documentId}
                        </p>
                      </div>
                  )}
                </section>

                )}

                {/* TEXT NOTES */}
                {activeSection === 'notes' && (
                <TextNoteForm
                  courseId={courseId!}
                  onSaved={async () => {
                    if (!courseId) return
                    const updated = await getMaterials(courseId)
                    setMaterials(updated)
                  }}
                />

                )}

                {/* UNIFIED STUDY MATERIALS */}
                {(activeSection === 'pdf' || activeSection === 'notes') && (
                <section className="course-detail-panel">
                  <h2>{activeSection === 'pdf' ? 'PDF документи' : 'Белешки'}</h2>



                  {documentsError &&
                    activeSection === 'pdf' && (
                      <p className="dashboard-error" role="alert">
                        Не успеа вчитувањето на PDF документите.
                      </p>
                    )}

                  {documentsLoading &&
                    activeSection === 'pdf' && (
                      <p className="dashboard-status">
                        Се вчитуваат PDF документите...
                      </p>
                    )}

                  <div className="materials-list">
                    {activeSection === 'pdf' &&
                      documents.map((document) => (
                        <article
                          key={`pdf-${document.id}`}
                          className="material-item"
                        >
                          <h3>{document.title}</h3>

                          <p>
                            <strong>PDF документ</strong>
                            {' · '}
                            {document.processingStatus === 'COMPLETED'
                              ? 'Индексиран'
                              : document.processingStatus === 'FAILED'
                                ? 'Неуспешна обработка'
                                : 'Во обработка'}
                          </p>

                          <p>
                            Индексирани делови: {document.chunkCount}
                          </p>

                          <button
                            type="button"
                            disabled={deletingDocumentId !== null}
                            onClick={() => void handleDeleteDocument(document)}
                          >
                            {deletingDocumentId === document.id
                              ? 'Се брише...'
                              : 'Избриши PDF'}
                          </button>
                        </article>
                      ))}

                    {activeSection === 'notes' &&
                      materials.map((material) => (
                        <article
                          key={`text-${material.id}`}
                          className="material-item"
                        >
                          <h3>{material.title}</h3>

                          <p>
                            <strong>Текстуален материјал</strong>
                          </p>

                          <p>
                            {material.content.length > 250
                              ? `${material.content.slice(0, 250)}...`
                              : material.content}
                          </p>



                          {deleteError && (
                            <p role="alert" style={{ color: 'crimson' }}>
                              {deleteError}
                            </p>
                          )}

                          <button
                            type="button"
                            disabled={deletingMaterialId !== null}
                            onClick={() => void handleDeleteMaterial(material)}
                          >
                            {deletingMaterialId === material.id
                              ? 'Се брише...'
                              : 'Избриши'}
                          </button>
                        </article>
                      ))}
                  </div>

                  {!documentsLoading &&
                    !documentsError &&
                    (activeSection === 'pdf'
                      ? documents.length === 0
                      : materials.length === 0) && (
                      <p className="dashboard-status">
                        {activeSection === 'pdf'
                          ? 'Нема PDF документи во овој курс.'
                          : 'Нема белешки во овој курс.'}
                      </p>
                    )}
                </section>

                )}

                {/* COURSE QUIZZES */}
                {activeSection === 'quizzes' && (
                  <section className="course-detail-panel">
                    <div className="course-quizzes-layout">
                      <div className="course-quizzes-main">
                    <h2>Квизови</h2>
                    <p className="course-detail-description">
                      Генерирај квиз од PDF документ или белешка
                      во овој курс.
                    </p>

                    <h3>Финален квиз</h3>
                    <p className="course-detail-description">
                      Провери го знаењето од сите PDF документи
                      во овој курс.
                    </p>

                    {documents.length === 0 ? (
                      <p className="dashboard-status">
                        Додади PDF документ за да генерираш финален квиз.
                      </p>
                    ) : (
                      <QuizPanel courseId={course.id} onQuizCompleted={handleQuizCompleted} />
                    )}

                    <h3>PDF документи</h3>

                    {documents.length === 0 ? (
                      <p className="dashboard-status">
                        Нема PDF документи.
                      </p>
                    ) : (
                      documents.map((document) => (
                        <div key={document.id}>
                          <h4>{document.title}</h4>
                          <QuizPanel
                            courseId={course.id}
                            documentId={document.id}
                            onQuizCompleted={handleQuizCompleted}
                          />
                        </div>
                      ))
                    )}

                    <h3>Белешки</h3>

                    {materials.length === 0 ? (
                      <p className="dashboard-status">
                        Нема белешки.
                      </p>
                    ) : (
                      materials.map((material) => (
                        <div key={material.id}>
                          <h4>{material.title}</h4>
                          <QuizPanel
                            courseId={course.id}
                            materialId={material.id}
                            onQuizCompleted={handleQuizCompleted}
                          />
                        </div>
                      ))
                    )}

                      </div>
                      <aside className="course-quizzes-sidebar">
                        <QuizHistory
                          courseId={course.id}
                          refreshSignal={quizHistoryRefresh}
                        />
                      </aside>
                    </div>
                  </section>
                )}

                {/* STUDY COACH */}
                {activeSection === 'coach' && (
                  <section className="course-detail-panel">
                    <StudyCoachPanel
                      key={course.id}
                      courseId={course.id}
                    />
                  </section>
                )}

                {/* AI TUTOR CHAT */}
                {activeSection === 'tutor' && (
                <TutorChat
                    key={course.id}
                    courseId={course.id}
                />
                )}
              </>
          ) : null}
        </div>
      </main>
  )
}
