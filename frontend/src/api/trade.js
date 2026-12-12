import { request } from './http.js'
export const readTrade = (path, query) => request('/api/trade/' + path, { query })
export const writeTrade = (path, method = 'POST', json) => request('/api/trade/' + path, { method, json })
export const yuan = value => '¥' + Number(value).toFixed(2)
export const methods = { WECHAT: '模拟微信支付', ALIPAY: '模拟支付宝' }
export const states = { PENDING_PAYMENT: '待支付', PAID: '已支付', CANCELLED: '已取消', REFUNDED: '历史已退款', PARTIALLY_REFUNDED: '历史部分退款', PENDING: '待领取', ACCEPTED: '已领取', DECLINED: '已拒收' }
