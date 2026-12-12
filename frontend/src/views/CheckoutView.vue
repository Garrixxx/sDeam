<script setup>
import { ref, computed, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { readTrade, writeTrade, yuan, methods } from '../api/trade.js'
import { getFriends } from '../api/friends.js'
import { auth } from '../state/auth.js'
import { userLabel } from '../utils/user.js'
import { typeNames } from '../utils/catalog.js'
import ProductImage from '../components/ProductImage.vue'

const route = useRoute(), router = useRouter()
const phase = computed(() => route.path.slice(1))
const titles = { cart: '购物车', 'gift-options': '礼物选项', 'payment-method': '支付方式', checkout: '确认订单' }
const data = ref(null), busy = ref(false), error = ref(''), recipientItem = ref(null), friends = ref([]), search = ref('')
const method = ref(sessionStorage.getItem('trade-method') || 'WECHAT')
const giftLines = computed(() => data.value?.items.filter(i => i.purchaseType === 'GIFT') || [])
const matching = computed(() => friends.value.filter(f => [f.username, f.nickname].some(name => name?.toLowerCase().includes(search.value.trim().toLowerCase()))))
let generation = 0
async function load() {
  const current = ++generation
  const result = await readTrade(['checkout','payment-method'].includes(phase.value) ? 'checkout' : 'cart')
  if (generation === current) data.value = result
}
watch(phase, async () => {
  data.value = null
  recipientItem.value = null
  error.value = ''
  try { await load() } catch (e) { error.value = e.message }
}, { immediate: true })
async function act(action) {
  if (busy.value) return
  busy.value = true
  error.value = ''
  try { await action() } catch (e) { error.value = e.message }
  finally { busy.value = false }
}
async function change(item, type, recipientId = null) {
  await writeTrade('cart/items/' + item.cartItemId,'PUT',{ purchaseType: type, recipientId })
  recipientItem.value = null
  await load()
}
async function picker(item) {
  const loaded = []
  let page = 1, result
  do {
    result = await getFriends({ page: page++, pageSize: 100 })
    loaded.push(...result.items)
  } while (page <= result.totalPages)
  friends.value = loaded
  search.value = ''
  recipientItem.value = item
}
async function remove(item) {
  if (!item && !window.confirm('移除购物车中的所有商品？')) return
  await writeTrade(item ? 'cart/items/' + item.cartItemId : 'cart','DELETE')
  await load()
}
async function submit() {
  const snapshot = data.value.snapshot
  const slot = 'trade-request-' + auth.user.userId + '-' + snapshot + '-' + method.value
  let key = sessionStorage.getItem(slot)
  if (!key) { key = crypto.randomUUID(); sessionStorage.setItem(slot,key) }
  try {
    const order = await writeTrade('orders','POST',{ snapshot, requestKey:key, paymentMethod:method.value })
    sessionStorage.removeItem(slot)
    await router.push('/orders/' + order.orderId)
  } catch (e) {
    if (e.status === 409) { data.value = null; await load() }
    throw e
  }
}
function next() {
  if (phase.value === 'cart' && giftLines.value.length) return router.push('/gift-options')
  if (phase.value === 'payment-method') {
    sessionStorage.setItem('trade-method',method.value)
    return router.push('/checkout')
  }
  return router.push('/payment-method')
}
</script>
<template>
  <p class="breadcrumbs"><RouterLink to="/cart">购物车</RouterLink> › 结算</p>
  <h1>{{ titles[phase] }}</h1>
  <p v-if="error" class="error" role="alert">{{ error }} <button @click="act(load)">重新加载</button></p>
  <p v-if="!data && !error" role="status">正在加载…</p>
  <template v-if="data">
    <p v-if="!data.items.length" class="panel">购物车为空。 <RouterLink to="/search">浏览商品</RouterLink></p>
    <div v-else class="trade-layout"><div>
      <section v-if="phase === 'payment-method'" class="panel">
        <label>选择支付方式 <select v-model="method"><option v-for="(label,key) in methods" :key="key" :value="key">{{ label }}</option></select></label>
      </section>
      <article v-else v-for="item in data.items" :key="item.cartItemId" class="trade-card">
        <div class="trade-row"><ProductImage :src="item.coverUrl" :name="item.name" />
          <div class="trade-info"><RouterLink :to="'/products/'+item.productId"><strong>{{ item.name }}</strong></RouterLink>
            <small>{{ typeNames[item.productType] }}</small>
            <span v-if="item.owned" class="trade-owned">您已拥有此商品</span>
            <small v-if="item.productType === 'BUNDLE'">本次包含 {{ item.components.map(p => p.name).join('、') || '0 件' }}</small>
            <span v-if="item.problem" class="error">{{ item.problem }}</span>
            <select v-if="phase === 'cart'" :value="item.purchaseType" :disabled="busy" aria-label="购买用途" @change="event => { const type=event.target.value; event.target.value=item.purchaseType; act(() => change(item,type)) }">
              <option value="SELF" :disabled="item.owned">用于我的账户</option><option value="GIFT">这是一份礼物</option></select>
            <small v-else>{{ item.purchaseType === 'GIFT' ? '送给 ' + ((item.recipientName && userLabel(item.recipientNickname, item.recipientName)) || '待选择好友') : '用于我的账户' }}</small>
          </div>
          <div class="trade-price"><del v-if="item.discountRate > 0">{{ yuan(item.originalPrice) }}</del><strong>{{ yuan(item.finalPrice) }}</strong>
            <button v-if="phase === 'cart'" :disabled="busy" @click="act(() => remove(item))">移除</button></div>
        </div>
        <div v-if="phase === 'gift-options' && item.purchaseType === 'GIFT'" class="gift-fields">
          <p>来自 {{ userLabel(auth.user?.nickname, auth.user?.username) }}</p>接收者　<button :disabled="busy" @click="act(() => picker(item))">{{ item.recipientName ? userLabel(item.recipientNickname, item.recipientName) : '选择接收人' }}</button>
        </div>
      </article>
      <div v-if="phase === 'cart'" class="actions"><RouterLink to="/search">继续购物</RouterLink><button :disabled="busy" @click="act(() => remove(null))">移除所有项目</button></div>
    </div><aside class="trade-aside"><div class="social-row"><strong>{{ phase === 'checkout' ? '合计' : '预计总额' }}</strong><strong>{{ yuan(data.totalAmount) }}</strong></div>
      <template v-if="phase === 'checkout'"><p>{{ methods[method] }} · {{ userLabel(auth.user?.nickname, auth.user?.username) }}</p><RouterLink to="/payment-method">更改支付方式</RouterLink>
        <p v-if="data.pendingOrderId">确认后将取消待支付订单 #{{ data.pendingOrderId }}，并将旧商品恢复至购物车。</p>
        <button class="primary" :disabled="busy" @click="act(submit)">创建订单并前往支付</button></template>
      <button v-else class="primary" :disabled="busy || data.items.some(i => i.problem && !(phase === 'cart' && i.purchaseType === 'GIFT')) || (phase === 'gift-options' && giftLines.some(i => !i.recipientId))" @click="next">{{ phase === 'cart' && giftLines.length ? '跳转至礼物选项' : phase === 'payment-method' ? '继续，核对订单' : '选择支付方式' }}</button>
    </aside></div>
  </template>
  <dialog v-if="recipientItem" open class="friend-picker" @keydown.esc="recipientItem=null">
    <div class="social-row"><h2>选择礼物接收人</h2><button aria-label="关闭" @click="recipientItem=null">×</button></div>
    <input v-model="search" aria-label="好友名称" placeholder="按好友名称搜索…" autofocus>
    <button v-for="friend in matching" :key="friend.userId" :disabled="busy" @click="act(() => change(recipientItem,'GIFT',friend.userId))">{{ userLabel(friend.nickname, friend.username) }}</button>
    <p v-if="!matching.length">没有匹配的好友</p>
  </dialog>
</template>
