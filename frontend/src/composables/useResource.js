import { ref, onScopeDispose } from 'vue'

export function useResource(loader) {
  const data = ref(null), loading = ref(false), error = ref('')
  let current
  async function reload(...args) {
    current?.abort()
    const controller = new AbortController()
    current = controller
    data.value = null
    loading.value = true
    error.value = ''
    try {
      const value = await loader(...args, { signal: controller.signal })
      if (!controller.signal.aborted) data.value = value
    } catch (cause) {
      if (!controller.signal.aborted) error.value = cause.message || '加载失败，请重试'
    } finally {
      if (current === controller) loading.value = false
    }
  }
  onScopeDispose(() => current?.abort())
  return { data, loading, error, reload }
}
