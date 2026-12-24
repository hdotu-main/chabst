<template>
  <div>
    <h2>会员管理</h2>
    <div class="card">
      <div class="bar">
        <input v-model="keyword" placeholder="昵称 / 用户名 / 手机号" />
        <button class="primary" :disabled="loading" @click="load">{{ loading ? '加载中...' : '刷新/搜索' }}</button>
        <span class="muted">共 {{ list.length }} 名会员</span>
      </div>
      <table>
        <tr><th>ID</th><th>头像</th><th>昵称</th><th>用户名</th><th>手机号</th><th>积分</th><th>关注/粉丝</th><th>攻略</th><th>状态</th><th>创建时间</th><th>操作</th></tr>
        <tr v-for="m in filtered" :key="m.id">
          <td>{{ m.id }}</td>
          <td><img v-if="m.avatar" class="thumb" :src="m.avatar" /></td>
          <td>{{ m.nickname }}</td>
          <td>{{ m.username }}</td>
          <td>{{ m.phone }}</td>
          <td>{{ m.points }}</td>
          <td>{{ m.followCount }} / {{ m.fanCount }}</td>
          <td>{{ m.strategyCount }}</td>
          <td>{{ m.status === 1 ? '正常' : (m.status ?? '-') }}</td>
          <td>{{ fmt(m.createTime) }}</td>
          <td><button class="small" @click="openPoints(m)">调整积分</button></td>
        </tr>
      </table>
    </div>

    <Modal v-model="visible" title="调整会员积分">
      <div class="form-grid">
        <label>会员</label><span>{{ current?.nickname }}（当前 {{ current?.points }} 分）</span>
        <label>操作</label>
        <select v-model="mode"><option value="set">设置为</option><option value="add">增加/扣减</option></select>
        <label>积分</label><input v-model="points" type="number" />
        <label></label><button class="primary" @click="submitPoints">确定</button>
      </div>
    </Modal>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import Modal from '@/components/Modal.vue'
import { memberApi } from '@/api'
import { fmt } from '@/utils/form'
import { toast } from '@/utils/ui'

const list = ref([])
const loading = ref(false)
const keyword = ref('')
const visible = ref(false)
const current = ref(null)
const mode = ref('set')
const points = ref('')

const filtered = computed(() => {
  const k = keyword.value.trim().toLowerCase()
  if (!k) return list.value
  return list.value.filter((m) => [m.nickname, m.username, m.phone].some((v) => String(v || '').toLowerCase().includes(k)))
})

async function load() {
  loading.value = true
  try { list.value = (await memberApi.listAll()) || [] } catch (e) { /* ignore */ } finally { loading.value = false }
}

function openPoints(m) {
  current.value = m
  mode.value = 'set'
  points.value = m.points ?? 0
  visible.value = true
}

async function submitPoints() {
  if (points.value === '') return toast('请输入积分', 'error')
  try {
    if (mode.value === 'set') await memberApi.updatePoints(current.value.id, points.value)
    else await memberApi.addPoints(current.value.id, points.value)
    toast('积分已更新')
    visible.value = false
    load()
  } catch (e) { /* ignore */ }
}

onMounted(load)
</script>
