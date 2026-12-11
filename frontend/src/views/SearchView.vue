<script setup>
import { computed, reactive, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { searchProducts, getTags } from '../api/store.js'
import { searchParams, sortNames } from '../utils/catalog.js'
import { useResource } from '../composables/useResource.js'
import ResourceState from '../components/ResourceState.vue'
import ProductList from '../components/ProductList.vue'
const route = useRoute(), router = useRouter()
const result = useResource(searchProducts), tags = useResource(getTags)
const form = reactive({ keyword: '', minPrice: '', maxPrice: '', sort: '', tagIds: [] })
const params = computed(() => searchParams(route.query))
watch(() => route.query, () => {
  const p = params.value
  Object.assign(form, { keyword: p.keyword || '', minPrice: p.minPrice ?? '', maxPrice: p.maxPrice ?? '', sort: p.sort || '', tagIds: String(p.tagIds || '').split(',').filter(Boolean) })
  result.reload(p)
}, { immediate: true })
onMounted(() => tags.reload())
function apply() {
  const p = searchParams({ ...form, tagIds: form.tagIds.join(','), pageSize: params.value.pageSize })
  // 即使交换后与当前 URL 相同、没有触发路由更新，也同步输入框。
  Object.assign(form, { minPrice: p.minPrice ?? '', maxPrice: p.maxPrice ?? '' })
  delete p.page
  router.push({ path: '/search', query: p })
}
function page(n) { router.push({ query: { ...route.query, page: n } }) }
const pages = computed(() => { const d = result.data.value; if (!d) return []; const start = Math.max(1, Math.min(d.page - 2, d.totalPages - 4)); return Array.from({ length: Math.min(5, d.totalPages) }, (_, i) => start + i) })
</script>
<template>
  <h1>所有产品</h1>
  <form class="search-layout" @submit.prevent="apply">
    <div class="search-results"><div class="search-toolbar"><label class="sr-only" for="keyword">关键词</label><input id="keyword" v-model="form.keyword" placeholder="输入搜索词" maxlength="100"><button type="submit">搜索</button><label for="sort">排序</label><select id="sort" v-model="form.sort" @change="apply"><option value="">默认顺序</option><option v-for="(label, key) in sortNames" :key="key" :value="key">{{ label }}</option></select></div>
      <div class="result-summary" aria-live="polite"><span>{{ result.data.value ? `${result.data.value.total} 个匹配的搜索结果` : '搜索商品' }}</span><RouterLink to="/search">清除全部筛选</RouterLink></div>
      <ResourceState :loading="result.loading.value" :error="result.error.value" :empty="!result.data.value?.items.length" empty-text="未找到匹配商品" @retry="result.reload(params)"><template #empty><RouterLink to="/search">清除筛选</RouterLink></template><ProductList :products="result.data.value?.items" /></ResourceState>
      <nav v-if="result.data.value?.totalPages" class="pagination" aria-label="搜索分页"><span>第 {{ result.data.value.page }} / {{ result.data.value.totalPages }} 页</span><button type="button" :disabled="result.data.value.page <= 1" @click="page(result.data.value.page - 1)">上一页</button><button v-for="n in pages" :key="n" type="button" :aria-current="n === result.data.value.page ? 'page' : undefined" @click="page(n)">{{ n }}</button><button type="button" :disabled="result.data.value.page >= result.data.value.totalPages" @click="page(result.data.value.page + 1)">下一页</button></nav>
    </div>
    <aside class="filters"><fieldset><legend>价格范围</legend><label for="min-price">最低价格（¥）</label><input id="min-price" v-model="form.minPrice" type="number" min="0" step="0.01"><label for="max-price">最高价格（¥）</label><input id="max-price" v-model="form.maxPrice" type="number" min="0" step="0.01"><button type="submit">应用筛选</button></fieldset><fieldset><legend>按标签缩小范围</legend><small>多选时同时满足全部标签</small><ResourceState :loading="tags.loading.value" :error="tags.error.value" @retry="tags.reload"><div class="tag-options"><label v-for="tag in tags.data.value" :key="tag.tagId"><input v-model="form.tagIds" type="checkbox" :value="String(tag.tagId)" @change="apply">{{ tag.name }}</label></div></ResourceState></fieldset></aside>
  </form>
</template>
