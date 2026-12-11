<script setup>
import { ref, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { register } from '../api/account.js'
import { signIn } from '../state/auth.js'
import { usernameError, emailError, passwordError, safeReturn } from '../utils/validation.js'
const route = useRoute(), router = useRouter()
const registering = computed(() => route.path === '/register')
const username = ref(''), email = ref(''), password = ref(''), confirm = ref(''), show = ref(false), busy = ref(false), error = ref('')
watch(() => route.path, () => { password.value = ''; confirm.value = ''; error.value = ''; show.value = false })
async function submit() {
  if (busy.value) return
  error.value = registering.value ? usernameError(username.value) || emailError(email.value) || passwordError(password.value) || (password.value !== confirm.value ? '两次密码不一致' : '') : (!username.value || !password.value ? '请输入账号和密码' : '')
  if (error.value) return
  busy.value = true
  try {
    if (registering.value) {
      await register({ username: username.value, email: email.value, password: password.value })
      password.value = ''; confirm.value = ''
      await router.push({ path: '/login', query: { registered: '1', redirect: safeReturn(route.query.redirect) } })
    } else { await signIn({ username: username.value, password: password.value }); password.value = ''; await router.replace(safeReturn(route.query.redirect)) }
  } catch (e) { error.value = e.message }
  finally { busy.value = false }
}
</script>
<template><div class="auth-scene"><div class="auth-card"><h1>{{ registering ? '创建 sDeam 账户' : '登录' }}</h1><p v-if="route.query.changed" class="success" role="status">密码已修改，请重新登录。</p><p v-if="route.query.expired" class="error" role="alert">登录状态已失效，请重新登录。</p><p v-if="route.query.unavailable" class="error" role="alert">暂时无法验证登录状态，请稍后重试。</p><p v-if="route.query.registered" class="success" role="status">注册成功，请登录。</p><form class="stack-form" @submit.prevent="submit">
<label for="username">{{ registering ? '用户名（注册后不可修改）' : '用户名或邮箱' }}</label><input id="username" v-model="username" required :autocomplete="registering ? 'username' : 'username'" :maxlength="registering ? 40 : 254">
<template v-if="registering"><label for="email">邮箱</label><input id="email" v-model="email" type="email" maxlength="254" required autocomplete="email"></template>
<label for="password">密码</label><div class="password-field"><input id="password" v-model="password" :type="show ? 'text' : 'password'" :autocomplete="registering ? 'new-password' : 'current-password'" required><button type="button" :aria-pressed="show" @click="show = !show">{{ show ? '隐藏密码' : '显示密码' }}</button></div>
<template v-if="registering"><label for="confirm">确认密码</label><input id="confirm" v-model="confirm" :type="show ? 'text' : 'password'" autocomplete="new-password" required><p class="muted">密码至少8字符，最多72个 UTF-8 字节。</p></template>
<p v-if="error" class="error" role="alert">{{ error }}</p><button class="primary" :disabled="busy">{{ busy ? '正在提交…' : registering ? '注册' : '登录' }}</button></form>
<p><RouterLink class="accent" :to="{ path: registering ? '/login' : '/register', query: { redirect: safeReturn(route.query.redirect) } }">{{ registering ? '已有账户？前往登录' : '没有账户？创建账户' }}</RouterLink></p><p class="muted">sDeam 课程项目账户 · 请勿使用 Steam 账户密码</p></div></div></template>
