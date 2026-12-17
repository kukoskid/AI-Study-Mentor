import { test, expect } from '@playwright/test'

function pdf(text: string) {
  const stream = 'BT /F1 14 Tf 80 600 Td (' + text + ') Tj ET'
  const objects = [
    '<< /Type /Catalog /Pages 2 0 R >>',
    '<< /Type /Pages /Kids [3 0 R] /Count 1 >>',
    '<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>',
    '<< /Length ' + stream.length + ' >>\nstream\n' + stream + '\nendstream',
    '<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>',
  ]
  let out = '%PDF-1.4\n',
    xref = 'xref\n0 6\n0000000000 65535 f \n'
  objects.forEach((item, i) => {
    xref += String(out.length).padStart(10, '0') + ' 00000 n \n'
    out += i + 1 + ' 0 obj\n' + item + '\nendobj\n'
  })
  return Buffer.from(
    out +
      xref +
      'trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n' +
      out.length +
      '\n%%EOF',
  )
}

test('student learning cycle with real API and isolated model fixture', async ({
  page,
}, info) => {
  const button = (name: string) =>
    page.getByRole('button', { name, exact: true })
  const click = (name: string) => button(name).click({ timeout: 8000 })
  const label = (name: string) => page.getByLabel(name, { exact: true })
  const shot = async (name: string) => {
    for (const width of [1440, 820, 390]) {
      await page.setViewportSize({ width, height: 900 })
      await page.evaluate(() => document.fonts.ready)
      await expect
        .poll(() =>
          page.evaluate(
            () => document.documentElement.scrollWidth <= innerWidth,
          ),
        )
        .toBe(true)
      await page.screenshot({
        animations: 'disabled',
        path: info.outputPath(name + '-' + width + '.png'),
        fullPage: name !== 'quiz',
      })
    }
    await page.setViewportSize({ width: 1280, height: 900 })
  }
  const errors: string[] = []
  page.on('pageerror', (e) => errors.push(e.message))
  const email = 'test' + Date.now() + '@example.org'
  const password = 'Example-only-1234'
  await page.goto('/dashboard')
  await expect(page).toHaveURL(/login/)
  await click('EN')
  await shot('login')
  await page.getByRole('link', { name: 'Sign up' }).click()
  await label('Full name').fill('Ana Petrova')
  await label('Email').fill(email)
  await label('Password').fill(password)
  await label('Confirm password').fill('mismatch')
  await click('Sign up')
  await expect(page.getByRole('alert')).toContainText('do not match')
  await label('Confirm password').fill(password)
  await click('Sign up')
  await expect(page).toHaveURL(/created/)
  await label('Email').fill(email)
  await label('Password').fill(password)
  await click('Sign in')
  await click('New course')
  await label('Course Title').fill('Database Systems')
  await label('Course Description').fill(
    'Relational databases, SQL and query design',
  )
  await click('Save Course')
  await expect(page.getByText('Course saved.')).toBeVisible()
  await shot('dashboard')
  await click('Edit course Database Systems')
  await label('Course Description').fill(
    'Relational databases and query design',
  )
  await click('Save Course')
  await expect(
    page.getByText('Relational databases and query design'),
  ).toBeVisible()
  await page.context().clearCookies({ name: 'access_token' })
  await page.reload()
  await expect(
    page.getByText('Relational databases and query design'),
  ).toBeVisible()
  await page.getByRole('link', { name: 'Database Systems' }).click()
  const upload = async (name: string, content: string) => {
    await page.locator('input[type=file]').setInputFiles({
      name,
      mimeType: 'application/pdf',
      buffer: pdf(content),
    })
    await click('Upload and process')
  }
  await upload('Unavailable.pdf', 'MODEL_OFFLINE')
  await expect(page.getByRole('alert')).toContainText('Ollama')
  await page.reload()
  await expect(
    page.getByText('Upload a text-based PDF', { exact: false }),
  ).toBeVisible()
  await upload('Queries.pdf', 'SQL SELECT reads rows from a table.')
  await expect(page.getByText('PDF successfully indexed!')).toBeVisible()
  await click('Notes')
  await label('Note title').fill('Query basics')
  await label('Note content').fill('In SQL, SELECT reads rows from tables.')
  await click('Save note')
  await expect(page.getByText('Note saved successfully!')).toBeVisible()
  await page.reload()
  await click('PDF documents')
  await expect(page.getByText('Queries.pdf', { exact: true })).toBeVisible()
  await expect(page.getByText('Query basics.txt')).toHaveCount(0)
  await shot('documents')
  await click('AI Tutor')
  await label('Your question').fill('What does SQL SELECT do?')
  await click('Send question')
  await expect(page.getByText(/uses SELECT/)).toBeVisible()
  await page.locator('summary').click()
  await expect(page.getByText(/Queries.pdf/)).toBeVisible()
  await expect(page.locator('.feed script')).toHaveCount(0)
  await shot('tutor')
  await click('Quizzes')
  const complete = async (wrong: boolean) => {
    const dialog = page.getByRole('dialog')
    for (let i = 0; i < 5; i++) {
      await dialog
        .getByRole('radio', {
          name: wrong && i < 3 ? 'DELETE' : 'SELECT',
          exact: true,
        })
        .check()
      await click(i < 4 ? 'Next' : 'Submit quiz')
    }
    await expect(dialog.getByText('Quiz result')).toBeVisible()
    await expect(dialog.getByText('SELECT reads rows.').first()).toBeVisible()
  }
  await button('Generate quiz').last().click()
  const submitted = page.waitForResponse((r) => r.url().endsWith('/submit'))
  await complete(true)
  const response = await submitted
  const first = await response.json()
  const sendAgain = (data: unknown, includeCsrf = true) =>
    page.evaluate(
      async ({ url, data, includeCsrf }) => {
        const { token } = await (await fetch('/api/auth/csrf')).json()
        const headers = new Headers({ 'Content-Type': 'application/json' })
        if (includeCsrf) headers.set('X-XSRF-TOKEN', token)
        const res = await fetch(url, {
          method: 'POST',
          headers,
          body: JSON.stringify(data),
        })
        return {
          status: res.status,
          attemptId: res.ok ? (await res.json()).attemptId : null,
        }
      },
      { url: response.url(), data, includeCsrf },
    )
  const data = response.request().postDataJSON()
  expect((await sendAgain(data, false)).status).toBe(403)
  const repeat = await sendAgain(data)
  expect(repeat.status).toBe(200)
  expect(repeat.attemptId).toBe(first.attemptId)
  data.answers[0].selectedAnswerIndex = 0
  expect((await sendAgain(data)).status).toBe(409)
  await expect(page.getByText('Review the commands')).toBeVisible()
  await click('Close')
  await page.locator('.history').first().click()
  await click('View analysis')
  await expect(page.getByText('Review the commands')).toBeVisible()
  await click('Close')
  await click('Study Coach')
  await expect(page.getByText('Questions assessed · 5').first()).toBeVisible()
  await click('Recommendations')
  await expect(button('Topic quiz')).toBeVisible()
  await click('Study plan')
  await expect(page.getByText('Your weekly plan')).toBeVisible()
  await shot('coach')
  await click('Explain topic')
  await expect(page.getByText(/uses SELECT/)).toBeVisible()
  let generated = 0
  page.on('request', (r) => {
    if (r.url().endsWith('/agent/tasks') || r.url().endsWith('/final-quiz'))
      generated++
  })
  await click('Topic quiz')
  await click('Close')
  await click('Open quiz')
  await shot('quiz')
  await complete(false)
  await click('Close')
  await expect(page.getByText('Questions assessed · 10').first()).toBeVisible()
  await expect(page.getByText('70%').first()).toBeVisible()
  expect(generated).toBe(1)
  await click('AI Assistant')
  await click('What should I review?')
  await click('Send question')
  await expect(button('Topic quiz')).toBeVisible()
  await click('Create a study plan')
  await click('Send question')
  await expect(page.getByText('Your weekly plan')).toBeVisible()
  await shot('assistant')
  await click('Make a quiz')
  await click('Send question')
  await expect(page.getByRole('dialog')).toBeVisible()
  await click('Close')
  await click('MK')
  await expect(page.locator('html')).toHaveAttribute('lang', 'mk')
  await click('EN')
  await click('Notes')
  await click('Delete Query basics')
  await click('Delete')
  await expect(page.getByText('Deleted successfully.')).toBeVisible()
  await click('Quizzes')
  await expect(page.locator('.history')).toHaveCount(2)
  await page.getByRole('link', { name: 'My Courses' }).click()
  await expect(page.getByText('70%', { exact: true })).toBeVisible()
  await click('Log out')
  await expect(page).toHaveURL(/login/)
  expect((await page.request.get('/api/courses')).status()).toBe(401)
  expect(errors).toEqual([])
})

test('mobile sign-in validation, private error handling and language persistence', async ({
  page,
}) => {
  await page.setViewportSize({ width: 360, height: 780 })
  await page.goto('/login')
  await page.getByRole('button', { name: 'EN' }).click()
  await page.getByLabel('Email', { exact: true }).fill('invalid@example.org')
  await page.getByLabel('Password', { exact: true }).fill('test-only-value')
  await page.getByRole('button', { name: 'Show password' }).click()
  await expect(page.locator('#pw')).toHaveAttribute('type', 'text')
  await page.getByRole('button', { name: 'Hide password' }).click()
  await page.getByRole('button', { name: 'Sign in' }).click()
  await expect(page.getByRole('alert')).toHaveText(
    'Login failed. Please check your credentials.',
  )
  await page.getByRole('button', { name: 'MK' }).click()
  await page.reload()
  await expect(page.getByRole('button', { name: 'Најави се' })).toBeVisible()
  await expect(page.locator('html')).toHaveAttribute('lang', 'mk')
  expect(
    await page.evaluate(
      () => document.documentElement.scrollWidth <= innerWidth,
    ),
  ).toBe(true)
})
