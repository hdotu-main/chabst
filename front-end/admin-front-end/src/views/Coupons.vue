<template>
  <div>
    <h2>优惠券</h2>
    <div class="card">
      <div class="bar">
        <input v-model="query.name" placeholder="优惠券名称" />
        <select v-model="query.type"><option value="">全部类型</option><option :value="0">全场赠券</option><option :value="1">会员赠券</option><option :value="2">购物赠券</option><option :value="3">注册赠券</option></select>
        <button class="primary" @click="(query.current = 1, load())">搜索</button>
        <button @click="openAdd">新增优惠券</button>
      </div>
      <table>
        <tr><th>ID</th><th>名称</th><th>类型</th><th>面额/门槛</th><th>数量</th><th>领取/已用</th><th>使用范围</th><th>有效期</th><th>操作</th></tr>
        <tr v-for="c in list" :key="c.id">
          <td>{{ c.id }}</td><td>{{ c.name }}</td>
          <td>{{ typeText(c.type) }}</td>
          <td>减 {{ c.amount }} / 满 {{ c.useThreshold }}</td>
          <td>{{ c.publishedCount ?? 0 }} / {{ c.count }}</td>
          <td>{{ c.collectedCount ?? 0 }} / {{ c.usedCount ?? 0 }}</td>
          <td>{{ scopeText(c.useScope) }}</td>
          <td class="muted">{{ fmt(c.beginTime) }}<br />{{ fmt(c.endTime) }}</td>
          <td>
            <button class="small" @click="openEdit(c)">编辑</button>
            <button class="small danger" @click="remove(c)">删除</button>
          </td>
        </tr>
      </table>
      <Pager :current="query.current" :has-more="list.length < query.size" :total="total" @change="(p) => { query.current = p; load() }" />
    </div>

    <Modal v-model="visible" :title="form.id ? '编辑优惠券' : '新增优惠券'">
      <div class="bar"><button @click="fillPreset">填入示例数据</button></div>
      <div class="form-grid">
        <label>名称</label><input v-model="form.name" />
        <label>类型</label>
        <select v-model.number="form.type"><option :value="0">全场赠券</option><option :value="1">会员赠券</option><option :value="2">购物赠券</option><option :value="3">注册赠券</option></select>
        <label>数量</label><input v-model.number="form.count" type="number" />
        <label>面额</label><input v-model.number="form.amount" type="number" step="0.1" />
        <label>领取限制</label><input v-model.number="form.collectLimit" type="number" />
        <label>使用范围</label>
        <select v-model.number="form.useScope"><option :value="0">全场</option><option :value="1">指定分类</option><option :value="2">指定商品</option></select>
        <label>门槛金额</label><input v-model.number="form.useThreshold" type="number" step="0.1" />
        <label>已发布数量</label><input v-model.number="form.publishedCount" type="number" />
        <label>领取时间</label><input v-model="form.collectTime" type="datetime-local" step="1" />
        <label>开始时间</label><input v-model="form.beginTime" type="datetime-local" step="1" />
        <label>结束时间</label><input v-model="form.endTime" type="datetime-local" step="1" />
        <label>分类ID</label><input v-model="categoryIds" placeholder="使用范围=指定分类时填写，逗号分隔" />
        <label>商品ID</label><input v-model="productIds" placeholder="使用范围=指定商品时填写，逗号分隔" />
        <label></label><button class="primary" @click="save">保存</button>
      </div>
    </Modal>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import Modal from '@/components/Modal.vue'
import Pager from '@/components/Pager.vue'
import { couponApi } from '@/api'
import { presets } from '@/presets'
import { clean, fmt, splitIds } from '@/utils/form'
import { confirmDo, toast } from '@/utils/ui'

const query = reactive({ current: 1, size: 10, name: '', type: '' })
const list = ref([])
const total = ref(0)
const visible = ref(false)
const categoryIds = ref('')
const productIds = ref('')
const form = reactive({})

const typeText = (t) => ({ 0: '全场赠券', 1: '会员赠券', 2: '购物赠券', 3: '注册赠券' }[t] ?? t)
const scopeText = (s) => ({ 0: '全场', 1: '指定分类', 2: '指定商品' }[s] ?? s)
const normTime = (v) => (v ? String(v).slice(0, 19) : '')

function resetForm(src = {}) {
  Object.assign(form, {
    id: src.id ?? null, name: src.name ?? '', type: src.type ?? 0, count: src.count ?? 100,
    amount: src.amount ?? 10, collectLimit: src.collectLimit ?? 1, useScope: src.useScope ?? 0,
    useThreshold: src.useThreshold ?? 0, publishedCount: src.publishedCount ?? 0,
    collectTime: normTime(src.collectTime), beginTime: normTime(src.beginTime), endTime: normTime(src.endTime)
  })
}

async function load() {
  try {
    const data = await couponApi.page(clean(query))
    list.value = data.records || []
    total.value = data.total || 0
  } catch (e) { /* ignore */ }
}

function openAdd() { resetForm({}); categoryIds.value = ''; productIds.value = ''; visible.value = true }
function fillPreset() {
  const p = presets.coupon
  resetForm({ ...p, id: form.id })
  categoryIds.value = ''
  productIds.value = ''
}
function openEdit(c) { resetForm(c); categoryIds.value = ''; productIds.value = ''; visible.value = true }

async function save() {
  const data = clean({ ...form, collectTime: normTime(form.collectTime), beginTime: normTime(form.beginTime), endTime: normTime(form.endTime), categoryIds: splitIds(categoryIds.value), productIds: splitIds(productIds.value) })
  try {
    if (form.id) await couponApi.update(data)
    else await couponApi.save(data)
    toast('保存成功')
    visible.value = false
    load()
  } catch (e) { /* ignore */ }
}

async function remove(c) {
  if (!confirmDo(`确定删除优惠券 ${c.name}？`)) return
  try { await couponApi.remove([c.id]); toast('已删除'); load() } catch (e) { /* ignore */ }
}

onMounted(load)
</script>
