export function userLabel(nickname, username) {
  if (!nickname || nickname === username) return username || ''
  return username ? `${nickname} (@${username})` : nickname
}
