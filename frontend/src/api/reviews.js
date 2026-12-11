import { request } from './http.js'
export const getReviews = (query, options) => request('/api/review/list', { ...options, query })
export const getMyReview = (productId, options) => request('/api/review/mine', { ...options, query: { productId } })
export const createReview = json => request('/api/review', { method: 'POST', json })
export const updateReview = (id, json) => request('/api/review/' + id, { method: 'PUT', json })
export const deleteReview = id => request('/api/review/' + id, { method: 'DELETE' })
