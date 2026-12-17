import { useEffect, useRef, type ReactNode } from 'react'
import { useTranslation } from 'react-i18next'
import { X } from 'lucide-react'
import { ApiError } from '../api/client'
export function Failure({ error }: { error: unknown }) {
  const { t } = useTranslation()
  const status = error instanceof ApiError ? error.status : 0
  return (
    <p role="alert">
      {t(typeof error === 'string' ? error : 'error' + status, {
        defaultValue: t('error0'),
      })}
    </p>
  )
}
export function Busy({ label = 'loading' }: { label?: string }) {
  const { t } = useTranslation()
  return (
    <span className="busy" role="status">
      <i />
      {t(label)}
    </span>
  )
}
export function Modal({
  title,
  close,
  children,
  locked = false,
}: {
  title: string
  close: () => void
  children: ReactNode
  locked?: boolean
}) {
  const ref = useRef<HTMLDialogElement>(null)
  const { t } = useTranslation()
  useEffect(() => {
    const el = ref.current
    el?.showModal()
    return () => el?.close()
  }, [])
  return (
    <dialog
      aria-label={title}
      ref={ref}
      onCancel={(e) => {
        e.preventDefault()
        if (!locked) close()
      }}
    >
      <div className="row">
        <h2>{title}</h2>
        <button
          className="ghost"
          disabled={locked}
          aria-label={t('close')}
          onClick={close}
        >
          <X />
        </button>
      </div>
      {children}
    </dialog>
  )
}
export function Score({ value }: { value: number }) {
  return (
    <strong
      className="score"
      style={{
        background: 'conic-gradient(var(--green) ' + value + '%,#e1ece9 0)',
      }}
    >
      <span>{Math.round(value)}%</span>
    </strong>
  )
}
