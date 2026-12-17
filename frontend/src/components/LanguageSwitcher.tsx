import { useTranslation } from 'react-i18next'

export default function LanguageSwitcher() {
  const { i18n, t } = useTranslation()

  function changeLanguage(language: 'mk' | 'en') {
    void i18n.changeLanguage(language)
    localStorage.setItem('ai-study-mentor-language', language)
    document.documentElement.lang = language
  }

  const currentLanguage = i18n.resolvedLanguage ?? i18n.language

  return (
    <div className="language-switcher" role="group" aria-label={t('language')}>
      <button
        type="button"
        className={currentLanguage === 'mk' ? 'active' : ''}
        onClick={() => changeLanguage('mk')}
        aria-pressed={currentLanguage === 'mk'}
      >
        MK
      </button>
      <button
        type="button"
        className={currentLanguage === 'en' ? 'active' : ''}
        onClick={() => changeLanguage('en')}
        aria-pressed={currentLanguage === 'en'}
      >
        EN
      </button>
    </div>
  )
}
