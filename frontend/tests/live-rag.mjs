// Optional, invoked only by scripts/check.sh live against its disposable API.
import { request } from '@playwright/test'
import assert from 'node:assert/strict'
import { randomUUID } from 'node:crypto'
const port = process.env.ISOLATED_PORT
assert.match(port ?? '', /^\d+$/)
const client = await request.newContext({
  baseURL: 'http://127.0.0.1:' + port,
  timeout: 150000,
})
async function post(path, data) {
  const { token } = await (await client.get('/api/auth/csrf')).json()
  const response = await client.post('/api/' + path, {
    data,
    headers: { 'X-XSRF-TOKEN': token },
  })
  assert.ok(response.ok(), path + ' returned ' + response.status())
  return response.json()
}
try {
  const credentials = {
    email: randomUUID() + '@example.org',
    password: randomUUID(),
  }
  await post('auth/register', { ...credentials, fullName: 'Smoke Student' })
  await post('auth/login', credentials)
  const { id } = await post('courses', { title: 'Laboratory calendar' })
  const course = 'courses/' + id
  const question = 'When does the laboratory course meet?'
  const empty = await post(course + '/tutor/ask', { question })
  assert.equal(empty.sources.length, 0)
  assert.match(empty.answer, /not|couldn.t|insufficient/i)
  await post(course + '/materials', {
    title: 'Calendar',
    content:
      'The laboratory course uses blue folders and meets at 14:25 on Wednesday.',
  })
  const reply = await post(course + '/tutor/ask', { question })
  assert.equal(reply.sources.length, 1)
  assert.equal(reply.sources[0].pageNumber, 1)
  assert.match(reply.answer, /Wednesday/i)
  assert.match(reply.answer, /14:25|2:25/)
  console.log(
    'Empty course declined. Grounded source:',
    reply.sources[0].documentTitle,
    reply.answer,
  )
} finally {
  await client.dispose()
}
