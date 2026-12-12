<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { methods, readTrade, states, writeTrade, yuan } from '../api/trade.js'
import ProductImage from '../components/ProductImage.vue'
import { userLabel } from '../utils/user.js'
import PageNav from '../components/PageNav.vue'

const paymentLabels = { ...methods, TEST_SIMULATED: '测试支付' }
const route=useRoute()
const section=computed(() => route.path.split('/')[1])
const id=computed(() => route.params.id)
const title=computed(() => ({orders:id.value?'订单详情':'我的订单',library:id.value?'拥有详情':'游戏库',gifts:'收到的礼物'})[section.value])
const data=ref(null), error=ref(''), message=ref(''), busy=ref(false), filter=ref('ALL'), page=ref(1)
const clock=ref(Date.now()), deadline=ref(0)
let timer, version=0
onMounted(() => { timer=setInterval(() => clock.value=Date.now(),1000) })
onBeforeUnmount(() => clearInterval(timer))
const seconds=computed(() => Math.max(0,Math.ceil((deadline.value-clock.value)/1000)))
async function load() {
  const seq=++version
  const path=route.path.slice(1)
  const result=await readTrade(path,section.value==='orders' && !id.value ? {filter:filter.value,page:page.value} : undefined)
  if(seq!==version) return
  data.value=result
  deadline.value=Date.now() + (result.remainingSeconds || 0)*1000
}
watch([() => route.path,filter,page],async () => {
  error.value=''; message.value=''; data.value=null
  try { await load() } catch(e) { error.value=e.message }
},{immediate:true})
async function act(path,success) {
  if(busy.value) return
  busy.value=true; error.value=''; message.value=''
  try {
    const result=await writeTrade(path)
    message.value=result?.status==='CANCELLED' ? '订单已超时，商品已恢复至购物车' : success
    if(path.endsWith('/refund')) { data.value=null; return }
    await load()
  } catch(e) { error.value=e.message } finally { busy.value=false }
}
function refund() {
  if(window.confirm('确认按原始成交价格退款并移除此游戏？')) act('library/'+id.value+'/refund','已退款，游戏已移出游戏库')
}
</script>
<template><h1>{{ title }}</h1>
  <p v-if="error" class="error" role="alert">{{ error }} <button @click="load().catch(e => error=e.message)">刷新</button></p>
  <p v-if="message" class="success" role="status">{{ message }}</p>
  <div v-if="section==='orders' && !id" class="actions"><button v-for="(label,key) in {ALL:'全部订单',PENDING_PAYMENT:'待支付',PAID:'已支付'}" :key="key" :aria-pressed="filter===key" @click="filter=key;page=1">{{ label }}</button></div>
  <p v-if="!data && !error && !message">正在加载…</p>
  <template v-if="data">
    <template v-if="section==='orders' && !id">
      <p v-if="!data.items.length" class="panel">暂无订单</p>
      <RouterLink v-for="order in data.items" :key="order.orderId" :to="'/orders/'+order.orderId" class="trade-card social-row"><strong>订单 #{{ order.orderId }}</strong><span>{{ states[order.status] }}　{{ yuan(order.totalAmount) }}　›</span></RouterLink>
      <PageNav :page="data.page" :total-pages="data.totalPages" @change="p => page=p" />
    </template>
    <div v-else-if="section==='orders'" class="trade-layout">
      <div><article v-for="item in data.items" :key="item.orderItemId" class="trade-card">
        <div class="trade-row"><ProductImage :src="item.coverUrl" :name="item.name"/><div class="trade-info"><strong>{{ item.name }}</strong><small>{{ item.purchaseType==='GIFT'?'送给 '+userLabel(item.recipientNickname,item.recipientName):'用于我的账户' }}</small></div><strong>{{ yuan(item.finalPrice) }}</strong></div>
        <p v-for="part in item.components" :key="part.componentId">{{ part.name }}　{{ yuan(part.finalPrice) }} </p>
        <p v-for="refund in item.refunds" :key="refund.refundId">{{ {PENDING:'退款待处理',SUCCESS:'已退款',REJECTED:'退款已拒绝'}[refund.status] }}　{{ yuan(refund.amount) }} · {{ refund.reason }}</p>
      </article></div><aside class="trade-aside"><h2>订单 #{{ id }}</h2><p>{{ states[data.status] }} · {{ paymentLabels[data.paymentMethod] || data.paymentMethod }}</p>
        <strong>{{ yuan(data.totalAmount) }}</strong>
        <template v-if="data.status==='PENDING_PAYMENT'"><p>剩余 {{ Math.floor(seconds/60) }}:{{ String(seconds%60).padStart(2,'0') }}</p>
          <button class="primary" :disabled="busy" @click="act('orders/'+id+'/pay','支付成功')">{{ seconds?'确认支付':'检查超时状态' }}</button>
          <button :disabled="busy" @click="act('orders/'+id+'/cancel','订单已取消，商品已恢复至购物车')">取消订单</button></template>
        <RouterLink v-else to="/library">进入游戏库</RouterLink></aside>
    </div>
    <template v-else-if="section==='library'">
      <p v-if="!id && !data.length" class="panel">游戏库为空</p>
      <article v-for="item in (id ? [data] : data)" :key="item.libraryId" class="trade-card trade-row">
        <ProductImage v-if="id" :src="item.coverUrl" :name="item.name" />
        <div class="trade-info">
          <strong v-if="id">{{ item.name }}</strong>
          <RouterLink v-else :to="'/library/'+item.libraryId"><strong>{{ item.name }}</strong></RouterLink>
          <small v-if="item.productType === 'GAME'">游玩时间 {{ item.playtimeMinutes }} 分钟</small>
          <small>入库时间 {{ item.acquiredAt?.replace('T', ' ') }}</small>
          <template v-if="id">
            <small>{{ item.refundProblem || '可按成交价 '+yuan(item.finalPrice)+' 申请退款' }}</small>
            <button v-if="!item.refundProblem" :disabled="busy" @click="refund">申请退款</button>
          </template>
        </div>
      </article>
    </template>
    <template v-else><p v-if="!data.length" class="panel">暂无收到的礼物</p>
      <article v-for="gift in data" :key="gift.giftId" class="trade-card"><h2>{{ gift.name }}</h2><p>来自 {{ userLabel(gift.senderNickname,gift.senderName) }} · {{ states[gift.status] }}</p>
        <div v-if="gift.status==='PENDING'" class="actions"><button :disabled="busy" @click="act('gifts/'+gift.giftId+'/accept','已领取礼物')">领取礼物</button><button :disabled="busy" @click="act('gifts/'+gift.giftId+'/decline','已拒收并为赠送者退款')">拒收</button></div>
      </article></template>
  </template>
</template>
