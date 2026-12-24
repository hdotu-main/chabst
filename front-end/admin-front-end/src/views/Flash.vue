<template>
  <div>
    <h2>秒杀管理</h2>
    <div class="tabs">
      <button :class="{ active: tab === 'promotion' }" @click="tab = 'promotion'; loadPromotion()">秒杀活动</button>
      <button :class="{ active: tab === 'session' }" @click="tab = 'session'; loadSession()">秒杀场次</button>
      <button :class="{ active: tab === 'relation' }" @click="tab = 'relation'; loadRelation()">秒杀商品</button>
    </div>

    <div v-if="tab === 'promotion'" class="card">
      <div class="bar">
        <input v-model="pQuery.title" placeholder="活动标题" />
        <button class="primary" @click="(pQuery.current = 1, loadPromotion())">搜索</button>
        <button @click="openPromotion()">新增活动</button>
      </div>
      <table>
        <tr><th>ID</th><th>标题</th><th>状态</th><th>开始日期</th><th>结束日期</th><th>操作</th></tr>
        <tr v-for="p in promotions" :key="p.id">
          <td>{{ p.id }}</td><td>{{ p.title }}</td>
          <td><span class="tag" :class="p.status === 1 ? 'green' : 'gray'">{{ p.status === 1 ? '启用' : '禁用' }}</span></td>
          <td>{{ p.startDate }}</td><td>{{ p.endDate }}</td>
          <td>
            <button class="small" @click="openPromotion(p)">编辑</button>
            <button class="small" @click="togglePromotion(p)">{{ p.status === 1 ? '禁用' : '启用' }}</button>
            <button class="small danger" @click="removePromotion(p)">删除</button>
          </td>
        </tr>
      </table>
      <Pager :current="pQuery.current" :has-more="promotions.length < pQuery.size" :total="pTotal" @change="(p) => { pQuery.current = p; loadPromotion() }" />
    </div>

    <div v-if="tab === 'session'" class="card">
      <div class="bar"><button class="primary" @click="loadSession">刷新</button><button @click="openSession()">新增场次</button></div>
      <table>
        <tr><th>ID</th><th>场次名称</th><th>状态</th><th>开始时间</th><th>结束时间</th><th>操作</th></tr>
        <tr v-for="s in sessions" :key="s.id">
          <td>{{ s.id }}</td><td>{{ s.name }}</td>
          <td>{{ s.status === 1 ? '启用' : '禁用' }}</td>
          <td>{{ fmt(s.startTime) }}</td><td>{{ fmt(s.endTime) }}</td>
          <td>
            <button class="small" @click="openSession(s)">编辑</button>
            <button class="small" @click="toggleSession(s)">{{ s.status === 1 ? '禁用' : '启用' }}</button>
            <button class="small danger" @click="removeSession(s)">删除</button>
          </td>
        </tr>
      </table>
    </div>

    <div v-if="tab === 'relation'" class="card">
      <div class="bar">
        <input v-model.number="rQuery.flashPromotionId" placeholder="活动ID" class="small-input" />
        <input v-model.number="rQuery.flashPromotionSessionId" placeholder="场次ID" class="small-input" />
        <button class="primary" @click="(rQuery.current = 1, loadRelation())">搜索</button>
        <button @click="openRelation()">新增秒杀商品</button>
      </div>
      <table>
        <tr><th>ID</th><th>活动ID</th><th>场次ID</th><th>商品ID</th><th>秒杀价</th><th>限购</th><th>操作</th></tr>
        <tr v-for="r in relations" :key="r.id">
          <td>{{ r.id }}</td><td>{{ r.flashPromotionId }}</td><td>{{ r.flashPromotionSessionId }}</td>
          <td>{{ r.productId }}</td><td>{{ r.flashPromotionPrice }}</td><td>{{ r.flashPromotionLimit }}</td>
          <td>
            <button class="small" @click="openRelation(r)">编辑</button>
            <button class="small danger" @click="removeRelation(r)">删除</button>
          </td>
        </tr>
      </table>
      <Pager :current="rQuery.current" :has-more="relations.length < rQuery.size" :total="rTotal" @change="(p) => { rQuery.current = p; loadRelation() }" />
    </div>

    <Modal v-model="visible" :title="modalTitle">
      <div class="bar"><button @click="fillPreset">填入示例数据</button></div>
      <div v-if="modalType === 'promotion'" class="form-grid">
        <label>标题</label><input v-model="pForm.title" />
        <label>状态</label><select v-model.number="pForm.status"><option :value="1">启用</option><option :value="0">禁用</option></select>
        <label>开始日期</label><input v-model="pForm.startDate" type="date" />
        <label>结束日期</label><input v-model="pForm.endDate" type="date" />
        <label></label><button class="primary" @click="savePromotion">保存</button>
      </div>
      <div v-if="modalType === 'session'" class="form-grid">
        <label>场次名称</label><input v-model="sForm.name" />
        <label>状态</label><select v-model.number="sForm.status"><option :value="1">启用</option><option :value="0">禁用</option></select>
        <label>开始时间</label><input v-model="sForm.startTime" type="datetime-local" step="1" />
        <label>结束时间</label><input v-model="sForm.endTime" type="datetime-local" step="1" />
        <label></label><button class="primary" @click="saveSession">保存</button>
      </div>
      <div v-if="modalType === 'relation'" class="form-grid">
        <label>活动ID</label><input v-model.number="rForm.flashPromotionId" type="number" />
        <label>场次ID</label><input v-model.number="rForm.flashPromotionSessionId" type="number" />
        <label>商品ID</label><input v-model.number="rForm.productId" type="number" />
        <label>秒杀价</label><input v-model.number="rForm.flashPromotionPrice" type="number" step="0.1" />
        <label>限购数量</label><input v-model.number="rForm.flashPromotionLimit" type="number" />
        <label></label><button class="primary" @click="saveRelation">保存</button>
      </div>
    </Modal>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import Modal from '@/components/Modal.vue'
import Pager from '@/components/Pager.vue'
import { flashApi } from '@/api'
import { presets } from '@/presets'
import { clean, fmt } from '@/utils/form'
import { confirmDo, toast } from '@/utils/ui'

const tab = ref('promotion')
const visible = ref(false)
const modalType = ref('promotion')
const modalTitle = computed(() => ({ promotion: '秒杀活动', session: '秒杀场次', relation: '秒杀商品' }[modalType.value] + '维护'))

const pQuery = reactive({ current: 1, size: 10, title: '' })
const promotions = ref([])
const pTotal = ref(0)
const pForm = reactive({})
const sForm = reactive({})
const rForm = reactive({})
const sessions = ref([])
const rQuery = reactive({ current: 1, size: 10, flashPromotionId: '', flashPromotionSessionId: '' })
const relations = ref([])
const rTotal = ref(0)

async function loadPromotion() {
  try {
    const data = await flashApi.promotionPage(clean(pQuery))
    promotions.value = data.records || []
    pTotal.value = data.total || 0
  } catch (e) { /* ignore */ }
}

async function loadSession() {
  try { sessions.value = (await flashApi.sessionList()) || [] } catch (e) { /* ignore */ }
}

async function loadRelation() {
  try {
    const data = await flashApi.relationPage(clean(rQuery))
    relations.value = data.records || []
    rTotal.value = data.total || 0
  } catch (e) { /* ignore */ }
}

function toDateTimeInput(v) {
  if (!v) return ''
  let str = String(v).replace(' ', 'T')
  if (str.includes('T')) return str.slice(0, 19)
  if (str.length >= 8) return '2026-01-01T' + str.slice(0, 8)
  return str
}

function show(type, data = {}) {
  modalType.value = type
  visible.value = true
  if (type === 'promotion') Object.assign(pForm, { id: data.id ?? null, title: data.title ?? '', status: data.status ?? 1, startDate: data.startDate ?? '', endDate: data.endDate ?? '' })
  if (type === 'session') Object.assign(sForm, { id: data.id ?? null, name: data.name ?? '', status: data.status ?? 1, startTime: toDateTimeInput(data.startTime), endTime: toDateTimeInput(data.endTime) })
  if (type === 'relation') Object.assign(rForm, { id: data.id ?? null, flashPromotionId: data.flashPromotionId ?? '', flashPromotionSessionId: data.flashPromotionSessionId ?? '', productId: data.productId ?? '', flashPromotionPrice: data.flashPromotionPrice ?? 9.9, flashPromotionLimit: data.flashPromotionLimit ?? 1 })
}

const openPromotion = (p) => show('promotion', p)
const openSession = (s) => show('session', s)
const openRelation = (r) => show('relation', r)

function fillPreset() {
  if (modalType.value === 'promotion') Object.assign(pForm, { ...presets.flashPromotion, id: pForm.id })
  if (modalType.value === 'session') Object.assign(sForm, { ...presets.flashSession, id: sForm.id })
  if (modalType.value === 'relation') Object.assign(rForm, { flashPromotionId: rForm.flashPromotionId || 1, flashPromotionSessionId: rForm.flashPromotionSessionId || 1, productId: rForm.productId || 1, flashPromotionPrice: 9.9, flashPromotionLimit: 1 })
}

async function savePromotion() {
  try {
    const data = clean(pForm)
    if (pForm.id) await flashApi.promotionUpdate(data)
    else await flashApi.promotionSave(data)
    toast('保存成功'); visible.value = false; loadPromotion()
  } catch (e) { /* ignore */ }
}

async function saveSession() {
  try {
    const data = clean({ ...sForm, startTime: sForm.startTime ? sForm.startTime.slice(0, 19) : '', endTime: sForm.endTime ? sForm.endTime.slice(0, 19) : '' })
    if (sForm.id) await flashApi.sessionUpdate(data)
    else await flashApi.sessionSave(data)
    toast('保存成功'); visible.value = false; loadSession()
  } catch (e) { /* ignore */ }
}

async function saveRelation() {
  try {
    const data = clean(rForm)
    if (rForm.id) await flashApi.relationUpdate(data)
    else await flashApi.relationSave([data])
    toast('保存成功'); visible.value = false; loadRelation()
  } catch (e) { /* ignore */ }
}

async function togglePromotion(p) {
  try { await flashApi.promotionToggle([p.id]); toast('操作成功'); loadPromotion() } catch (e) { /* ignore */ }
}
async function removePromotion(p) {
  if (!confirmDo(`确定删除活动 ${p.title}？`)) return
  try { await flashApi.promotionRemove([p.id]); toast('已删除'); loadPromotion() } catch (e) { /* ignore */ }
}
async function toggleSession(s) {
  try { await flashApi.sessionToggle([s.id]); toast('操作成功'); loadSession() } catch (e) { /* ignore */ }
}
async function removeSession(s) {
  if (!confirmDo(`确定删除场次 ${s.name}？`)) return
  try { await flashApi.sessionRemove(s.id); toast('已删除'); loadSession() } catch (e) { /* ignore */ }
}
async function removeRelation(r) {
  if (!confirmDo('确定删除该秒杀商品？')) return
  try { await flashApi.relationRemove([r.id]); toast('已删除'); loadRelation() } catch (e) { /* ignore */ }
}

onMounted(loadPromotion)
</script>
