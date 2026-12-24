<template>
  <div>
    <h2>品牌管理</h2>
    <div class="card">
      <div class="bar">
        <input v-model="query.name" placeholder="品牌名称" />
        <button class="primary" @click="(query.current = 1, load())">搜索</button>
        <button @click="openAdd">新增品牌</button>
        <button @click="batchToggle">批量切换状态</button>
      </div>
      <table>
        <tr><th><input type="checkbox" :checked="allChecked" @change="toggleAll" /></th><th>ID</th><th>Logo</th><th>名称</th><th>状态</th><th>品牌故事</th><th>操作</th></tr>
        <tr v-for="b in list" :key="b.id">
          <td><input type="checkbox" :value="b.id" v-model="selected" /></td>
          <td>{{ b.id }}</td>
          <td><img v-if="b.logo" class="thumb" :src="b.logo" /></td>
          <td>{{ b.name }}</td>
          <td>{{ b.status === 1 ? '显示' : '隐藏' }}</td>
          <td class="muted">{{ b.brandStory }}</td>
          <td>
            <button class="small" @click="openEdit(b)">编辑</button>
            <button class="small danger" @click="remove(b.id)">删除</button>
          </td>
        </tr>
      </table>
      <Pager :current="query.current" :has-more="list.length < query.size" :total="total" @change="(p) => { query.current = p; load() }" />
    </div>

    <Modal v-model="visible" :title="form.id ? '编辑品牌' : '新增品牌'">
      <div class="bar"><button @click="fillPreset">填入示例数据</button></div>
      <div class="form-grid">
        <label>名称</label><input v-model="form.name" />
        <label>品牌故事</label><textarea v-model="form.brandStory" rows="3"></textarea>
        <label>Logo URL</label><input v-model="form.logo" />
        <label>上传Logo</label><input type="file" accept="image/*" @change="uploadLogo" />
        <label>状态</label><select v-model.number="form.status"><option :value="1">显示</option><option :value="0">隐藏</option></select>
        <label>关联分类ID</label><input v-model="categoryIds" placeholder="多个用逗号分隔，如 1,2" />
        <label></label><button class="primary" @click="save">保存</button>
      </div>
    </Modal>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import Modal from '@/components/Modal.vue'
import Pager from '@/components/Pager.vue'
import { brandApi } from '@/api'
import { presets } from '@/presets'
import { clean, splitIds } from '@/utils/form'
import { confirmDo, toast } from '@/utils/ui'

const query = reactive({ current: 1, size: 10, name: '' })
const list = ref([])
const total = ref(0)
const selected = ref([])
const visible = ref(false)
const categoryIds = ref('')
const form = reactive({ id: null, name: '', brandStory: '', logo: '', status: 1 })
const allChecked = computed(() => list.value.length > 0 && selected.value.length === list.value.length)

function toggleAll(e) { selected.value = e.target.checked ? list.value.map((x) => x.id) : [] }

async function load() {
  try {
    const data = await brandApi.page(clean(query))
    list.value = data.records || []
    total.value = data.total || 0
    selected.value = []
  } catch (e) { /* ignore */ }
}

function openAdd() {
  Object.assign(form, { id: null, name: '', brandStory: '', logo: '', status: 1 })
  categoryIds.value = ''
  visible.value = true
}

function fillPreset() {
  const p = presets.brand
  Object.assign(form, { ...p, categoryIds: undefined })
  categoryIds.value = (p.categoryIds || []).join(',')
}

function openEdit(b) {
  Object.assign(form, { id: b.id, name: b.name, brandStory: b.brandStory, logo: b.logo, status: b.status })
  categoryIds.value = (b.categoryIds || []).join(',')
  visible.value = true
}

async function uploadLogo(e) {
  const file = e.target.files[0]
  if (!file) return
  try { form.logo = await brandApi.uploadLogo(file); toast('Logo上传成功') } catch (err) { /* ignore */ }
  e.target.value = ''
}

async function save() {
  const ids = splitIds(categoryIds.value)
  const data = clean({ ...form, categoryIds: ids })
  try {
    if (form.id) await brandApi.update(data)
    else await brandApi.save(data)
    toast('保存成功')
    visible.value = false
    load()
  } catch (e) { /* ignore */ }
}

async function remove(id) {
  if (!confirmDo('确定删除该品牌？')) return
  try { await brandApi.remove([id]); toast('已删除'); load() } catch (e) { /* ignore */ }
}

async function batchToggle() {
  if (!selected.value.length) return toast('请先勾选品牌', 'error')
  try { await brandApi.toggleStatus(selected.value); toast('操作成功'); load() } catch (e) { /* ignore */ }
}

onMounted(load)
</script>
