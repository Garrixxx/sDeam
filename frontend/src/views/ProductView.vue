<script setup>
import { ref, computed, watch } from 'vue'
import { useRoute } from 'vue-router'
import { marked } from 'marked'
import DOMPurify from 'dompurify'
import { getProduct } from '../api/store.js'
import { useResource } from '../composables/useResource.js'
import { typeNames, reviewText } from '../utils/catalog.js'
import ReviewSection from '../components/ReviewSection.vue'
import ResourceState from '../components/ResourceState.vue'
import ProductImage from '../components/ProductImage.vue'
import ProductList from '../components/ProductList.vue'
import PriceDisplay from '../components/PriceDisplay.vue'
const route = useRoute(), resource = useResource(getProduct), active = ref(0)
const product = resource.data
watch(() => route.params.id, id => { active.value = 0; resource.reload(id) }, { immediate: true })
const pictures = computed(() => product.value?.game?.screenshots?.length ? product.value.game.screenshots.map(s => s.imageUrl) : product.value?.coverUrl ? [product.value.coverUrl] : [])
const description = computed(() => DOMPurify.sanitize(marked.parse(product.value?.detailedDescription || ''), { FORBID_TAGS: ['img', 'iframe', 'style', 'form', 'input'], FORBID_ATTR: ['style'] }))
async function refreshStats() {
  const id = route.params.id
  statsError.value = ''
  try { const latest = await getProduct(id); if (route.params.id === id && product.value) Object.assign(product.value, { reviewCount: latest.reviewCount, recommendedCount: latest.recommendedCount, positiveRate: latest.positiveRate }) }
  catch (e) { statsError.value = e.message }
}
const statsError = ref('')
function move(n) { if (pictures.value.length) active.value = (active.value + n + pictures.value.length) % pictures.value.length }
</script>
<template>
  <ResourceState :loading="resource.loading.value" :error="resource.error.value" @retry="resource.reload(route.params.id)">
    <template v-if="product"><p class="breadcrumbs"><RouterLink to="/search">所有商品</RouterLink> › {{ typeNames[product.productType] }} › {{ product.name }}</p><h1>{{ product.name }}</h1><p v-if="product.status === 'OFF_SALE'" class="off-sale" role="status">该商品已下架，目前不可购买</p>
      <div class="detail-top"><div class="gallery" tabindex="0" aria-label="商品图片，左右方向键切换" @keydown.left.prevent="move(-1)" @keydown.right.prevent="move(1)"><ProductImage class="gallery-main" :src="pictures[active]" :name="product.name" /><div v-if="pictures.length > 1" class="thumbnails"><button v-for="(src, i) in pictures" :key="src" :class="{ selected: active === i }" :aria-label="`截图 ${i + 1}`" :aria-pressed="active === i" @click="active = i"><ProductImage :src="src" :name="`${product.name} 截图 ${i + 1}`" /></button></div></div>
        <aside class="detail-summary"><ProductImage :src="product.coverUrl" :name="product.name" /><p>{{ product.shortDescription }}</p><dl><dt>全部评测：</dt><dd>{{ reviewText(product) }}<span v-if="product.reviewCount">（{{ product.reviewCount }} 条）</span></dd><template v-if="product.game"><dt>发行日期：</dt><dd>{{ product.game.releaseDate }}</dd><dt>开发商：</dt><dd>{{ product.game.developer }}</dd><dt>发行商：</dt><dd>{{ product.game.publisher }}</dd></template><dt>商品类型：</dt><dd>{{ typeNames[product.productType] }}</dd></dl><div class="tags"><RouterLink v-for="tag in product.game?.tags" :key="tag.tagId" class="tag" :to="{ path: '/search', query: { tagIds: tag.tagId } }">{{ tag.name }}</RouterLink></div></aside></div>
      <p v-if="!product.game" class="media-note">此处展示商品封面。实机截图请进入下方的所属本体或组成游戏查看。</p>
      <p class="course-note">课程展示 · 商品评测为课程模拟评价，优惠由 sDeam 演示安排。</p>
      <div class="detail-bottom"><div>
        <section v-if="product.dlc" class="base-game"><h2>附加内容 · 所属本体游戏</h2><ProductList :products="[product.dlc.baseGame]" /></section>
        <section class="purchase-panel"><h2>{{ product.status === 'OFF_SALE' ? '已下架' : '购买' }} {{ product.name }}</h2><p>{{ typeNames[product.productType] }}</p><div class="purchase-actions"><PriceDisplay :product="product" /><button disabled>购买暂未开放</button><button disabled>加入购物车暂未开放</button></div></section>
        <section v-if="product.bundle"><h2>捆绑包组成商品</h2><p class="muted">包原价为组成商品基础价格合计，应用捆绑包自身优惠。</p><ProductList :products="product.bundle.components" /></section>
        <section v-if="product.relatedBundles?.length"><h2>包含此商品的捆绑包</h2><ProductList :products="product.relatedBundles" /></section>
        <section v-if="product.game?.dlcs.length"><h2>此游戏的附加内容</h2><ProductList :products="product.game.dlcs" /></section>
        <section v-if="product.detailedDescription"><h2>关于这款{{ typeNames[product.productType] }}</h2><div class="markdown" v-html="description" /></section>
        <section v-if="product.game"><h2>系统需求</h2><div class="requirements"><div><h3>最低配置</h3><p>{{ product.game.minimumRequirements || '尚无公开配置信息' }}</p></div><div><h3>推荐配置</h3><p>{{ product.game.recommendedRequirements || '尚无公开配置信息' }}</p></div></div></section>
      </div><aside><section v-if="product.game?.features.length" class="side-panel"><h3>游戏功能</h3><div v-for="feature in product.game.features" :key="feature.featureId" class="feature"><ProductImage :src="feature.iconUrl" :name="feature.name" /><span>{{ feature.name }}</span></div></section><section v-if="product.game?.languages.length" class="side-panel"><h3>语言支持</h3><p v-for="language in product.game.languages" :key="language.languageId">{{ language.name }}</p></section><section class="side-panel"><h3>用户评测</h3><p class="accent">{{ reviewText(product) }}</p><p>共 {{ product.reviewCount }} 条 · 课程模拟评价</p></section></aside></div>
      <p v-if="statsError" class="error" role="alert">统计刷新失败：{{ statsError }} <button @click="refreshStats">重试</button></p><ReviewSection :product="product" @changed="refreshStats" />
    </template>
  </ResourceState>
</template>
