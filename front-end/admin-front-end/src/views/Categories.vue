<template>
  <div>
    <h2>分类管理</h2>
    <div class="card">
      <div class="bar">
        <input v-model.number="query.parentId" placeholder="父级ID（可空）" class="small-input" />
        <button class="primary" @click="(query.current = 1, load())">查询</button>
        <button @click="openAdd">新增分类</button>
        <button @click="batchToggle('status')">批量切换显示状态</button>
        <button @click="batchToggle('nav')">批量切换导航状态</button>
      </div>
      <table>
        <tr><th><input type="checkbox" :checked="allChecked" @change="toggleAll" /></th><th>ID</th><th>父级</th><th>层级</th><th>名称</th><th>单位</th><th>图标</th><th>导航</th><th>显示</th><th>操作</th></tr>
        <tr v-for="c in list" :key="c.id">
          <td><input type="checkbox" :value="c.id" v-model="selected" /></td>
          <td>{{ c.id }}</td><td>{{ c.parentId }}</td><td>{{ c.level }}</td><td>{{ c.name }}</td><td>{{ c.productUnit }}</td>
          <td><img v-if="c.icon" class="thumb" :src="c.icon" /></td>
          <td>{{ c.navigationStatus === 1 ? '是' : '否' }}</td><td>{{ c.status === 1 ? '显示' : '隐藏' }}</td>
          <td>
            <button class="small" @click="openEdit(c)">编辑</button>
            <button class="small danger" @click="remove(c.id)">删除</button>
          </td>
        </tr>
      </table>
      <Pager :current="query.current" :has-more="list.length < query.size" :total="total" @change="(p) => { query.current = p; load() }" />
    </div>

    <Modal v-model="visible" :title="form.id ? '编辑分类' : '新增分类'">
      <div class="bar"><button @click="fillPreset">填入示例数据</button></div>
      <div class="form-grid">
        <label>父级ID</label><input v-model.number="form.parentId" type="number" />
        <label>名称</label><input v-model="form.name" />
        <label>商品单位</label><input v-model="form.productUnit" />
        <label>导航状态</label><select v-model.number="form.navigationStatus"><option :value="1">显示</option><option :value="0">不显示</option></select>
        <label>显示状态</label><select v-model.number="form.status"><option :value="1">显示</option><option :value="0">隐藏</option></select>
        <label>图标URL</label><input v-model="form.icon" />
        <label>上传图标</label><input type="file" accept="image/*" @change="uploadIcon" />
        <label></label><button class="primary" @click="save">保存</button>
      </div>
    </Modal>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import Modal from '@/components/Modal.vue'
import Pager from '@/components/Pager.vue'
import { categoryApi } from '@/api'
import { presets } from '@/presets'
import { clean } from '@/utils/form'
import { confirmDo, toast } from '@/utils/ui'

const query = reactive({ current: 1, size: 10, parentId: '' })
const list = ref([])
const total = ref(0)
const selected = ref([])
const visible = ref(false)
const form = reactive({ id: null, parentId: 0, name: '', productUnit: '', navigationStatus: 1, status: 1, icon: '' })
const allChecked = computed(() => list.value.length > 0 && selected.value.length === list.value.length)

function toggleAll(e) { selected.value = e.target.checked ? list.value.map((x) => x.id) : [] }

async function load() {
  try {
    const data = await categoryApi.page(clean(query))
    list.value = data.records || []
    total.value = data.total || 0
    selected.value = []
  } catch (e) { /* ignore */ }
}

function openAdd() {
  Object.assign(form, { id: null, parentId: 0, name: '', productUnit: '', navigationStatus: 1, status: 1, icon: '' })
  visible.value = true
}

function fillPreset() {
  const p = presets.category
  Object.assign(form, p)
}

function openEdit(c) {
  Object.assign(form, { id: c.id, parentId: c.parentId, name: c.name, productUnit: c.productUnit, navigationStatus: c.navigationStatus, status: c.status, icon: c.icon })
  visible.value = true
}

async function uploadIcon(e) {
  const file = e.target.files[0]
  if (!file) return
  try { form.icon = await categoryApi.uploadIcon(file); toast('图标上传成功') } catch (err) { /* ignore */ }
  e.target.value = ''
}

async function save() {
  const data = clean({ ...form, parentId: form.parentId ?? 0 })
  try {
    if (form.id) await categoryApi.update(data)
    else await categoryApi.save(data)
    toast('保存成功')
    visible.value = false
    load()
  } catch (e) { /* ignore */ }
}

async function remove(id) {
  if (!confirmDo('确定删除该分类？')) return
  try { await categoryApi.remove([id]); toast('已删除'); load() } catch (e) { /* ignore */ }
}

async function batchToggle(type) {
  if (!selected.value.length) return toast('请先勾选分类', 'error')
  try {
    if (type === 'status') await categoryApi.toggleStatus(selected.value)
    else await categoryApi.toggleNav(selected.value)
    toast('操作成功')
    load()
  } catch (e) { /* ignore */ }
}

onMounted(load)
</script>
