import { request } from './http.js'
export const getFriends = query => request('/api/friend/list', { query })
export const getRequests = query => request('/api/friend/requests', { query })
export const sendRequest = receiverId => request('/api/friend/request', { method: 'POST', json: { receiverId } })
export const handleRequest = (friendshipId, accept) => request('/api/friend/' + (accept ? 'accept' : 'reject'), { method: 'POST', json: { friendshipId } })
export const removeFriend = id => request('/api/friend/' + id, { method: 'DELETE' })
