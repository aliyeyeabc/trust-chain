const ACCESS_KEY = 'tc_access_token'
const REFRESH_KEY = 'tc_refresh_token'
const USER_KEY = 'tc_user'

export function getAccessToken() {
  return localStorage.getItem(ACCESS_KEY)
}

export function getRefreshToken() {
  return localStorage.getItem(REFRESH_KEY)
}

export function getStoredUser() {
  const raw = localStorage.getItem(USER_KEY)
  return raw ? JSON.parse(raw) : null
}

export function saveSession(payload) {
  localStorage.setItem(ACCESS_KEY, payload.accessToken)
  localStorage.setItem(REFRESH_KEY, payload.refreshToken)
  localStorage.setItem(USER_KEY, JSON.stringify(payload.user))
}

export function clearSession() {
  localStorage.removeItem(ACCESS_KEY)
  localStorage.removeItem(REFRESH_KEY)
  localStorage.removeItem(USER_KEY)
}

async function parseResponse(response) {
  const text = await response.text()
  let data = null
  try {
    data = text ? JSON.parse(text) : null
  } catch (error) {
    data = null
  }
  if (!data) {
    throw new Error(response.ok ? '服务返回无法解析' : '无法连接后端服务，请确认后端已启动')
  }
  if (!response.ok || data.success === false) {
    const error = new Error(data.message || '请求失败')
    error.status = response.status
    throw error
  }
  return data.data
}

async function refreshSession() {
  const refreshToken = getRefreshToken()
  if (!refreshToken) {
    throw new Error('登录已失效')
  }
  const response = await fetch('/api/auth/refresh', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ refreshToken })
  })
  const payload = await parseResponse(response)
  saveSession(payload)
  return payload.accessToken
}

export async function api(path, options = {}, retry = true) {
  const headers = new Headers(options.headers || {})
  const token = getAccessToken()
  if (token) {
    headers.set('Authorization', `Bearer ${token}`)
  }
  if (options.body && !(options.body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json')
  }
  let response
  try {
    response = await fetch(path, { ...options, headers })
  } catch (error) {
    throw new Error('无法连接后端服务，请确认后端已启动')
  }
  if (response.status === 401 && retry && getRefreshToken() && path !== '/api/auth/refresh') {
    await refreshSession()
    return api(path, options, false)
  }
  return parseResponse(response)
}

export const authApi = {
  login(username, password) {
    return api('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ username, password })
    }, false)
  },
  logout() {
    return api('/api/auth/logout', {
      method: 'POST',
      body: JSON.stringify({ refreshToken: getRefreshToken() })
    }, false)
  },
  me() {
    return api('/api/auth/me')
  }
}
