const BASE = ''

export function parseError(payload) {
  if (typeof payload === 'string') return payload || 'Request failed'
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

async function safeBody(res) {
  const contentType = res.headers.get('content-type') || ''
  if (contentType.includes('application/json')) {
    try { return await res.json() } catch { return {} }
  }
  try { return await res.text() } catch { return '' }
}

export async function api(path, options = {}) {
  const user = getStoredUser()
  const headers = { 'Content-Type': 'application/json', ...options.headers }
  if (user && user.id) headers['X-User-Id'] = user.id
  const token = getToken()
  if (token) headers['Authorization'] = `Bearer ${token}`

  const res = await fetch(`${BASE}${path}`, { ...options, headers })
  const payload = await safeBody(res)
  if (!res.ok) throw new Error(parseError(payload))
  return payload?.data ?? payload
}

export async function printOrDownloadPdf(path, filename) {
  const token = getToken()
  const res = await fetch(`${BASE}${path}`, { headers: token ? { Authorization: `Bearer ${token}` } : {} })
  if (!res.ok) throw new Error('Failed to load receipt')
  const blob = await res.blob()
  const url = window.URL.createObjectURL(blob)

  const win = window.open(url, '_blank')
  if (win) {
    win.onload = () => {
      setTimeout(() => { try { win.print() } catch (e) { console.warn('Print failed', e) } }, 300)
      setTimeout(() => window.URL.revokeObjectURL(url), 20000)
    }
    return
  }

  const a = document.createElement('a')
  a.href = url
  a.download = filename
  document.body.appendChild(a)
  a.click()
  document.body.removeChild(a)
  setTimeout(() => window.URL.revokeObjectURL(url), 20000)
}
