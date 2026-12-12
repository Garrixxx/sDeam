<script setup>
import { ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { auth, changeProfile, changePassword, signOut } from '../state/auth.js'
import { emailError, passwordError } from '../utils/validation.js'
const router = useRouter(), email = ref(''), nickname = ref(''), oldPassword = ref(''), newPassword = ref(''), confirm = ref(''), busy = ref(false), error = ref(''), message = ref('')
watch(() => auth.user?.email, value => { email.value = value || '' }, { immediate: true })
watch(() => auth.user?.nickname, value => { nickname.value = value || '' }, { immediate: true })

async function act(kind) {
  if (busy.value) return
  error.value = ''; message.value = ''
  if (kind === 'email') error.value = emailError(email.value)
  if (kind === 'nickname') {
    const length = Array.from(nickname.value.replace(/^\p{White_Space}+|\p{White_Space}+$/gu, '')).length
    if (length < 1 || length > 20) error.value = '昵称须为1～20个字符'
  }
  if (kind === 'password') error.value = passwordError(newPassword.value) || (newPassword.value !== confirm.value ? '两次密码不一致' : '')
  if (error.value) return
  busy.value = true
  try {
    if (kind === 'nickname') { await changeProfile({ nickname: nickname.value }); nickname.value = auth.user?.nickname || ''; message.value = '昵称已更新' }
    else if (kind === 'email') { await changeProfile({ email: email.value }); message.value = '邮箱已更新' }
    else if (kind === 'password') { await changePassword({ oldPassword: oldPassword.value, newPassword: newPassword.value }); await router.replace({ path: '/login', query: { changed: '1', redirect: '/account' } }) }
    else { await signOut(); await router.replace('/') }
  } catch (e) { error.value = e.message }
  finally { busy.value = false; oldPassword.value = ''; newPassword.value = ''; confirm.value = '' }
}
</script>
<template><h1>账户管理</h1><template v-if="auth.user"><div class="account-grid"><section class="panel"><h2>账户信息</h2><dl><dt>昵称</dt><dd>{{ auth.user.nickname }}</dd><dt>用户名（不可修改）</dt><dd>{{ auth.user.username }}</dd><dt>邮箱</dt><dd>{{ auth.user.email }}</dd><dt>注册时间</dt><dd>{{ auth.user.createdAt?.replace('T', ' ') }}</dd></dl><button :disabled="busy" @click="act('logout')">退出登录</button></section><div>
  <section class="panel"><h2>修改昵称</h2>
    <form class="stack-form" @submit.prevent="act('nickname')">
      <label for="new-nickname">新昵称</label>
      <input id="new-nickname" v-model="nickname" required autocomplete="nickname">
      <button :disabled="busy">保存昵称</button>
    </form>
  </section>
  <section class="panel"><h2>修改邮箱</h2><form class="stack-form" @submit.prevent="act('email')"><label for="new-email">新邮箱</label><input id="new-email" v-model="email" type="email" maxlength="254" required autocomplete="email"><button :disabled="busy">保存邮箱</button></form></section><section class="panel"><h2>修改密码</h2><p class="muted">修改成功后，所有旧会话失效，需要重新登录。</p><form class="stack-form" @submit.prevent="act('password')"><label for="old-password">当前密码</label><input id="old-password" v-model="oldPassword" type="password" required autocomplete="current-password"><label for="new-password">新密码</label><input id="new-password" v-model="newPassword" type="password" required autocomplete="new-password"><label for="confirm-new">确认新密码</label><input id="confirm-new" v-model="confirm" type="password" required autocomplete="new-password"><button :disabled="busy">修改密码</button></form></section></div></div><p v-if="error" class="error" role="alert">{{ error }}</p><p v-if="message" class="success" role="status">{{ message }}</p></template></template>
