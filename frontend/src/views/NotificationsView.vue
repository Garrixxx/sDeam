<script setup>
import { ref, onMounted } from 'vue'
import * as api from '../api/notifications.js'
import { refreshUnread } from '../state/auth.js'
import PageNav from '../components/PageNav.vue'
const data = ref(null), error = ref(''), busy = ref(false), loading = ref(false)
const labels = { FRIEND_REQUEST: '好友申请', FRIEND_ACCEPTED: '申请已通过', GIFT_RECEIVED: '收到礼物' }
async function load(page = 1) {
  loading.value = true; error.value = ''
  try { data.value = await api.getNotifications({ page }); await refreshUnread() }
  catch (e) { error.value = e.message } finally { loading.value = false }
}
async function read(id) {
  if (busy.value) return
  busy.value = true; error.value = ''
  try { if (id) await api.markRead(id); else await api.markAllRead(); await load(data.value?.page) }
  catch (e) { error.value = e.message } finally { busy.value = false }
}
onMounted(() => load())
</script>
<template><h1>消息通知</h1><div class="actions"><button :disabled="busy || loading" @click="read()">全部标记已读</button><button :disabled="busy || loading" @click="load(data?.page)">刷新消息</button></div><p v-if="error" class="error" role="alert">{{ error }}</p><p v-if="loading" role="status">正在加载消息…</p><template v-if="data"><p v-if="!data.items.length" class="panel">暂无消息</p><article v-for="item in data.items" :key="item.notificationId" class="notification panel" :class="{ unread: !item.isRead }"><div class="social-row"><h2>{{ labels[item.type] || '通知' }}</h2><span>{{ item.isRead ? '已读' : '未读' }}</span></div><p v-if="item.senderUsername" class="muted">来自 {{ item.senderNickname }} <small>@{{ item.senderUsername }}</small></p><p class="plain-text">{{ item.content }}</p><p class="muted">{{ item.createdAt?.replace('T', ' ') }}</p><div class="actions"><button v-if="!item.isRead" :disabled="busy || loading" @click="read(item.notificationId)">标记已读</button><RouterLink v-if="item.type === 'FRIEND_REQUEST'" class="accent" to="/friends#requests">查看当前待处理申请</RouterLink><RouterLink v-if="item.type === 'FRIEND_ACCEPTED'" class="accent" to="/friends">查看好友</RouterLink><RouterLink v-if="item.type === 'GIFT_RECEIVED'" to="/gifts">查看收到的礼物</RouterLink></div></article><PageNav :page="data.page" :total-pages="data.totalPages" :busy="busy || loading" @change="load" /></template></template>
