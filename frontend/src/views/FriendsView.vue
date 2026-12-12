<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { refreshUnread } from '../state/auth.js'
import { searchUsers } from '../api/account.js'
import * as api from '../api/friends.js'
import PageNav from '../components/PageNav.vue'
const friends = ref(null), requests = ref(null), results = ref(null), keyword = ref(''), error = ref(''), message = ref(''), busy = ref(false), loading = ref(false)
let searchId = 0, alive = true
onBeforeUnmount(() => { alive = false; searchId++ })
async function load(page = 1, requestPage = 1) {
  loading.value = true; error.value = ''
  try {
    const [f, r] = await Promise.all([api.getFriends({ page }), api.getRequests({ page: requestPage })])
    if (!alive) return
    friends.value = f; requests.value = r
    if (results.value) await search(results.value.page)
    if (f.page > Math.max(1, f.totalPages) || r.page > Math.max(1, r.totalPages)) return load(Math.min(f.page, Math.max(1, f.totalPages)), Math.min(r.page, Math.max(1, r.totalPages)))
  } catch (e) { if (alive) error.value = e.message }
  finally { if (alive) loading.value = false }
}
async function search(page = 1) {
  const id = ++searchId
  const name = keyword.value
  if (!name.trim()) { error.value = '请输入完整用户名或昵称'; return }
  loading.value = true; error.value = ''
  try { const data = await searchUsers({ keyword: name, page }); if (alive && id === searchId && keyword.value === name) results.value = data }
  catch (e) { if (alive && id === searchId) error.value = e.message }
  finally { if (alive && id === searchId) loading.value = false }
}
async function act(kind, id) {
  if (busy.value) return
  if (kind === 'remove' && !window.confirm('确定删除这位好友吗？')) return
  busy.value = true; error.value = ''; message.value = ''
  try {
    if (kind === 'send') { await api.sendRequest(id); message.value = '好友申请已发送' }
    else if (kind === 'remove') { await api.removeFriend(id); message.value = '好友已删除' }
    else { await api.handleRequest(id, kind === 'accept'); message.value = kind === 'accept' ? '已接受好友申请' : '已拒绝好友申请' }
    await load(friends.value?.page, requests.value?.page); await refreshUnread()
  } catch (e) { if ([404, 409].includes(e.status)) await load(); error.value = e.message }
  finally { busy.value = false }
}
onMounted(() => load())
</script>
<template><h1>好友</h1><p v-if="error" class="error" role="alert">{{ error }}</p><p v-if="message" class="success" role="status">{{ message }}</p><p v-if="loading" role="status">正在加载…</p><button :disabled="loading || busy" @click="load()">刷新好友及申请</button>
<section class="panel"><h2>搜索并添加好友</h2><form class="inline-form" @submit.prevent="search()"><label for="friend-keyword">用户名或昵称</label><input id="friend-keyword" v-model="keyword" placeholder="输入完整用户名或昵称" maxlength="50" required @input="results = null"><button :disabled="loading || busy">搜索用户</button></form><template v-if="results"><p v-if="!results.items.length">未找到匹配用户</p><div v-for="user in results.items" :key="user.userId" class="social-row"><div><strong>{{ user.nickname }}</strong> <small>@{{ user.username }}</small></div><span v-if="user.relationStatus === 'SELF'">这是你</span><span v-else-if="user.relationStatus === 'FRIEND'">已是好友</span><span v-else-if="user.relationStatus === 'REQUEST_SENT'">已发送申请</span><span v-else-if="user.relationStatus === 'REQUEST_RECEIVED'">已收到申请，请在下方处理</span><button v-else :disabled="busy || loading" @click="act('send', user.userId)">添加好友</button></div><PageNav :page="results.page" :total-pages="results.totalPages" :busy="loading || busy" @change="search" /></template></section>
<section id="requests" class="panel"><h2>收到的好友申请</h2><template v-if="requests"><p v-if="!requests.items.length">暂无待处理申请</p><div v-for="item in requests.items" :key="item.friendshipId" class="social-row"><span>{{ item.requesterNickname }} <small>@{{ item.requesterUsername }}</small><small>{{ item.createdAt?.replace('T', ' ') }}</small></span><div class="actions"><button :disabled="busy || loading" @click="act('accept', item.friendshipId)">接受</button><button :disabled="busy || loading" @click="act('reject', item.friendshipId)">拒绝</button></div></div><PageNav :page="requests.page" :total-pages="requests.totalPages" :busy="loading || busy" @change="p => load(friends?.page, p)" /></template></section>
<section class="panel"><h2>我的好友 <span v-if="friends">（{{ friends.total }}）</span></h2><template v-if="friends"><p v-if="!friends.items.length">还没有好友，试着搜索用户名或昵称发送申请。</p><div v-for="friend in friends.items" :key="friend.userId" class="social-row"><div><strong>{{ friend.nickname }}</strong> <small>@{{ friend.username }}</small></div><button :disabled="busy || loading" @click="act('remove', friend.userId)">删除好友</button></div><PageNav :page="friends.page" :total-pages="friends.totalPages" :busy="loading || busy" @change="p => load(p, requests?.page)" /></template></section></template>
