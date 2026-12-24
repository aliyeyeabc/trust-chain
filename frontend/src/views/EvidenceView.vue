<template>
  <section class="panel">
    <h1>存证记录</h1>
    <p class="lead">查看已提交的存证。签发员和管理员可以作废仍有效的记录。</p>
    <p v-if="error" class="msg error">{{ error }}</p>
    <table class="table">
      <thead>
        <tr>
          <th>编号</th>
          <th>文件</th>
          <th>业务状态</th>
          <th>链上状态</th>
          <th>签发时间</th>
          <th></th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="item in items" :key="item.evidenceNo">
          <td>{{ item.evidenceNo }}</td>
          <td>{{ item.fileName }}</td>
          <td>{{ item.bizStatus }}</td>
          <td>{{ item.chainStatus || '-' }}</td>
          <td>{{ formatTime(item.issuedAt) }}</td>
          <td>
            <button
              v-if="canRevoke && item.chainStatus === 'ACTIVE'"
              class="secondary"
              @click="revoke(item)"
            >作废</button>
          </td>
        </tr>
      </tbody>
    </table>
  </section>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { api, getStoredUser } from '../api'

const items = ref([])
const error = ref('')
const canRevoke = ['ADMIN', 'ISSUER'].includes(getStoredUser()?.role)

function formatTime(value) {
  return value ? new Date(value).toLocaleString() : '-'
}

async function load() {
  error.value = ''
  try {
    items.value = await api('/api/evidences')
  } catch (err) {
    error.value = err.message
  }
}

async function revoke(item) {
  const reason = window.prompt(`作废 ${item.evidenceNo} 的原因`)
  if (!reason) {
    return
  }
  try {
    await api(`/api/evidences/${item.evidenceNo}/revoke`, {
      method: 'POST',
      body: JSON.stringify({ reason })
    })
    await load()
  } catch (err) {
    error.value = err.message
  }
}

onMounted(load)
</script>
