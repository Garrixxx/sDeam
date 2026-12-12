import { createApp } from 'vue'
import { createRouter, createWebHashHistory } from 'vue-router'
import App from './App.vue'
import HomeView from './views/HomeView.vue'
import SearchView from './views/SearchView.vue'
import ProductView from './views/ProductView.vue'
import { auth, checkAuth } from './state/auth.js'
import './style.css'
import './trade.css'

const router = createRouter({
  history: createWebHashHistory(),
  routes: [
    { path: '/', component: HomeView, meta: { title: '商店首页' } },
    { path: '/search', component: SearchView, meta: { title: '搜索商品' } },
    { path: '/products/:id(\\d+)', component: ProductView, meta: { title: '商品详情' } },
    { path: '/login', component: () => import('./views/AuthView.vue'), meta: { title: '登录' } },
    { path: '/register', component: () => import('./views/AuthView.vue'), meta: { title: '注册' } },
    { path: '/account', component: () => import('./views/AccountView.vue'), meta: { title: '账户管理', protected: true } },
    { path: '/friends', component: () => import('./views/FriendsView.vue'), meta: { title: '好友', protected: true } },
    { path: '/notifications', component: () => import('./views/NotificationsView.vue'), meta: { title: '消息通知', protected: true } },
    ...['cart','gift-options','payment-method','checkout'].map(path => ({
      path: '/' + path, component: () => import('./views/CheckoutView.vue'), meta: { title: '购物车与结算', protected: true }
    })),
    ...['orders','orders/:id(\\d+)','library','library/:id(\\d+)','gifts'].map(path => ({
      path: '/' + path, component: () => import('./views/TradeHistoryView.vue'), meta: { title: '我的交易', protected: true }
    })),
    { path: '/:pathMatch(.*)*', component: () => import('./views/NotFoundView.vue'), meta: { title: '页面不存在' } },
  ],
  scrollBehavior: () => ({ top: 0 }),
})
router.beforeEach(async to => {
  if (!auth.ready || to.meta.protected) {
    try { await checkAuth() }
    catch { if (to.meta.protected) return { path: '/login', query: { redirect: to.fullPath, unavailable: '1' } } }
  }
  if (to.meta.protected && !auth.user) return { path: '/login', query: { redirect: to.fullPath } }
})
window.addEventListener('sdeam:unauthorized', () => {
  const to = router.currentRoute.value
  if (to.meta.protected) router.replace({ path: '/login', query: { redirect: to.fullPath, expired: '1' } })
})
router.afterEach(to => { document.title = `${to.meta.title} · sDeam` })
createApp(App).use(router).mount('#app')
