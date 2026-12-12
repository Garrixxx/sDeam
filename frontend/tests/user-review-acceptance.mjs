
import { chromium, expect } from '@playwright/test'
import { mkdir, writeFile } from 'node:fs/promises'
import { fileURLToPath } from 'node:url'
import { spawnSync } from 'node:child_process'
const base = process.env.STORE_URL || 'http://127.0.0.1:5175/'
const out = new URL(process.env.ACCEPTANCE_DIR || '../../docs/acceptance/frontend-user-review/', import.meta.url)
await mkdir(out, { recursive: true })
const browser = await chromium.launch({ channel: 'chrome', headless: true })
const ca = await browser.newContext({ viewport: { width: 1440, height: 1000 } }), cb = await browser.newContext({ viewport: { width: 1440, height: 1000 } })
const a = await ca.newPage(), b = await cb.newPage(), checks = [], errors = [], statuses = []
for (const p of [a, b]) {
 p.on('pageerror', e => errors.push(e.message))
 p.on('response', r => { if (new URL(r.url()).pathname.startsWith('/api/')) statuses.push({ path: new URL(r.url()).pathname, status: r.status() }) })
}
const pass = 'SdeamTest!2026', suffix = Date.now().toString(36), ua = 'uiA' + suffix, ub = 'uiB' + suffix
let visit = 0
const go = async (p, path) => { const url = new URL(base); url.searchParams.set('verification', String(++visit)); url.hash = path; await p.goto(url.href); await expect(p.locator('main h1').first()).toBeVisible() }
const click = (p, name) => p.getByRole('button', { name, exact: true }).click()
async function check(name, fn) { await fn(); checks.push(name); console.log('PASS', name) }
async function shot(p, name) { await p.screenshot({ path: fileURLToPath(new URL(name + '.png', out)), fullPage: true }) }
async function register(p, name) {
 await go(p, '/register'); await p.getByLabel('用户名（注册后不可修改）').fill(name)
 await p.getByLabel('邮箱', { exact: true }).fill(name + '@example.test')
 await p.getByLabel('密码', { exact: true }).fill(pass); await p.getByLabel('确认密码', { exact: true }).fill(pass)
 await click(p, '注册'); await expect(p).toHaveURL(/\/login/); await expect(p.locator('.success')).toContainText('注册成功')
}
async function login(p, name, password = pass, dest = '/account') {
 await go(p, '/login?redirect=' + encodeURIComponent(dest))
 await p.getByLabel('用户名或邮箱').fill(name); await p.getByLabel('密码', { exact: true }).fill(password)
 await click(p, '登录'); await expect(p).toHaveURL(new RegExp('#' + dest.replace(/[?]/g, '\\?') + '$'))
}
async function call(p, path, method = 'GET', json, token = true) {
 return p.evaluate(async ({path, method, json, token}) => {
  const csrf = token && method !== 'GET' ? await fetch('/api/user/csrf').then(r => r.json()) : null
  const r = await fetch(path, { method, credentials: 'include', headers: { ...(json !== undefined ? { 'Content-Type': 'application/json' } : {}), ...(csrf ? { [csrf.headerName]: csrf.token } : {}) }, body: json !== undefined ? JSON.stringify(json) : undefined })
  return { status: r.status, body: await r.json().catch(() => null), headers: Object.fromEntries(r.headers) }
 }, { path, method, json, token })
}
function fixture(action, id) {
 const r = spawnSync('python', ['scripts/frontend/fixture.py', action, String(id)], { cwd: new URL('../..', import.meta.url), encoding: 'utf8' })
 if (r.status !== 0) throw Error(r.stderr)
}
let failure
try {
 await check('匿名受保护页面引导登录；评论公开且无拥有资格', async () => {
  await go(a, '/friends'); await expect(a).toHaveURL(/login.*redirect/); await go(a, '/products/1000')
  await expect(a.locator('.review-card').first()).toBeVisible(); await expect(a.locator('.reviews')).toContainText('后查看评价资格')
 })
 await check('两个账户真实注册与重复注册409', async () => {
  await register(a, ua); await register(b, ub)
  expect((await call(a, '/api/user/register', 'POST', { username: ua, email: ua + '@example.test', password: pass })).status).toBe(409)
 })
 await check('密码显示隐藏、错误密码反馈、用户名登录及刷新恢复', async () => {
  await a.getByLabel('用户名或邮箱').fill(ua); await a.getByLabel('密码', { exact: true }).fill('wrong-password')
  await click(a, '显示密码'); await expect(a.locator('#password')).toHaveAttribute('type', 'text')
  await click(a, '隐藏密码'); await click(a, '登录'); await expect(a.getByRole('alert')).toContainText('账户或密码错误')
  await login(a, ua); await a.reload(); await expect(a.locator('.user-nav')).toContainText(ua)
  const cookie = (await ca.cookies()).find(c => c.name === 'JSESSIONID'); expect(cookie.httpOnly).toBe(true); expect(cookie.sameSite).toBe('Lax'); expect(cookie.secure).toBe(false)
  expect(await a.evaluate(() => document.cookie.includes('JSESSIONID'))).toBe(false)
  await shot(a, 'account')
 })
 const aid = (await call(a, '/api/user/me')).body.userId
 await login(b, ub + '@example.test')
 const bid = (await call(b, '/api/user/me')).body.userId
 await check('浏览器真实CSRF拒绝无Token写请求；401/400/404区分', async () => {
  expect((await call(a, '/api/user/profile', 'PUT', { email: 'x@example.test' }, false)).status).toBe(403)
  expect((await call(a, '/api/user/profile', 'PUT', { email: 'bad' })).status).toBe(400)
  expect((await call(a, '/api/notification/999999/read', 'PUT')).status).toBe(404)
  const cors = await a.evaluate(async backend => { const r = await fetch(backend + '/api/user/me', { credentials: 'include' }); return { status: r.status, allow: r.headers.get('access-control-allow-origin') } }, process.env.BACKEND_URL || 'http://127.0.0.1:18082')
  expect(cors.status).toBe(200)
 })
 await check('邮箱更新后邮箱登录；账户数据隔离', async () => {
  await a.getByLabel('新邮箱').fill(ua + 'new@example.test'); await click(a, '保存邮箱'); await expect(a.locator('.success')).toContainText('邮箱已更新')
  expect((await call(b, '/api/user/me')).body.email).toBe(ub + '@example.test')
  await click(a, '退出登录'); await expect(a).toHaveURL(/#\/$/); await login(a, ua + 'new@example.test')
 })
 const nickname = '测试旅人'+suffix
 await check('昵称编辑更新导航，重名搜索按账号区分', async () => {
  for (const p of [a, b]) {
   await go(p, '/account')
   await p.getByLabel('新昵称').fill(nickname)
   await click(p, '保存昵称')
   await expect(p.locator('.user-nav')).toContainText(nickname)
  }
  await go(a, '/friends')
  await a.getByLabel('用户名或昵称').fill(nickname)
  await click(a, '搜索用户')
  await expect(a.getByText('@'+ua, {exact:true})).toBeVisible()
  await expect(a.getByText('@'+ub, {exact:true})).toBeVisible()
 })
 await check('好友搜索、发送、重复冲突与接收通知', async () => {
  await go(a, '/friends')
  await a.getByLabel('用户名或昵称', { exact: true }).fill(ub.slice(0, -1))
  await click(a, '搜索用户')
  await expect(a.getByText('未找到匹配用户')).toBeVisible()
  await expect(a.getByRole('button',{name:'添加好友',exact:true})).toHaveCount(0)
  await a.getByLabel('用户名或昵称', { exact: true }).fill(ub)
  await click(a, '搜索用户')
  await click(a, '添加好友'); await expect(a.locator('.success')).toContainText('已发送')
  await expect(a.getByText('已发送申请', { exact: true })).toBeVisible()
  await a.reload(); await a.getByLabel('用户名或昵称', { exact: true }).fill(ub); await click(a, '搜索用户')
  await expect(a.getByText('已发送申请', { exact: true })).toBeVisible()
  const search = (await call(a, '/api/user/search?keyword=' + ub)).body.items[0]
  expect(search.relationStatus).toBe('REQUEST_SENT'); expect(search.email).toBeUndefined()
  expect((await call(b, '/api/user/search?keyword=' + ua)).body.items[0].relationStatus).toBe('REQUEST_RECEIVED')
  expect((await call(b, '/api/friend/requests')).body.items[0].requesterUsername).toBe(ua)
  expect((await call(a, '/api/friend/request', 'POST', { receiverId: bid })).status).toBe(409)
  await go(b, '/notifications'); await expect(b.locator('.notification')).toContainText('好友申请'); await expect(b.locator('.badge')).toHaveText('1')
  const notice = (await call(b, '/api/notification/list')).body.items[0]
  expect(notice.senderNickname).toBe(nickname)
  await expect(b.locator('.notification')).toContainText(nickname)
  expect((await call(a, '/api/notification/' + notice.notificationId + '/read', 'PUT')).status).toBe(404)
  await click(b, '标记已读'); await expect(b.locator('.badge')).toHaveText('0')
 })
 await check('拒绝后重申请、接受、双方列表与历史通知处理', async () => {
  await b.getByRole('link', { name: '查看当前待处理申请' }).click(); await click(b, '拒绝')
  await expect(b.locator('#requests')).toContainText('暂无待处理')
  await a.reload(); await a.getByLabel('用户名或昵称', { exact: true }).fill(ub); await click(a, '搜索用户'); await click(a, '添加好友')
  await expect(a.locator('.success')).toContainText('已发送'); await go(b, '/friends'); await click(b, '刷新好友及申请'); await click(b, '接受'); await expect(b.locator('.success')).toContainText('已接受'); await expect(b.locator('main')).toContainText(ua)
  await go(a, '/friends'); await click(a, '刷新好友及申请'); await expect(a.getByRole('button', { name: '删除好友', exact: true })).toBeVisible()
  await a.getByLabel('用户名或昵称', { exact: true }).fill(ub); await click(a, '搜索用户'); await expect(a.getByText('已是好友', { exact: true })).toBeVisible()
  await shot(a, 'friends')
  await go(b, '/notifications'); await expect(b.getByRole('button', { name: '接受', exact: true })).toHaveCount(0)
 })
 await check('消息分页、礼物入口、全部已读与隔离', async () => {
  fixture('notifications', bid); await b.reload(); await expect(b.locator('.notification')).toHaveCount(20)
  await expect(b.locator('main')).toContainText('查看收到的礼物')
  await click(b, '下一页'); await expect(b.locator('.pagination')).toContainText('第 2')
  await click(b, '全部标记已读'); await expect(b.locator('.badge')).toHaveText('0')
  await shot(b, 'notifications')
  expect((await call(a, '/api/notification/list')).body.items.some(n => n.type === 'GIFT_RECEIVED')).toBe(false)
 })
 await check('删除好友确认及双方同步', async () => {
  await go(a, '/friends'); a.once('dialog', d => d.accept()); await click(a, '删除好友')
  await expect(a.locator('main')).toContainText('还没有好友'); await go(b, '/friends'); await expect(b.locator('main')).toContainText('还没有好友')
 })
 await check('未拥有商品禁评、真实资格及纯文本发表、统计刷新', async () => {
  await go(a, '/products/1000'); await expect(a.locator('.reviews')).toContainText('拥有该商品后')
  expect((await call(a, '/api/review', 'POST', { productId: 1000, recommended: true, content: '无拥有' })).status).toBe(403)
  fixture('own', aid); await a.reload()
  const before = (await call(a, '/api/store/products/1000')).body.reviewCount
  await a.getByLabel('是否推荐').selectOption('true'); await a.getByLabel('评价正文').fill('<script>window.bad=1</script> 真实接口体验')
  await click(a, '发表评价'); await expect(a.locator('.reviews')).toContainText('评价已保存')
  expect((await call(a, '/api/store/products/1000')).body.reviewCount).toBe(before + 1)
  await expect(a.locator('.review-overview')).toContainText('共 ' + (before + 1))
  expect(await a.evaluate(() => window.bad)).toBeUndefined(); await expect(a.locator('.reviews script')).toHaveCount(0)
 })
 const authored = (await call(a, '/api/review/mine?productId=1000')).body.review
 expect(authored.nickname).toBe(nickname)
 await expect(a.locator('.review-author').filter({hasText:ua})).toContainText(nickname)
 const rid = authored.reviewId
 await check('修改推荐正文、筛选排序分页与权限隔离', async () => {
  expect((await call(b, '/api/review/' + rid, 'DELETE')).status).toBe(403)
  expect((await call(b, '/api/review/' + rid, 'PUT', { recommended: false, content: '越权' })).status).toBe(403)
  await click(a, '修改评价'); await a.getByLabel('是否推荐').selectOption('false'); await a.getByLabel('评价正文').fill('修改后的真实评价')
  await click(a, '保存修改'); await expect(a.locator('.reviews')).toContainText('评价已保存')
  await a.locator('.review-filters select').first().selectOption('false'); await expect(a.locator('.review-card').first()).toContainText('不推荐')
  await a.locator('.review-filters select').last().selectOption('oldest')
  await a.locator('.review-filters select').first().selectOption(''); await click(a, '下一页'); await expect(a.locator('.reviews .pagination')).toContainText('第 2')
  await a.locator('.review-filters select').first().selectOption('true'); await expect(a.locator('.reviews .pagination')).toContainText('第 1')
  await shot(a, 'reviews')
 })
 await check('失去拥有资格禁止修改仍可删除；无评论状态', async () => {
  fixture('unown', aid); await a.reload(); await expect(a.getByRole('button', { name: '修改评价' })).toHaveCount(0)
  expect((await call(a, '/api/review/' + rid, 'PUT', { recommended: true, content: '失去资格' })).status).toBe(403)
  a.once('dialog', d => d.accept()); await click(a, '删除评价'); await expect(a.locator('.reviews')).toContainText('评价已删除')
  expect((await call(a, '/api/review/mine?productId=1000')).body.review).toBe(null)
  await go(a, '/products/1035'); await expect(a.locator('.reviews')).toContainText('暂无评价')
 })
 await check('改密使另一个会话失效，当前退出及新密码登录', async () => {
  const cc = await browser.newContext(), c = await cc.newPage(); await login(c, ua)
  await go(a, '/account'); await a.getByLabel('当前密码').fill(pass); await a.getByLabel('新密码', { exact: true }).fill(pass + 'New'); await a.getByLabel('确认新密码').fill(pass + 'New')
  await click(a, '修改密码'); await expect(a).toHaveURL(/login/); await expect(a.locator('main')).toContainText('密码已修改')
  await go(c, '/friends'); await expect(c).toHaveURL(/login/); await expect(c.locator('.user-nav')).not.toContainText(ua)
  await cc.close(); await login(a, ua, pass + 'New')
 })
 await check('无效Session重新识别；响应式页面无横向溢出', async () => {
  for (const width of [390, 768, 1440, 1920]) {
   await a.setViewportSize({ width, height: 1000 })
   for (const path of ['/account', '/friends', '/notifications']) {
    await go(a, path); await expect(a.locator('h1').first()).toBeVisible()
    expect(await a.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true)
   }
  }
  await ca.clearCookies(); await go(a, '/friends'); await expect(a).toHaveURL(/login/)
  for (const width of [390, 768, 1440, 1920]) {
   await a.setViewportSize({ width, height: 1000 })
   for (const path of ['/login', '/register', '/products/1000']) {
    await go(a, path); await expect(a.locator('h1').first()).toBeVisible()
    expect(await a.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true)
   }
  }
  await a.setViewportSize({ width: 390, height: 900 }); await go(a, '/login'); await shot(a, 'login-mobile')
 })
 await check('未读数真实30秒轮询，退出后停止', async () => {
  await go(b, '/account')
  const calls = []
  const listener = r => { if (new URL(r.url()).pathname === '/api/notification/unread-count') calls.push(Date.now()) }
  b.on('request', listener)
  await b.waitForResponse(r => new URL(r.url()).pathname === '/api/notification/unread-count', { timeout: 35000 })
  calls.length = 0
  await click(b, '退出登录'); await expect(b).toHaveURL(/#\/$/)
  await new Promise(r => setTimeout(r, 31000))
  expect(calls.length).toBe(0)
  b.off('request', listener)
 })
 expect(errors).toEqual([])
} catch (e) { failure = String(e.stack || e); console.error(failure); await shot(a, 'failure-a'); await shot(b, 'failure-b'); process.exitCode = 1 }
finally {
 await writeFile(new URL('result.json', out), JSON.stringify({ checks, errors, failure, statuses, mock: false }, null, 2))
 await browser.close()
}
