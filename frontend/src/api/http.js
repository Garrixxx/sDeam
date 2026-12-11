const base = (import.meta.env.VITE_API_BASE_URL || '').replace(/\/$/, '')
let csrf, csrfPending
export class ApiError extends Error {
  constructor(message, status, code) { super(message); this.status = status; this.code = code }
}
export function resetCsrf() { csrf = undefined }
export async function refreshCsrf() {
  if (!csrfPending) csrfPending = request('/api/user/csrf').then(value => (csrf = value)).finally(() => { csrfPending = undefined })
  return csrfPending
}
export async function request(path, { signal, method = 'GET', query, json, form, authFailure = true } = {}) {
  const write = !['GET', 'HEAD'].includes(method)
  if (write && !csrf) await refreshCsrf()
  const controller = new AbortController()
  const abort = () => controller.abort(signal?.reason)
  if (signal?.aborted) abort()
  else signal?.addEventListener('abort', abort, { once: true })
  let timedOut = false
  const timeout = setTimeout(() => { timedOut = true; controller.abort() }, 15000)
  try {
    const params = new URLSearchParams()
    Object.entries(query || {}).forEach(([key, value]) => { if (value !== undefined && value !== null && value !== '') params.set(key, value) })
    const headers = { Accept: 'application/json' }
    if (write) headers[csrf.headerName] = csrf.token
    let body
    if (json !== undefined) { headers['Content-Type'] = 'application/json'; body = JSON.stringify(json) }
    if (form) { headers['Content-Type'] = 'application/x-www-form-urlencoded'; body = new URLSearchParams(form) }
    const response = await fetch(base + path + (params.size ? '?' + params : ''), { method, body, headers, credentials: 'include', signal: controller.signal })
    const data = response.status === 204 ? null : await response.json().catch(() => null)
    if (!response.ok) {
      if (response.status === 401 && authFailure) window.dispatchEvent(new Event('sdeam:unauthorized'))
      if (response.status === 403) resetCsrf() // 下次操作重新取Token，绝不自动重放写请求
      const messages = { 400: '请求参数不正确', 401: '请重新登录', 403: '权限不足或安全令牌失效，请重试', 404: '资源不存在', 409: '操作状态已变化，请刷新后重试', 500: '服务器暂时无法处理，请稍后重试' }
      throw new ApiError(response.status >= 500 ? messages[500] : data?.message || messages[response.status] || '请求失败', response.status, data?.code)
    }
    if (response.status !== 204 && data === null) throw new Error('接口未返回有效 JSON')
    return data
  } catch (error) {
    if (timedOut) throw new Error('请求超时，请重试')
    if (error instanceof TypeError) throw new Error('无法连接服务器，请稍后重试')
    throw error
  } finally { clearTimeout(timeout); signal?.removeEventListener('abort', abort) }
}
