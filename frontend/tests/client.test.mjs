import { test, afterEach } from 'node:test'
import assert from 'node:assert/strict'
import { apiRequest, ApiError } from '../src/api/client.ts'
const original = global.fetch
afterEach(() => {
  global.fetch = original
})
test('parallel failures rotate once, retry once and include CSRF', async () => {
  let count = 0,
    refreshes = 0
  global.fetch = async (url, init) => {
    assert.equal(init.credentials, 'include')
    if (url.endsWith('/csrf')) return Response.json({ token: 'token' })
    if (url.endsWith('/refresh')) {
      assert.equal(init.headers.get('X-XSRF-TOKEN'), 'token')
      refreshes++
      return Response.json({})
    }
    return count++ < 2
      ? new Response(null, { status: 401 })
      : Response.json('ok')
  }
  assert.deepEqual(
    await Promise.all([apiRequest('/courses'), apiRequest('/dashboard')]),
    ['ok', 'ok'],
  )
  assert.equal(refreshes, 1)
  assert.equal(count, 4)
})
test('does not retry invalid credentials or expose internal errors', async () => {
  let calls = 0
  global.fetch = async () => {
    calls++
    return new Response('sensitive', { status: 401 })
  }
  await assert.rejects(
    apiRequest('/auth/login'),
    (e) =>
      e instanceof ApiError &&
      e.status === 401 &&
      !e.message.includes('sensitive'),
  )
  assert.equal(calls, 1)
})
test('multipart post uses browser boundary and supports no content', async () => {
  global.fetch = async (url, init) => {
    if (url.endsWith('csrf')) return Response.json({ token: 'x' })
    assert.equal(init.headers.get('X-XSRF-TOKEN'), 'x')
    assert.equal(init.headers.has('Content-Type'), false)
    return new Response(null, { status: 204 })
  }
  assert.equal(
    await apiRequest('/courses/id/documents/upload', {
      method: 'POST',
      body: new FormData(),
      csrf: true,
    }),
    undefined,
  )
})
