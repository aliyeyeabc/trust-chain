<template>
  <section class="panel">
    <h1>核验文件</h1>
    <p class="lead">可以只上传文件，也可以同时提供存证编号。核验以链上记录为准。</p>
    <form class="form" @submit.prevent="submit">
      <label>存证编号<input v-model.trim="evidenceNo" placeholder="可选，例如 EV202612230001" /></label>
      <label>待验文件<input type="file" @change="onFile" /></label>
      <p v-if="error" class="msg error">{{ error }}</p>
      <button :disabled="loading">{{ loading ? '核验中...' : '开始核验' }}</button>
    </form>
    <div v-if="result" class="stack" style="margin-top: 24px;">
      <p class="msg" :class="result.passed ? 'ok' : 'warn'">{{ result.message }}</p>
      <div>结果代码：{{ result.code }}</div>
      <div v-if="result.evidenceNo">存证编号：{{ result.evidenceNo }}</div>
      <div v-if="result.sha256">文件哈希：{{ result.sha256 }}</div>
      <div v-if="result.chainStatus">链上状态：{{ result.chainStatus }}</div>
      <div v-if="result.fileName">登记文件名：{{ result.fileName }}</div>
    </div>
  </section>
</template>

<script setup>
import { ref } from 'vue'
import { api } from '../api'

const evidenceNo = ref('')
const file = ref(null)
const error = ref('')
const result = ref(null)
const loading = ref(false)

function onFile(event) {
  file.value = event.target.files[0] || null
}

async function submit() {
  error.value = ''
  result.value = null
  if (!file.value && !evidenceNo.value) {
    error.value = '请上传文件或填写存证编号'
    return
  }
  loading.value = true
  try {
    const body = new FormData()
    if (evidenceNo.value) {
      body.append('evidenceNo', evidenceNo.value)
      if (file.value) {
        body.append('file', file.value)
      }
      result.value = await api('/api/verify/evidence', { method: 'POST', body })
    } else {
      body.append('file', file.value)
      result.value = await api('/api/verify/file', { method: 'POST', body })
    }
  } catch (err) {
    error.value = err.message
  } finally {
    loading.value = false
  }
}
</script>
