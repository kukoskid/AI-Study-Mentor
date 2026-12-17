import '@fontsource-variable/manrope'

import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './i18n'
import './index.css'
import App from './App'

document.documentElement.lang =
  localStorage.getItem('ai-study-mentor-language') === 'en' ? 'en' : 'mk'

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <App />
  </StrictMode>,
)
