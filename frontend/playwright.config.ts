import { defineConfig } from '@playwright/test'
if (!/^http:\/\/127\.0\.0\.1:\d+$/.test(process.env.E2E_API ?? ''))
  throw Error('Use scripts/check.sh browser with a disposable database')
export default defineConfig({
  testDir: 'e2e',
  timeout: 90000,
  workers: 1,
  use: {
    actionTimeout: 10000,
    baseURL: 'http://127.0.0.1:5197',
    screenshot: 'only-on-failure',
  },
  webServer: {
    command: 'npm run dev -- --host 127.0.0.1 --port 5197 --strictPort',
    url: 'http://127.0.0.1:5197',
    reuseExistingServer: false,
  },
})
