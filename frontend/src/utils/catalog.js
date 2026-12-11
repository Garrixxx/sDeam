export const typeNames = { GAME: '游戏', DLC: 'DLC', BUNDLE: '捆绑包' }
export const sortNames = { price_asc: '价格从低到高', price_desc: '价格从高到低', release_desc: '最新发行', rating_desc: '好评率' }
export const money = value => value == null || !Number.isFinite(Number(value)) ? '价格待定' : Number(value) === 0 ? '免费' : `¥ ${Number(value).toFixed(2)}`
export const reviewText = product => !product.reviewCount ? '暂无评价' : product.positiveRate == null ? `${product.reviewCount} 条评测` : `好评率 ${Number(product.positiveRate).toFixed(2)}%`
const positiveInt = (value, fallback) => /^\d+$/.test(String(value)) && Number(value) > 0 && Number(value) <= 2147483647 ? Number(value) : fallback
export function searchParams(query) {
  const params = { page: positiveInt(query.page, 1), pageSize: Math.min(100, positiveInt(query.pageSize, 20)) }
  if (Object.hasOwn(sortNames, query.sort)) params.sort = query.sort
  if (typeof query.keyword === 'string' && query.keyword.trim()) params.keyword = query.keyword.trim()
  const ids = [...new Set(String(query.tagIds || '').split(',').map(v => positiveInt(v, null)).filter(Boolean))]
  if (ids.length) params.tagIds = ids.join(',')
  for (const key of ['minPrice', 'maxPrice']) if (query[key] !== undefined && query[key] !== '' && Number.isFinite(Number(query[key])) && Number(query[key]) >= 0) params[key] = Number(query[key])
  if (params.minPrice !== undefined && params.maxPrice !== undefined && params.minPrice > params.maxPrice) {
    [params.minPrice, params.maxPrice] = [params.maxPrice, params.minPrice]
  }
  return params
}
