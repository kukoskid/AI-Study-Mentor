export class ApiError extends Error {
  constructor(publicStatus: number) {
    super('Request failed')
    this.status = publicStatus
  }
  readonly status: number
}
type ApiOptions = RequestInit & { csrf?: boolean }
let refreshing: Promise<void> | undefined
let fetchingToken: Promise<string> | undefined
let generation = 0

async function csrfToken() {
  fetchingToken ??= fetch('/api/auth/csrf', {
    credentials: 'include',
    cache: 'no-store',
  })
    .then(async (response) => {
      if (!response.ok) throw new ApiError(response.status)
      const { token } = await response.json()
      if (typeof token !== 'string' || !token) throw new ApiError(403)
      return token
    })
    .finally(() => {
      fetchingToken = undefined
    })
  return fetchingToken
}

export async function apiRequest<T>(
  path: string,
  options: ApiOptions = {},
): Promise<T> {
  const { csrf = false, ...init } = options
  const current = generation
  const send = async () => {
    const headers = new Headers(init.headers)
    if (typeof document !== 'undefined')
      headers.set(
        'X-Study-Language',
        document.documentElement.lang === 'en' ? 'en' : 'mk',
      )
    if (
      init.body &&
      !(init.body instanceof FormData) &&
      !headers.has('Content-Type')
    )
      headers.set('Content-Type', 'application/json')
    if (csrf) headers.set('X-XSRF-TOKEN', await csrfToken())
    return fetch('/api' + path, {
      ...init,
      headers,
      credentials: 'include',
      cache: 'no-store',
    })
  }
  const protectedPath = !path.startsWith('/auth/') || path === '/auth/me'
  if (path === '/auth/logout' && refreshing)
    await refreshing.catch(() => undefined)
  let response = await send()
  if (response.status === 401 && protectedPath) {
    if (current === generation) {
      refreshing ??= apiRequest('/auth/refresh', { method: 'POST', csrf: true })
        .then(() => {
          generation++
        })
        .catch((error) => {
          if (error instanceof ApiError && error.status === 401)
            window.dispatchEvent(new Event('session-expired'))
          throw error
        })
        .finally(() => {
          refreshing = undefined
        })
      await refreshing
    }
    response = await send()
  }
  if (!response.ok) throw new ApiError(response.status)
  if (response.status === 204) return undefined as T
  return response.json()
}
