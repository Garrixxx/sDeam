import { createApp } from 'vue'
import { createRouter, createWebHashHistory } from 'vue-router'
import App from './App.vue'
import HomeView from './views/HomeView.vue'
import SearchView from './views/SearchView.vue'
import ProductView from './views/ProductView.vue'
import './style.css'

const router = createRouter({
  history: createWebHashHistory(),
  routes: [
    { path: '/', component: HomeView, meta: { title: '商店首页' } },
    { path: '/search', component: SearchView, meta: { title: '搜索商品' } },
    { path: '/products/:id(\\d+)', component: ProductView, meta: { title: '商品详情' } },
    { path: '/:pathMatch(.*)*', component: () => import('./views/NotFoundView.vue'), meta: { title: '页面不存在' } },
  ],
  scrollBehavior: () => ({ top: 0 }),
})
router.afterEach(to => { document.title = `${to.meta.title} · sDeam` })
createApp(App).use(router).mount('#app')
