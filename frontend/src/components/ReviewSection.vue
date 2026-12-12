<script setup>
import { ref, computed, watch, onBeforeUnmount } from 'vue'
import { useRoute } from 'vue-router'
import * as api from '../api/reviews.js'
import { auth } from '../state/auth.js'
import { countCharacters } from '../utils/validation.js'
import ReviewVoteIcon from './ReviewVoteIcon.vue'
import PageNav from './PageNav.vue'
const props = defineProps({ product: { type: Object, required: true } }), emit = defineEmits(['changed'])
const route = useRoute(), data = ref(null), mine = ref(null), filter = ref(''), sort = ref('newest'), page = ref(1), loading = ref(false), busy = ref(false), error = ref(''), mineError = ref(''), message = ref(''), content = ref(''), recommended = ref(''), editing = ref(false)
const positiveRate = computed(() => props.product.positiveRate == null ? null : Number(props.product.positiveRate))
const filterName = computed(() => filter.value === 'true' ? '推荐评价' : filter.value === 'false' ? '不推荐评价' : '全部评价')
function selectFilter(value) { filter.value = value; changeConditions() }
function displayDate(value) { return value?.replace('T', ' ') || '' }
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
function displayContent(text) { return text.replace(/^【课程模拟评价】/, '') }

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
<template>
  <section class="reviews" aria-label="用户评测">
    <div class="review-compose">
      <h3>{{ mine?.canCreate ? '为这款商品撰写评测' : '我的评价' }}</h3>
      <p v-if="!auth.user" class="review-login-hint"><RouterLink class="accent" :to="{ path: '/login', query: { redirect: route.fullPath } }">登录</RouterLink>后查看评价资格并发表评价。</p>
      <template v-else>
        <p v-if="mineError" class="error" role="alert">{{ mineError }} <button @click="load">重试</button></p>
        <template v-else-if="mine">
          <template v-if="mine.review && !editing">
            <div class="review-own-heading"><ReviewVoteIcon :recommended="mine.review.recommended" /><span>{{ mine.review.recommended ? '你推荐了这款商品' : '你不推荐这款商品' }}</span><span class="review-date">发表于 {{ displayDate(mine.review.createdAt) }}</span></div>
            <p class="plain-text">{{ displayContent(mine.review.content) }}</p>
            <div class="actions"><button v-if="mine.canUpdate" :disabled="busy || loading" @click="edit">修改评价</button><button v-if="mine.canDelete" :disabled="busy || loading" @click="save(true)">删除评价</button></div>
          </template>
          <p v-if="!mine.ownsProduct" class="muted">拥有该商品后才可以发表或修改评价。已有评价仍可删除。</p>
          <form v-if="mine.canCreate || (editing && mine.canUpdate)" class="stack-form" @submit.prevent="save(false)">
            <label for="review-content">评价正文</label>
            <textarea id="review-content" v-model="content" rows="5" placeholder="分享你的体验：你喜欢或不喜欢这款商品的哪些方面？" required />
            <div class="review-compose-controls"><div><label for="review-recommended">是否推荐</label><select id="review-recommended" v-model="recommended" required><option value="" disabled>请选择</option><option value="true">推荐</option><option value="false">不推荐</option></select></div><small>{{ countCharacters(content.trim()) }} / 2000 字符</small><div class="actions"><button :disabled="busy || loading">{{ busy ? '正在保存…' : editing ? '保存修改' : '发表评价' }}</button><button v-if="editing" type="button" :disabled="busy" @click="editing = false">取消修改</button></div></div>
          </form>
        </template>
      </template>
    </div>
    <p v-if="message" class="success" role="status">{{ message }}</p>
    <p v-if="error" class="error" role="alert">{{ error }} <button :disabled="loading || busy" @click="load">重试加载</button></p>

    <h2 class="reviews-heading">用户评测</h2>
    <div class="review-overview">
      <div class="review-overview-main"><span class="review-eyebrow">全部评测</span><div class="review-overview-rating"><strong>{{ product.reviewCount ? (positiveRate != null ? '好评率 ' + positiveRate.toFixed(2) + '%' : '暂无好评率') : '暂无评价' }}</strong><span>（{{ product.reviewCount }} 篇评测）</span></div><p v-if="product.reviewCount">共 {{ product.reviewCount }} 条评价，其中 {{ product.recommendedCount }} 位用户推荐</p><p v-else>暂无评价，期待你的体验分享。</p></div>
      <div v-if="product.reviewCount" class="review-distribution"><div class="review-distribution-labels"><span>推荐 {{ product.recommendedCount }}</span><span>不推荐 {{ product.reviewCount - product.recommendedCount }}</span></div><div v-if="positiveRate != null" class="review-ratio" aria-hidden="true"><span :style="{ width: Math.max(0, Math.min(100, positiveRate)) + '%' }" /></div><p class="review-date">统计包含该商品的全部评价</p></div>
    </div>

    <div class="review-filters"><label>评价类型 <select v-model="filter" :disabled="busy" @change="changeConditions"><option value="">全部评价</option><option value="true">推荐评价</option><option value="false">不推荐评价</option></select></label><label>排序 <select v-model="sort" :disabled="busy" @change="changeConditions"><option value="newest">最新</option><option value="oldest">最早</option></select></label></div>
    <div class="review-results-heading"><span>{{ filterName }}</span><span v-if="data && !loading">共 {{ data.total }} 篇</span></div>
    <div class="review-columns">
      <div class="review-list" :aria-busy="loading">
        <p v-if="loading" class="review-empty" role="status">正在加载评价…</p>
        <template v-else-if="data">
          <p v-if="!data.items.length" class="review-empty">当前条件下暂无评价。</p>
          <article v-for="review in data.items" :key="review.reviewId" class="review-card">
            <div class="review-author"><span class="review-avatar" aria-hidden="true">{{ Array.from(review.nickname || review.username || '?')[0].toUpperCase() }}</span><div><strong>{{ review.nickname || review.username }}</strong><small v-if="review.nickname !== review.username" class="muted"> @{{ review.username }}</small></div></div>
            <div class="review-body">
              <div class="recommendation" :class="{ negative: !review.recommended }"><ReviewVoteIcon :recommended="review.recommended" /><span>{{ review.recommended ? '推荐' : '不推荐' }}</span></div>
              <p class="review-date">发表于 {{ displayDate(review.createdAt) }}</p>
              <p class="plain-text review-content">{{ displayContent(review.content) }}</p>
              <p v-if="review.updatedAt !== review.createdAt" class="review-date review-edited">最后修改于 {{ displayDate(review.updatedAt) }}</p>
            </div>
          </article>
          <PageNav :page="page" :total-pages="data.totalPages" :busy="loading || busy" @change="p => { page = p; load() }" />
        </template>
      </div>
      <aside class="review-sidebar" aria-label="评测分类"><h3>评测一览</h3><button :aria-pressed="filter === ''" :class="{ selected: filter === '' }" :disabled="busy" @click="selectFilter('')"><span>全部评价</span><span>{{ product.reviewCount }}</span></button><button :aria-pressed="filter === 'true'" :class="{ selected: filter === 'true' }" :disabled="busy" @click="selectFilter('true')"><span>推荐</span><span>{{ product.recommendedCount }}</span></button><button :aria-pressed="filter === 'false'" :class="{ selected: filter === 'false' }" :disabled="busy" @click="selectFilter('false')"><span>不推荐</span><span>{{ product.reviewCount - product.recommendedCount }}</span></button></aside>
    </div>
  </section>
</template>
