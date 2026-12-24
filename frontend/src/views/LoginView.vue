<template>
  <div class="login-wrap">
    <section class="panel login-card">
      <h1>登录</h1>
      <p class="lead">使用管理员分配的账号进入文件防伪管理端。</p>
      <form class="form" @submit.prevent="submit">
        <label>用户名<input v-model.trim="username" autocomplete="username" /></label>
        <label>密码<input v-model="password" type="password" autocomplete="current-password" /></label>
        <p v-if="error" class="msg error">{{ error }}</p>
        <button :disabled="loading">{{ loading ? '登录中...' : '登录' }}</button>
      </form>
    </section>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { authApi, saveSession } from '../api'

const router = useRouter()
const username = ref('')
const password = ref('')
const error = ref('')
const loading = ref(false)

async function submit() {
  error.value = ''
  loading.value = true
  try {
    const payload = await authApi.login(username.value, password.value)
    saveSession(payload)
    router.push('/evidences')
  } catch (err) {
    error.value = err.message
  } finally {
    loading.value = false
  }
}
</script>
