<script setup>
import { ref, computed, onMounted, onUnmounted, watch, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { getHome, getTags } from '../api/store.js'
import { useResource } from '../composables/useResource.js'
import ResourceState from '../components/ResourceState.vue'
import ProductImage from '../components/ProductImage.vue'
import ProductList from '../components/ProductList.vue'
import PriceDisplay from '../components/PriceDisplay.vue'
import { reviewText } from '../utils/catalog.js'
const route = useRoute()
const home = useResource(getHome), tags = useResource(getTags)
const index = ref(0), paused = ref(false)
const selected = computed(() => home.data.value?.featured[index.value])
function move(step) { const n = home.data.value?.featured.length || 0; if (n) index.value = (index.value + step + n) % n }
function reload() { index.value = 0; home.reload() }
watch([() => route.hash, home.data], async () => {
  if (route.hash === '#offers' && home.data.value) { await nextTick(); document.getElementById('offers')?.scrollIntoView() }
}, { immediate: true })
let timer, day
onMounted(() => {
  reload(); tags.reload(); day = new Date().toLocaleDateString('en-CA', { timeZone: 'Asia/Shanghai' })
  timer = setInterval(() => {
    const today = new Date().toLocaleDateString('en-CA', { timeZone: 'Asia/Shanghai' })
    if (today !== day) { day = today; reload() }
    else if (!paused.value && !document.hidden && !matchMedia('(prefers-reduced-motion: reduce)').matches) move(1)
  }, 6000)
})
onUnmounted(() => clearInterval(timer))
</script>
<template>
  <aside class="home-directory"><h3>浏览分类</h3><RouterLink to="/search">所有商品</RouterLink><RouterLink to="/search?sort=release_desc">最新发行</RouterLink><RouterLink to="/#offers">特别优惠</RouterLink><h3>按标签浏览</h3><RouterLink v-for="tag in tags.data.value?.slice(0, 6)" :key="tag.tagId" :to="{ path: '/search', query: { tagIds: tag.tagId } }">{{ tag.name }}</RouterLink></aside>
  <ResourceState :loading="home.loading.value" :error="home.error.value" @retry="reload">
    <section aria-label="精选与推荐"><h2>精选与推荐</h2>
      <div v-if="selected" class="carousel" @mouseenter="paused = true" @mouseleave="paused = false" @focusin="paused = true" @focusout="paused = $event.currentTarget.contains($event.relatedTarget)">
        <RouterLink :to="`/products/${selected.productId}`" class="hero">
          <ProductImage :src="selected.coverUrl" :name="selected.name" />
          <div class="hero-info"><h1>{{ selected.name }}</h1><ProductImage :src="selected.coverUrl" :name="selected.name" /><h3>精选商品</h3><p class="accent">{{ reviewText(selected) }}<span v-if="selected.reviewCount"> · {{ selected.reviewCount }} 条评测</span></p><PriceDisplay :product="selected" /></div>
        </RouterLink>
        <template v-if="home.data.value.featured.length > 1"><button class="carousel-prev" aria-label="上一个推荐" @click="move(-1)">‹</button><button class="carousel-next" aria-label="下一个推荐" @click="move(1)">›</button><div class="carousel-dots"><button v-for="(item, i) in home.data.value.featured" :key="item.productId" :class="{ selected: index === i }" :aria-label="`推荐 ${i + 1}：${item.name}`" :aria-pressed="index === i" @click="index = i" /></div></template>
      </div><div v-else class="resource-state">今日暂无推荐</div>
    </section>
    <section id="offers"><h2>特别优惠</h2><div class="offers"><RouterLink v-for="product in home.data.value?.specialOffers" :key="product.productId" :to="`/products/${product.productId}`" class="offer-card"><ProductImage :src="product.coverUrl" :name="product.name" /><div><h3>{{ product.name }}</h3><small>特别促销 · 课程演示优惠</small><PriceDisplay :product="product" /></div></RouterLink></div><p v-if="!home.data.value?.specialOffers.length">暂无特别优惠</p></section>
    <section><h2>按标签浏览</h2><ResourceState :loading="tags.loading.value" :error="tags.error.value" :empty="!tags.data.value?.length" empty-text="暂无标签" @retry="tags.reload"><div class="browse-tags"><RouterLink v-for="tag in tags.data.value?.slice(0, 8)" :key="tag.tagId" :to="{ path: '/search', query: { tagIds: tag.tagId } }">{{ tag.name }}</RouterLink></div></ResourceState></section>
    <section><h2>最新发行 <RouterLink class="section-link" to="/search?sort=release_desc">浏览全部</RouterLink></h2><ProductList :products="home.data.value?.newReleases" /><p v-if="!home.data.value?.newReleases.length">暂无最新发行</p></section>
  </ResourceState>
</template>
