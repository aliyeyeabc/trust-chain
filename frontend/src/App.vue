<template>
  <router-view v-if="isLogin" />
  <div v-else class="shell">
    <aside class="sidebar">
      <div class="brand">
        <strong>Trust Chain</strong>
        <span>文件防伪管理端</span>
      </div>
      <nav>
        <router-link to="/evidences">存证记录</router-link>
        <router-link v-if="canIssue" to="/issue">签发文件</router-link>
        <router-link to="/verify">核验文件</router-link>
        <router-link v-if="isAdmin" to="/users">用户管理</router-link>
        <router-link v-if="isAdmin" to="/audit">审计日志</router-link>
      </nav>
      <div class="sidebar-foot">
        <div>{{ user?.displayName || user?.username }}</div>
        <small>{{ roleLabel }}</small>
        <button class="linkish" @click="logout">退出登录</button>
      </div>
    </aside>
    <main class="content">
      <router-view />
    </main>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { authApi, clearSession, getStoredUser } from './api'

const route = useRoute()
const router = useRouter()
const user = computed(() => getStoredUser())
const isLogin = computed(() => route.path === '/login')
const isAdmin = computed(() => user.value?.role === 'ADMIN')
const canIssue = computed(() => ['ADMIN', 'ISSUER'].includes(user.value?.role))
const roleLabel = computed(() => ({
  ADMIN: '管理员',
  ISSUER: '签发员',
  VERIFIER: '核验员'
}[user.value?.role] || ''))

async function logout() {
  try {
    await authApi.logout()
  } catch (error) {
    // still clear local session
  }
  clearSession()
  router.push('/login')
}
</script>
