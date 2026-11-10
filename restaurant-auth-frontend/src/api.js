const BASE = ''

export function parseError(payload) {
  if (payload?.errors) {
    return Object.values(payload.errors).join(', ')
  }
  return payload?.message ?? 'Request failed'
}

function getToken() {
  try {
    const s = sessionStorage.getItem('token')
    return s ? s : null
  } catch { return null }
}

function getStoredUser() {
  try {
    return JSON.parse(sessionStorage.getItem('authenticatedUser') || 'null')
  } catch { return null }
}

function safeJson(res) {
  try { return res.json() } catch { return {} }
}

export async function api(path, options = {}) {
  const user = getStoredUser()
  const headers = { 'Content-Type': 'application/json', ...options.headers }
  if (user && user.id) headers['X-User-Id'] = user.id
  const token = getToken()
  if (token) headers['Authorization'] = `Bearer ${token}`

  const res = await fetch(`${BASE}${path}`, { ...options, headers })
  const payload = await safeJson(res)
  if (!res.ok) throw new Error(parseError(payload))
  return payload?.data ?? payload
}
