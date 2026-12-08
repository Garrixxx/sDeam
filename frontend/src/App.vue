<script setup>
import { ref, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
const router = useRouter(), route = useRoute()
const keyword = ref('')
const demo = import.meta.env.VITE_USE_MOCK === 'true'
watch(() => route.query.keyword, value => { keyword.value = typeof value === 'string' ? value : '' }, { immediate: true })
function search() { router.push({ path: '/search', query: keyword.value.trim() ? { keyword: keyword.value.trim() } : {} }) }
</script>
<template>
  <a class="skip-link" href="#main">跳到主要内容</a>
  <header class="global-header"><div class="container header-inner"><RouterLink class="brand" to="/" aria-label="sDeam 商店首页"><span class="brand-ring" />sDeam</RouterLink><nav aria-label="主导航"><RouterLink to="/" class="active">商店</RouterLink></nav><span class="header-note">简体中文</span></div></header>
  <div class="container store-shell">
    <nav class="store-nav" aria-label="商店导航">
      <RouterLink to="/">您的商店</RouterLink><RouterLink to="/search?sort=release_desc">新品与热门</RouterLink>
      <details class="category-menu"><summary>类别</summary><div><RouterLink v-for="(label, type) in { GAME: '游戏', DLC: 'DLC', BUNDLE: '捆绑包' }" :key="type" :to="{ path: '/search', query: { type } }" @click="$event.target.closest('details').removeAttribute('open')">{{ label }}</RouterLink></div></details>
      <RouterLink to="/search?discountOnly=true">特惠</RouterLink>
      <form class="nav-search" role="search" @submit.prevent="search"><label class="sr-only" for="nav-keyword">搜索商店</label><input id="nav-keyword" v-model="keyword" placeholder="搜索商店" maxlength="100"><button aria-label="搜索商店" type="submit">⌕</button></form>
    </nav>
    <p v-if="demo" class="demo-banner" role="status">演示模式 · 商品、价格及评测为本地示例数据</p>
    <main id="main" tabindex="-1"><RouterView /></main>
  </div>
  <footer class="footer"><div class="container footer-inner"><strong>sDeam</strong><p>Java + 数据库课程项目 · 非 Steam 官方网站<br>游戏宣传素材仅供学习参考。</p></div></footer>
</template>
