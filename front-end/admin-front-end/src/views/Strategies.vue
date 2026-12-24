<template>
  <div>
    <h2>攻略管理</h2>
    <div class="card">
      <div class="bar">
        <input v-model="query.keyword" placeholder="标题关键词" />
        <select v-model="query.status">
          <option value="">全部状态</option><option :value="0">通过</option><option :value="1">违规</option><option :value="2">审核中</option><option :value="3">编辑中</option>
        </select>
        <button class="primary" @click="(query.current = 1, load())">搜索</button>
        <button class="danger" @click="batchRemove">批量删除</button>
      </div>
      <table>
        <tr>
          <th><input type="checkbox" :checked="allChecked" @change="toggleAll" /></th>
          <th>ID</th><th>标题</th><th>作者</th><th>状态</th><th>违规原因</th><th>点赞/评论/收藏</th><th>创建时间</th><th>操作</th>
        </tr>
        <tr v-for="s in list" :key="s.id">
          <td><input type="checkbox" :value="s.id" v-model="selected" /></td>
          <td>{{ s.id }}</td><td>{{ s.title }}</td><td>{{ s.memberName }}</td>
          <td><span class="tag" :class="statusClass(s.status)">{{ statusText(s.status) }}</span></td>
          <td>{{ reasonText(s.violationReason) }}</td>
          <td>{{ s.likeCount || 0 }} / {{ s.commentCount || 0 }} / {{ s.favoriteCount || 0 }}</td>
          <td>{{ fmt(s.createTime) }}</td>
          <td>
            <button class="small" @click="openDetail(s.id)">详情</button>
            <button class="small" @click="audit(s.id, 0)">通过</button>
            <button class="small" @click="reject(s)">标记违规</button>
          </td>
        </tr>
      </table>
      <Pager :current="query.current" :has-more="list.length < query.size" :total="total" @change="(p) => { query.current = p; load() }" />
    </div>

    <Modal v-model="detailVisible" title="攻略详情">
      <div v-if="detail">
        <p><b>标题：</b>{{ detail.title }}</p>
        <p><b>作者：</b>{{ detail.memberName }}　<b>封面：</b><img v-if="detail.cover" class="thumb" :src="detail.cover" /></p>
        <p><b>内容：</b></p>
        <div style="white-space: pre-wrap; border: 1px solid #eee; padding: 8px; max-height: 360px; overflow: auto">{{ detail.content }}</div>
      </div>
    </Modal>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import Modal from '@/components/Modal.vue'
import Pager from '@/components/Pager.vue'
import { strategyApi } from '@/api'
import { fmt } from '@/utils/form'
import { confirmDo, toast } from '@/utils/ui'

const query = reactive({ current: 1, size: 10, keyword: '', status: '' })
const list = ref([])
const total = ref(0)
const selected = ref([])
const detailVisible = ref(false)
const detail = ref(null)

const allChecked = computed(() => list.value.length > 0 && selected.value.length === list.value.length)
const statusText = (s) => ({ 0: '通过', 1: '违规', 2: '审核中', 3: '编辑中' }[s] ?? s)
const reasonText = (r) => ({ 0: '标题违规', 1: '封面/图片违规', 2: '正文违规' }[r] ?? '')
const statusClass = (s) => (s === 0 ? 'green' : s === 1 ? 'red' : 'gray')

function toggleAll(e) { selected.value = e.target.checked ? list.value.map((x) => x.id) : [] }

async function load() {
  try {
    const params = { current: query.current, size: query.size }
    if (query.keyword) params.keyword = query.keyword
    if (query.status !== '') params.status = query.status
    const data = await strategyApi.page(params)
    list.value = data.records || []
    total.value = data.total || 0
    selected.value = []
  } catch (e) { /* ignore */ }
}

async function audit(id, status, reason) {
  try { await strategyApi.audit(id, status, reason); toast('审核状态已更新'); load() } catch (e) { /* ignore */ }
}

function reject(s) {
  const input = window.prompt('请输入违规原因：0=标题违规，1=封面/图片违规，2=正文违规', '2')
  if (input === null) return
  const r = Number(input)
  if (![0, 1, 2].includes(r)) return toast('违规原因只能为 0、1、2', 'error')
  audit(s.id, 1, r)
}

async function openDetail(id) {
  try { detail.value = await strategyApi.detail(id); detailVisible.value = true } catch (e) { /* ignore */ }
}

async function batchRemove() {
  if (!selected.value.length) return toast('请先勾选攻略', 'error')
  if (!confirmDo(`确定删除选中的 ${selected.value.length} 条攻略？`)) return
  try { await strategyApi.remove(selected.value); toast('已删除'); load() } catch (e) { /* ignore */ }
}

onMounted(load)
</script>
