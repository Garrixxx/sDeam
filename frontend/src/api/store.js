// 路径来自接口汇总，字段约定见 docs/design/frontend/store-api.md。
const base = (import.meta.env.VITE_API_BASE_URL || '').replace(/\/$/, '')
export async function request(path, { signal } = {}) {
  const controller = new AbortController()
  const abort = () => controller.abort(signal?.reason)
  if (signal?.aborted) abort()
  else signal?.addEventListener('abort', abort, { once: true })
  let timedOut = false
  const timeout = setTimeout(() => { timedOut = true; controller.abort() }, 15000)
  try {
    const response = await fetch(`${base}${path}`, { signal: controller.signal, credentials: 'include', headers: { Accept: 'application/json' } })
    const body = await response.json().catch(() => null)
    if (!response.ok) throw new Error(body?.message || ({ 404: '商品或接口不存在', 403: '暂时无法访问该内容' }[response.status]) || `请求失败（${response.status}）`)
    if (body === null) throw new Error('接口未返回有效的 JSON 数据')
    return body
  } catch (error) {
    if (timedOut) throw new Error('请求超时，请重试')
    if (error.name === 'AbortError') throw error
    if (error instanceof TypeError) throw new Error('无法连接商店，请稍后重试')
    throw error
  } finally {
    clearTimeout(timeout)
    signal?.removeEventListener('abort', abort)
  }
}

async function get(path, options) {
  // 演示模式显式开启；真实接口失败绝不回退到演示数据。
  if (import.meta.env.VITE_USE_MOCK === 'true') {
    const { mockRequest } = await import('../demo/store.js')
    return mockRequest(path, options)
  }
  return request(path, options)
}
export const getHome = options => get('/api/store/home', options)
export const getTags = options => get('/api/store/tags', options)
export const searchProducts = (params, options) => get(`/api/store/search?${new URLSearchParams(params)}`, options)
export const getProduct = (id, options) => get(`/api/products/${encodeURIComponent(id)}`, options)
