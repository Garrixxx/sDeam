export const countCharacters = text => Array.from(text).length
export function passwordError(value) {
  return countCharacters(value) < 8 || new TextEncoder().encode(value).length > 72 ? '密码至少8个字符，且 UTF-8 编码不超过72字节' : ''
}
export function emailError(value) {
  return value.length > 254 || !/^[^\s@]+@[^\s@.]+(?:\.[^\s@.]+)+$/.test(value) ? '请输入有效邮箱（最多254字符）' : ''
}
export function usernameError(value) {
  return value !== value.trim() || !value.trim() || value.includes('@') || countCharacters(value) < 2 || countCharacters(value) > 20 ? '用户名须为2～20个字符，不能含@或首尾空格' : ''
}
export function safeReturn(value) {
  return typeof value === 'string' && /^\/(?!\/)/.test(value) && !/[\\\r\n]/.test(value) && !/^\/(login|register)(?:[/?#]|$)/.test(value) ? value : '/'
}
