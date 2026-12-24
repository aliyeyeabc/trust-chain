<template>
  <section class="panel">
    <h1>审计日志</h1>
    <p class="lead">记录登录、签发、核验、作废和用户变更。</p>
    <p v-if="error" class="msg error">{{ error }}</p>
    <table class="table">
      <thead>
        <tr><th>时间</th><th>用户</th><th>动作</th><th>对象</th><th>详情</th></tr>
      </thead>
      <tbody>
        <tr v-for="item in items" :key="item.id">
          <td>{{ formatTime(item.created_at) }}</td>
          <td>{{ item.username }}</td>
          <td>{{ item.action }}</td>
          <td>{{ item.target_id }}</td>
          <td>{{ item.detail }}</td>
        </tr>
      </tbody>
    </table>
  </section>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { api } from '../api'

const items = ref([])
const error = ref('')

function formatTime(value) {
  return value ? new Date(value).toLocaleString() : '-'
}

onMounted(async () => {
  try {
    items.value = await api('/api/audit')
  } catch (err) {
    error.value = err.message
  }
})
</script>
