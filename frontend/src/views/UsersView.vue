<template>
  <section class="panel">
    <h1>用户管理</h1>
    <p class="lead">管理员创建签发员和核验员。第一期不预置演示账号。</p>
    <form class="form" @submit.prevent="createUser">
      <label>用户名<input v-model.trim="form.username" /></label>
      <label>显示名<input v-model.trim="form.displayName" /></label>
      <label>密码<input v-model="form.password" type="password" /></label>
      <label>角色
        <select v-model="form.role">
          <option value="ISSUER">签发员</option>
          <option value="VERIFIER">核验员</option>
          <option value="ADMIN">管理员</option>
        </select>
      </label>
      <p v-if="error" class="msg error">{{ error }}</p>
      <button>创建用户</button>
    </form>
    <table class="table" style="margin-top: 24px;">
      <thead>
        <tr><th>用户名</th><th>角色</th><th>状态</th><th></th></tr>
      </thead>
      <tbody>
        <tr v-for="user in users" :key="user.id">
          <td>{{ user.username }}</td>
          <td>{{ user.role }}</td>
          <td>{{ user.enabled ? '启用' : '停用' }}</td>
          <td>
            <button class="secondary" @click="toggle(user)">{{ user.enabled ? '停用' : '启用' }}</button>
          </td>
        </tr>
      </tbody>
    </table>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { api } from '../api'

const users = ref([])
const error = ref('')
const form = reactive({
  username: '',
  displayName: '',
  password: '',
  role: 'ISSUER'
})

async function load() {
  users.value = await api('/api/users')
}

async function createUser() {
  error.value = ''
  try {
    await api('/api/users', { method: 'POST', body: JSON.stringify(form) })
    form.username = ''
    form.displayName = ''
    form.password = ''
    await load()
  } catch (err) {
    error.value = err.message
  }
}

async function toggle(user) {
  error.value = ''
  try {
    await api(`/api/users/${user.id}/enabled`, {
      method: 'POST',
      body: JSON.stringify({ enabled: !user.enabled })
    })
    await load()
  } catch (err) {
    error.value = err.message
  }
}

onMounted(load)
</script>
