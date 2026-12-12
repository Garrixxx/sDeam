<script setup>
import { auth } from './state/auth.js'
import { ref, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
const router = useRouter(), route = useRoute()
const keyword = ref('')

watch(() => route.query.keyword, value => { keyword.value = typeof value === 'string' ? value : '' }, { immediate: true })
function focusMain() { document.getElementById('main')?.focus() }
function search() { router.push({ path: '/search', query: keyword.value.trim() ? { keyword: keyword.value.trim() } : {} }) }
</script>
<template>
  <a class="skip-link" href="#main" @click.prevent="focusMain">跳到主要内容</a>
  <header class="global-header"><div class="container header-inner"><RouterLink class="brand" to="/" aria-label="sDeam 商店首页"><span class="brand-ring" />sDeam</RouterLink><nav aria-label="主导航"><RouterLink to="/" class="active">商店</RouterLink></nav><nav class="user-nav" aria-label="账户导航"><template v-if="auth.user"><RouterLink to="/notifications">消息 <span class="badge">{{ auth.unread }}</span></RouterLink><RouterLink to="/friends">好友</RouterLink><RouterLink to="/account" :title="'@' + auth.user.username">{{ auth.user.nickname || auth.user.username }}</RouterLink></template><RouterLink v-else :to="{ path: '/login', query: { redirect: route.fullPath } }">登录</RouterLink></nav></div></header>
  <div class="container store-shell">
    <nav class="store-nav" aria-label="商店导航">
      <RouterLink to="/">您的商店</RouterLink><RouterLink to="/search?sort=release_desc">最新发行</RouterLink>
      <RouterLink to="/search">所有商品</RouterLink><RouterLink to="/#offers">特别优惠</RouterLink>
      <RouterLink to="/cart">购物车</RouterLink><RouterLink to="/library">游戏库</RouterLink><RouterLink to="/orders">订单</RouterLink>
      <form class="nav-search" role="search" @submit.prevent="search"><label class="sr-only" for="nav-keyword">搜索商店</label><input id="nav-keyword" v-model="keyword" placeholder="搜索商店" maxlength="100"><button aria-label="搜索商店" type="submit">⌕</button></form>
    </nav>
    <main id="main" tabindex="-1"><RouterView /></main>
  </div>
  <footer class="footer"><div class="container footer-inner"><strong>sDeam</strong><p>Java + 数据库课程项目 · 非 Steam 官方网站<br>游戏宣传素材仅供学习参考。</p></div></footer>
</template>
