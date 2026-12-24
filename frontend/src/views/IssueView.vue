<template>
  <section class="panel">
    <h1>签发文件</h1>
    <p class="lead">服务端会重新计算文件哈希，签名后写入 FISCO BCOS。文件原文只保存在本地存储。</p>
    <form class="form" @submit.prevent="submit">
      <label>选择文件<input type="file" @change="onFile" /></label>
      <label>备注<textarea v-model.trim="remark" rows="3" placeholder="可选，不上链"></textarea></label>
      <p v-if="error" class="msg error">{{ error }}</p>
      <p v-if="result" class="msg ok">签发成功，存证编号 {{ result.evidenceNo }}</p>
      <button :disabled="loading || !file">{{ loading ? '签发中...' : '签发并上链' }}</button>
    </form>
  </section>
</template>

<script setup>
import { ref } from 'vue'
import { api } from '../api'

const file = ref(null)
const remark = ref('')
const error = ref('')
const result = ref(null)
const loading = ref(false)

function onFile(event) {
  file.value = event.target.files[0] || null
}

async function submit() {
  error.value = ''
  result.value = null
  loading.value = true
  try {
    const body = new FormData()
    body.append('file', file.value)
    if (remark.value) {
      body.append('remark', remark.value)
    }
    result.value = await api('/api/evidences', { method: 'POST', body })
  } catch (err) {
    error.value = err.message
  } finally {
    loading.value = false
  }
}
</script>
