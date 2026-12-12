
import { chromium, expect } from '@playwright/test'
import { writeFile, mkdir } from 'node:fs/promises'
import { fileURLToPath } from 'node:url'
const out = new URL(process.env.ACCEPTANCE_DIR || '../../docs/acceptance/frontend-user-review/', import.meta.url)
await mkdir(out, {recursive: true})
const base = process.env.STORE_URL || 'http://127.0.0.1:5175/'
const browser = await chromium.launch({channel:'chrome'}), page = await browser.newPage({viewport:{width:1440,height:1000}})
const errors = [], checks = []
page.on('pageerror', e => errors.push(e.message))
const go = path => page.goto(base+'#'+path)
let failure
try {
 await go('/'); await expect(page.locator('.offer-card')).toHaveCount(4); await expect(page.locator('.carousel-dots button')).toHaveCount(6)
 await expect(page.locator('.product-row')).toHaveCount(6); checks.push('首页三栏目、真实推荐和图片价格')
 await page.locator('.nav-search input').fill('Portal'); await page.locator('.nav-search button').click()
 await expect(page.locator('.product-row')).toHaveCount(2)
 await page.reload(); await expect(page.locator('#keyword')).toHaveValue('Portal'); checks.push('商品关键词搜索及刷新恢复')
 await go('/search'); await expect(page.locator('.product-row')).toHaveCount(20)
 await page.getByRole('button',{name:'下一页',exact:true}).click(); await expect(page).toHaveURL(/page=2/)
 await page.getByLabel('排序',{exact:true}).selectOption('price_desc'); await expect(page).not.toHaveURL(/page=2/)
 await page.getByLabel('最低价格（¥）').fill('80'); await page.getByLabel('最高价格（¥）').fill('20')
 await page.getByRole('button',{name:'应用筛选',exact:true}).click()
 await expect(page.getByLabel('最低价格（¥）')).toHaveValue('20'); await expect(page.getByLabel('最高价格（¥）')).toHaveValue('80')
 await page.locator('.tag-options input').first().check(); await expect(page).toHaveURL(/tagIds=/)
 await page.reload(); await expect(page.locator('.tag-options input:checked')).toHaveCount(1)
 checks.push('商品后端分页、排序、价格范围交换及标签筛选')
 for (const id of [1018,1040,1046]) {
  await go('/products/'+id); await expect(page.locator('.detail-top')).toBeVisible()
  await expect(page.locator('.price-display').first()).toBeVisible()
  if (id===1046) await expect(page.locator('.reviews')).toHaveCount(0)
  else await expect(page.locator('.reviews h2').first()).toHaveText('用户评测')
 }
 await go('/products/1018'); await page.getByRole('button',{name:'截图 2',exact:true}).click()
 await expect(page.locator('.thumbnails button').nth(1)).toHaveAttribute('aria-pressed','true')
 const previous = page.getByRole('button',{name:'上一张截图',exact:true})
 const next = page.getByRole('button',{name:'下一张截图',exact:true})
 await previous.click()
 await expect(page.locator('.thumbnails button').first()).toHaveAttribute('aria-pressed','true')
 await previous.click()
 await expect(page.locator('.thumbnails button').last()).toHaveAttribute('aria-pressed','true')
 await next.click()
 await expect(page.locator('.thumbnails button').first()).toHaveAttribute('aria-pressed','true')
 await next.press('ArrowRight')
 await expect(page.locator('.thumbnails button').nth(1)).toHaveAttribute('aria-pressed','true')
 await go('/products/1040')
 await expect(page.locator('.gallery-main')).toBeVisible()
 await expect(next).toHaveCount(0)
 checks.push('Game/DLC评论与Bundle无评论区、媒体切换、价格和评价统计')
 const media = await page.evaluate(async () => {
  let details=0,images=0
  for(let id=1000;id<=1049;id++){
   const r=await fetch('/api/store/products/'+id); if(!r.ok)throw Error('detail '+id)
   const d=await r.json(); details++
   for(const src of [d.coverUrl,...(d.game?.screenshots || []).map(s=>s.imageUrl)]){
    await new Promise((resolve,reject)=>{const i=new Image();i.onload=resolve;i.onerror=()=>reject(Error(src));i.src=src});images++
   }
  }return {details,images}
 })
 expect(media.details).toBe(50); expect(media.images).toBe(250); checks.push('50个在售详情真实HTTP及250张封面/截图解码')
 for(const width of [390,768,1440,1920]){
  await page.setViewportSize({width,height:1000})
  for(const path of ['/','/search','/products/1018']){
   await go(path);await expect(page.locator('h1').first()).toBeVisible()
   expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBe(true)
  }
 }
 await page.setViewportSize({width:1440,height:1000});await go('/');await expect(page.locator('.offer-card')).toHaveCount(4)
 await page.screenshot({path:fileURLToPath(new URL('store-regression.png',out)),fullPage:true})
 expect(errors).toEqual([]);console.log('PASS',checks)
} catch(e){failure=String(e.stack||e);console.error(failure);process.exitCode=1}
finally {await writeFile(new URL('store-regression.json',out),JSON.stringify({checks,errors,failure,mock:false},null,2));await browser.close()}
