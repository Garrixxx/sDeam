import { test } from 'node:test'
import assert from 'node:assert/strict'
import { searchParams, money } from '../src/utils/catalog.js'
test('URL parameters preserve multiple tags and price bounds without unsupported filters', () => {
  assert.deepEqual(searchParams({ keyword: ' Portal ', minPrice: '0', maxPrice: '99.5', tagIds: '1,2,1,abc', sort: 'price_asc', page: '3', type: 'DLC' }), { page: 3, pageSize: 20, keyword: 'Portal', minPrice: 0, maxPrice: 99.5, tagIds: '1,2', sort: 'price_asc' })
  assert.deepEqual(searchParams({ page: '-1', pageSize: '1000', sort: 'name', maxPrice: 'NaN' }), { page: 1, pageSize: 100 })
})
test('reversed price bounds are swapped while zero, equal and one-sided bounds remain valid', () => {
  const defaults = { page: 1, pageSize: 20 }
  assert.deepEqual(searchParams({ minPrice: '80', maxPrice: '20' }), { ...defaults, minPrice: 20, maxPrice: 80 })
  assert.deepEqual(searchParams({ minPrice: '80', maxPrice: '0' }), { ...defaults, minPrice: 0, maxPrice: 80 })
  assert.deepEqual(searchParams({ minPrice: '20', maxPrice: '20' }), { ...defaults, minPrice: 20, maxPrice: 20 })
  assert.deepEqual(searchParams({ minPrice: '80', maxPrice: '' }), { ...defaults, minPrice: 80 })
  assert.deepEqual(searchParams({ minPrice: '', maxPrice: '20' }), { ...defaults, maxPrice: 20 })
})

test('zero and missing prices remain distinct', () => {
  assert.equal(money(0), '免费')
  assert.equal(money(null), '价格待定')
  assert.equal(money(12.5), '¥ 12.50')
})
