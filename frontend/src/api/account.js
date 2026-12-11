import { request } from './http.js'
export const getMe = () => request('/api/user/me')
export const login = form => request('/api/user/login', { method: 'POST', form, authFailure: false })
export const register = json => request('/api/user/register', { method: 'POST', json })
export const logout = () => request('/api/user/logout', { method: 'POST' })
export const updateEmail = email => request('/api/user/profile', { method: 'PUT', json: { email } })
export const updatePassword = json => request('/api/user/password', { method: 'PUT', json })
export const searchUsers = query => request('/api/user/search', { query })
