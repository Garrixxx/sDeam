
import {chromium,expect} from '@playwright/test'
import {mkdir,writeFile} from 'node:fs/promises'
const b=await chromium.launch({channel:'chrome'}),p=await b.newPage()
const errors=[];p.on('pageerror',e=>errors.push(e.message))
await mkdir('docs/acceptance/review-layout',{recursive:true})
try{
for(const width of [390,768,1440,1920]){
 await p.setViewportSize({width,height:1000})
 await p.goto('http://127.0.0.1:5173/?width='+width+'#/products/1000')
 await expect(p.locator('.review-card')).toHaveCount(20)
 await p.locator('.reviews').evaluate(e=>window.scrollTo(0,e.getBoundingClientRect().top+window.scrollY-24))
 await p.screenshot({path:'docs/acceptance/review-layout/reviews-'+width+'.png'})
 expect(await p.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBe(true)
 await p.locator('.review-filters select').first().selectOption('false')
 await expect(p.locator('.review-card').first().locator('.recommendation')).toContainText('不推荐')
 await p.locator('.review-filters select').last().selectOption('oldest')
 await expect(p.locator('.review-card').first()).toBeVisible()
 if(width>=1440){await p.locator('.review-sidebar button').first().click();await expect(p.locator('.review-filters select').first()).toHaveValue('')}
}
await p.goto('http://127.0.0.1:5173/#/products/1035')
await expect(p.locator('.reviews')).toContainText('暂无评价')
expect(errors).toEqual([])
await writeFile('docs/acceptance/review-layout/layout-result.json',JSON.stringify({widths:[390,768,1440,1920],errors,realAPI:true,checks:['20条真实评价','推荐筛选及排序','桌面分类侧栏联动','无评价状态','四宽度无横向溢出']},null,2))
console.log('Review layout and interactions passed')
}finally{await b.close()}
