import { request } from './http.js'
export { request } from './http.js'
const get = request
export const getHome = options => get('/api/store/home', options)
export const getTags = options => get('/api/store/tags', options)
export const searchProducts = (params, options) => get(`/api/store/search?${new URLSearchParams(params)}`, options)
export const getProduct = (id, options) => get(`/api/store/products/${encodeURIComponent(id)}`, options)
