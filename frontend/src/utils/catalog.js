export const typeNames = { GAME: '游戏', DLC: 'DLC', BUNDLE: '捆绑包' }
export const sortNames = { relevance: '相关性', name: '名称', price_asc: '价格从低到高', price_desc: '价格从高到低', release_desc: '最新发行', rating_desc: '好评率' }
export const money = value => value == null || !Number.isFinite(Number(value)) ? '价格待定' : Number(value) === 0 ? '免费' : `¥ ${Number(value).toFixed(2)}`
export const reviewText = product => !product.reviewCount ? '暂无评价' : product.positiveRate == null ? `${product.reviewCount} 条评测` : `好评率 ${Number(product.positiveRate).toFixed(0)}%`
const positiveInt = (value, fallback) => /^\d+$/.test(String(value)) && Number(value) > 0 && Number.isSafeInteger(Number(value)) ? Number(value) : fallback
export function searchParams(query) {
  const params = { page: positiveInt(query.page, 1), pageSize: 12, sort: Object.hasOwn(sortNames, query.sort) ? query.sort : 'relevance' }
  if (typeof query.keyword === 'string' && query.keyword.trim()) params.keyword = query.keyword.trim()
  if (Object.hasOwn(typeNames, query.type)) params.type = query.type
  const tagId = positiveInt(query.tagId, null)
  if (tagId) params.tagId = tagId
  if (query.discountOnly === 'true') params.discountOnly = true
  if (query.maxPrice !== undefined && query.maxPrice !== '' && Number.isFinite(Number(query.maxPrice)) && Number(query.maxPrice) >= 0) params.maxPrice = Number(query.maxPrice)
  return params
}
