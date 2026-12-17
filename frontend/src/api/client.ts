
const API_BASE = '/api'

type ApiOptions = RequestInit & {
  csrf?: boolean
}

export async function apiRequest<T>(
  path: string,
  options: ApiOptions = {}
): Promise<T> {
  const { csrf = false, ...requestOptions } = options

  const headers = new Headers(requestOptions.headers)

  if (
    requestOptions.body &&
    !(requestOptions.body instanceof FormData) &&
    !headers.has('Content-Type')
  ) {
    headers.set('Content-Type', 'application/json')
  }

  if (csrf) {
    const response = await fetch(`${API_BASE}/auth/csrf`, {
      credentials: 'include',
    })

    if (!response.ok) {
      throw new Error('Failed to obtain CSRF token')
    }

    const data: { token: string } = await response.json()
    headers.set('X-XSRF-TOKEN', data.token)
  }

  const response = await fetch(`${API_BASE}${path}`, {
    ...requestOptions,
    headers,
    credentials: 'include',
  })

  if (!response.ok) {
    throw new Error(`API request failed: ${response.status}`)
  }

  if (response.status === 204) {
    return undefined as T
  }

  return response.json() as Promise<T>
}

