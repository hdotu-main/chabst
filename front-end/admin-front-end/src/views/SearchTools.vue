<template>
  <div>
    <h2>搜索与知识库</h2>
    <div class="card">
      <h3>Elasticsearch 数据同步</h3>
      <p class="muted">用于将数据库数据同步到 ES 索引；清空操作不可恢复，请谨慎使用。</p>
      <div class="bar">
        <button class="primary" :disabled="busy" @click="run('商品导入ES', searchApi.esProductImport)">商品导入ES</button>
        <button @click="run('会员导入ES', searchApi.esMemberImport)">会员导入ES</button>
        <button class="primary" @click="run('攻略导入ES', searchApi.esStrategyImport)">攻略导入ES</button>
        <button class="danger" @click="confirmRun('清空ES商品', searchApi.esProductClear)">清空ES商品</button>
        <button class="danger" @click="confirmRun('清空ES会员', searchApi.esMemberClear)">清空ES会员</button>
        <button class="danger" @click="confirmRun('清空ES攻略', searchApi.esStrategyClear)">清空ES攻略</button>
      </div>
    </div>
    <div class="card">
      <h3>AI 客服知识库</h3>
      <div class="bar">
        <button class="primary" :disabled="busy" @click="run('同步AI客服知识库', searchApi.knowledgeSync)">同步AI客服知识库</button>
      </div>
    </div>
    <div class="card">
      <h3>操作日志</h3>
      <pre style="white-space: pre-wrap; margin: 0">{{ logs || '暂无操作' }}</pre>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { searchApi } from '@/api'
import { toast } from '@/utils/ui'

const busy = ref(false)
const logs = ref('')

function append(msg) { logs.value = `[${new Date().toLocaleTimeString()}] ${msg}\n` + logs.value }

async function run(name, fn) {
  busy.value = true
  try {
    const data = await fn()
    append(`${name} 成功${data !== undefined && data !== null ? '，返回：' + JSON.stringify(data) : ''}`)
    toast(name + '成功')
  } catch (e) {
    append(`${name} 失败：${e.message}`)
  } finally {
    busy.value = false
  }
}

function confirmRun(name, fn) {
  if (window.confirm(`确定执行「${name}」？该操作可能影响线上搜索数据。`)) run(name, fn)
}
</script>
