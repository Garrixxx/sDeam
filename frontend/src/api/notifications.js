import { request } from './http.js'
export const getNotifications = query => request('/api/notification/list', { query })
export const getUnread = () => request('/api/notification/unread-count')
export const markRead = id => request('/api/notification/' + id + '/read', { method: 'PUT' })
export const markAllRead = () => request('/api/notification/read-all', { method: 'PUT' })
