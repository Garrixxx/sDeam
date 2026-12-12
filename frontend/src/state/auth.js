import { reactive, readonly } from 'vue'
import * as account from '../api/account.js'
import { refreshCsrf, resetCsrf } from '../api/http.js'
import { getUnread } from '../api/notifications.js'
const state = reactive({ user: null, ready: false, error: '', unread: 0 })
export const auth = readonly(state)
let check, timer, generation = 0
export function clearAuth() { generation++; state.user = null; state.unread = 0; clearTimeout(timer); timer = undefined; resetCsrf() }
window.addEventListener('sdeam:unauthorized', clearAuth)
export async function refreshUnread() {
  const version = generation
  if (!state.user || document.hidden) return
  try { const result = await getUnread(); if (version === generation) state.unread = result.unreadCount }
  catch { /* 401由公共层处理，网络失败保留上次数值 */ }
}
function schedule() {
  clearTimeout(timer)
  if (state.user && !document.hidden) timer = setTimeout(async () => { await refreshUnread(); schedule() }, 30000)
}
document.addEventListener('visibilitychange', () => { if (!document.hidden) refreshUnread(); schedule() })
export async function checkAuth() {
  if (!check) check = (async () => {
    state.error = ''
    const version = generation
    try { const user = await account.getMe(); if (version !== generation) return; state.user = user; await refreshUnread(); schedule() }
    catch (e) { if (e.status === 401) clearAuth(); else { state.error = e.message; throw e } }
    finally { state.ready = true }
  })().finally(() => { check = undefined })
  return check
}
export async function signIn(form) {
  await account.login(form)
  resetCsrf()
  await checkAuth()
  await refreshCsrf().catch(() => {})
}
export async function signOut() { await account.logout(); clearAuth(); await refreshCsrf().catch(() => {}) }
export async function changeProfile(profile) {
  const version = generation
  const user = await account.updateProfile(profile)
  if (version === generation) state.user = user
}
export async function changePassword(json) { await account.updatePassword(json); clearAuth(); await refreshCsrf().catch(() => {}) }
