<script setup>
import { ref, watch, onBeforeUnmount } from 'vue'
import { useRoute } from 'vue-router'
import * as api from '../api/reviews.js'
import { auth } from '../state/auth.js'
import { countCharacters } from '../utils/validation.js'
import PageNav from './PageNav.vue'
const props = defineProps({ product: { type: Object, required: true } }), emit = defineEmits(['changed'])
const route = useRoute(), data = ref(null), mine = ref(null), filter = ref(''), sort = ref('newest'), page = ref(1), loading = ref(false), busy = ref(false), error = ref(''), mineError = ref(''), message = ref(''), content = ref(''), recommended = ref(''), editing = ref(false)
let serial = 0, controller
onBeforeUnmount(() => { serial++; controller?.abort() })
async function load() {
  const id = ++serial
  controller?.abort(); controller = new AbortController()
  loading.value = true; error.value = ''; mineError.value = ''
  const options = { signal: controller.signal }, productId = props.product.productId
  const [list, own] = await Promise.allSettled([
    api.getReviews({ productId, page: page.value, pageSize: 20, sort: sort.value, recommended: filter.value }, options),
    auth.user ? api.getMyReview(productId, options) : Promise.resolve(null),
  ])
  if (id !== serial) return
  if (list.status === 'fulfilled') {
    data.value = list.value
    if (page.value > Math.max(1, list.value.totalPages)) { page.value = Math.max(1, list.value.totalPages); return load() }
  } else if (list.reason.name !== 'AbortError') error.value = list.reason.message
  if (own.status === 'fulfilled') mine.value = own.value
  else { mine.value = null; if (own.reason.name !== 'AbortError') mineError.value = own.reason.message }
  loading.value = false
}
watch(() => [props.product.productId, auth.user?.userId], () => { data.value = null; mine.value = null; page.value = 1; editing.value = false; content.value = ''; recommended.value = ''; load() }, { immediate: true })
function changeConditions() { page.value = 1; load() }
function edit() { content.value = mine.value.review.content; recommended.value = String(mine.value.review.recommended); editing.value = true }
async function save(remove = false) {
  if (busy.value) return
  error.value = ''; message.value = ''
  if (remove && !window.confirm('确定删除自己的评价吗？')) return
  if (!remove && (recommended.value === '' || countCharacters(content.value.trim()) < 1 || countCharacters(content.value.trim()) > 2000)) { error.value = '请选择推荐状态，正文须为1～2000个字符'; return }
  busy.value = true
  try {
    const json = { productId: props.product.productId, recommended: recommended.value === 'true', content: content.value }
    if (remove) await api.deleteReview(mine.value.review.reviewId)
    else if (mine.value?.review) await api.updateReview(mine.value.review.reviewId, json)
    else await api.createReview(json)
    message.value = remove ? '评价已删除' : '评价已保存'
    editing.value = false; content.value = ''; recommended.value = ''
    page.value = 1; await load(); emit('changed')
  } catch (e) { if ([401, 403, 404, 409].includes(e.status)) { await load(); emit('changed') } error.value = e.message }
  finally { busy.value = false }
}
</script>
<template><section class="reviews" aria-label="用户评测"><h2>用户评测</h2><div class="review-overview panel"><template v-if="product.reviewCount"><strong class="accent">{{ product.positiveRate == null ? '暂无好评率' : '好评率 ' + product.positiveRate + '%' }}</strong><p>共 {{ product.reviewCount }} 条评价 · 推荐 {{ product.recommendedCount }} · 不推荐 {{ product.reviewCount - product.recommendedCount }}</p></template><p v-else>暂无评价，期待你的体验分享。</p></div>
<div class="panel"><h3>我的评价</h3><p v-if="!auth.user"><RouterLink class="accent" :to="{ path: '/login', query: { redirect: route.fullPath } }">登录</RouterLink>后查看评价资格并发表评价。</p><template v-else><p v-if="mineError" class="error" role="alert">{{ mineError }} <button @click="load">重试</button></p><template v-else-if="mine"><template v-if="mine.review && !editing"><p class="recommendation">{{ mine.review.recommended ? '推荐' : '不推荐' }}</p><p class="plain-text">{{ mine.review.content }}</p><div class="actions"><button v-if="mine.canUpdate" :disabled="busy || loading" @click="edit">修改评价</button><button v-if="mine.canDelete" :disabled="busy || loading" @click="save(true)">删除评价</button></div></template><p v-if="!mine.ownsProduct" class="muted">拥有该商品后才可以发表或修改评价。已有评价仍可删除。</p><form v-if="mine.canCreate || (editing && mine.canUpdate)" class="stack-form" @submit.prevent="save(false)"><label for="review-recommended">是否推荐</label><select id="review-recommended" v-model="recommended" required><option value="" disabled>请选择</option><option value="true">推荐</option><option value="false">不推荐</option></select><label for="review-content">评价正文</label><textarea id="review-content" v-model="content" rows="6" required /><small>{{ countCharacters(content.trim()) }} / 2000 字符</small><div class="actions"><button :disabled="busy || loading">{{ busy ? '正在保存…' : editing ? '保存修改' : '发表评价' }}</button><button v-if="editing" type="button" :disabled="busy" @click="editing = false">取消修改</button></div></form></template></template></div>
<p v-if="message" class="success" role="status">{{ message }}</p><p v-if="error" class="error" role="alert">{{ error }} <button :disabled="loading || busy" @click="load">重试加载</button></p>
<div class="review-filters"><label>评价类型 <select v-model="filter" :disabled="busy" @change="changeConditions"><option value="">全部评价</option><option value="true">推荐评价</option><option value="false">不推荐评价</option></select></label><label>排序 <select v-model="sort" :disabled="busy" @change="changeConditions"><option value="newest">最新</option><option value="oldest">最早</option></select></label></div>
<p v-if="loading" role="status">正在加载评价…</p><template v-else-if="data"><p v-if="!data.items.length" class="panel">当前条件下暂无评价。</p><article v-for="review in data.items" :key="review.reviewId" class="review-card"><div class="review-author"><strong>{{ review.username }}</strong><p class="muted">用户评价</p></div><div><p class="recommendation" :class="{ negative: !review.recommended }">{{ review.recommended ? '▲ 推荐' : '▼ 不推荐' }}</p><p class="muted">发表于 {{ review.createdAt?.replace('T', ' ') }}<span v-if="review.updatedAt !== review.createdAt"> · 修改于 {{ review.updatedAt?.replace('T', ' ') }}</span></p><p class="plain-text">{{ review.content }}</p></div></article><PageNav :page="page" :total-pages="data.totalPages" :busy="loading || busy" @change="p => { page = p; load() }" /></template></section></template>
