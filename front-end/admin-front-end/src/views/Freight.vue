<template>
  <div>
    <h2>运费模板</h2>
    <div class="card">
      <div class="bar">
        <input v-model="query.keyword" placeholder="模板名称" />
        <button class="primary" @click="(query.current = 1, load())">搜索</button>
        <button @click="openAdd">新增模板</button>
      </div>
      <table>
        <tr><th>ID</th><th>名称</th><th>计费方式</th><th>首重/首费</th><th>续重/续费</th><th>包邮门槛</th><th>状态</th><th>默认</th><th>操作</th></tr>
        <tr v-for="f in list" :key="f.id">
          <td>{{ f.id }}</td><td>{{ f.name }}</td>
          <td>{{ f.chargeType === 0 ? '按重量' : '按件数' }}</td>
          <td>{{ f.firstWeight }} / {{ f.firstFee }}</td>
          <td>{{ f.continueWeight }} / {{ f.continueFee }}</td>
          <td>满 {{ f.freeThreshold ?? '-' }} 元 / {{ f.freeQuantity ?? '-' }} 件</td>
          <td><span class="tag" :class="f.status === 1 ? 'green' : 'gray'">{{ f.status === 1 ? '启用' : '停用' }}</span></td>
          <td>{{ f.isDefault === 1 ? '默认' : '-' }}</td>
          <td>
            <button class="small" @click="openEdit(f)">编辑</button>
            <button class="small" @click="toggle(f)">{{ f.status === 1 ? '停用' : '启用' }}</button>
            <button class="small danger" @click="remove(f)">删除</button>
          </td>
        </tr>
      </table>
      <Pager :current="query.current" :has-more="list.length < query.size" :total="total" @change="(p) => { query.current = p; load() }" />
    </div>

    <Modal v-model="visible" :title="form.id ? '编辑运费模板' : '新增运费模板'">
      <div class="bar"><button @click="fillPreset">填入示例数据</button></div>
      <div class="form-grid">
        <label>模板名称</label><input v-model="form.name" />
        <label>计费方式</label><select v-model.number="form.chargeType"><option :value="0">按重量</option><option :value="1">按件数</option></select>
        <label>首重/首件</label><input v-model.number="form.firstWeight" type="number" step="0.1" />
        <label>首费</label><input v-model.number="form.firstFee" type="number" step="0.1" />
        <label>续重/续件</label><input v-model.number="form.continueWeight" type="number" step="0.1" />
        <label>续费</label><input v-model.number="form.continueFee" type="number" step="0.1" />
        <label>满额包邮门槛</label><input v-model.number="form.freeThreshold" type="number" />
        <label>满件包邮数量</label><input v-model.number="form.freeQuantity" type="number" />
        <label>状态</label><select v-model.number="form.status"><option :value="1">启用</option><option :value="0">停用</option></select>
        <label>默认模板</label><select v-model.number="form.isDefault"><option :value="1">是</option><option :value="0">否</option></select>
        <label></label><button class="primary" @click="save">保存</button>
      </div>
    </Modal>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import Modal from '@/components/Modal.vue'
import Pager from '@/components/Pager.vue'
import { freightApi } from '@/api'
import { presets } from '@/presets'
import { clean } from '@/utils/form'
import { confirmDo, toast } from '@/utils/ui'

const query = reactive({ current: 1, size: 10, keyword: '' })
const list = ref([])
const total = ref(0)
const visible = ref(false)
const form = reactive({})

function resetForm(src = {}) {
  Object.assign(form, {
    id: src.id ?? null, name: src.name ?? '', chargeType: src.chargeType ?? 1,
    firstWeight: src.firstWeight ?? 1, firstFee: src.firstFee ?? 6,
    continueWeight: src.continueWeight ?? 1, continueFee: src.continueFee ?? 2,
    freeThreshold: src.freeThreshold ?? '', freeQuantity: src.freeQuantity ?? '',
    status: src.status ?? 1, isDefault: src.isDefault ?? 0
  })
}

async function load() {
  try {
    const data = await freightApi.page(clean(query))
    list.value = data.records || []
    total.value = data.total || 0
  } catch (e) { /* ignore */ }
}

function openAdd() { resetForm({}); visible.value = true }
function fillPreset() { resetForm({ ...presets.freight, id: form.id }) }
function openEdit(f) { resetForm(f); visible.value = true }

async function save() {
  try {
    const data = clean({ ...form, freeThreshold: form.freeThreshold === '' ? null : form.freeThreshold, freeQuantity: form.freeQuantity === '' ? null : form.freeQuantity })
    if (form.id) await freightApi.update(data)
    else await freightApi.save(data)
    toast('保存成功')
    visible.value = false
    load()
  } catch (e) { /* ignore */ }
}

async function toggle(f) {
  try { await freightApi.updateStatus(f.id, f.status === 1 ? 0 : 1); toast('已切换状态'); load() } catch (e) { /* ignore */ }
}

async function remove(f) {
  if (!confirmDo(`确定删除运费模板 ${f.name}？`)) return
  try { await freightApi.remove(f.id); toast('已删除'); load() } catch (e) { /* ignore */ }
}

onMounted(load)
</script>
