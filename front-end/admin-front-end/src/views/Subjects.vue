<template>
  <div>
    <h2>专题管理</h2>
    <div class="card">
      <div class="bar">
        <input v-model="query.title" placeholder="专题标题" />
        <button class="primary" @click="(query.current = 1, load())">搜索</button>
        <button @click="openAdd">新增专题</button>
      </div>
      <table>
        <tr><th>ID</th><th>主图</th><th>标题</th><th>商品数</th><th>描述</th><th>创建时间</th><th>操作</th></tr>
        <tr v-for="s in list" :key="s.id">
          <td>{{ s.id }}</td>
          <td><img v-if="s.picture" class="thumb" :src="s.picture" /></td>
          <td>{{ s.title }}</td><td>{{ s.productCount ?? 0 }}</td>
          <td class="muted">{{ s.description }}</td><td>{{ fmt(s.createTime) }}</td>
          <td>
            <button class="small" @click="openEdit(s)">编辑</button>
            <button class="small" @click="openProducts(s)">关联商品</button>
            <button class="small" @click="toggleLoad(s)">设为当前</button>
            <button class="small danger" @click="remove(s.id)">删除</button>
          </td>
        </tr>
      </table>
      <Pager :current="query.current" :has-more="list.length < query.size" :total="total" @change="(p) => { query.current = p; load() }" />
    </div>

    <Modal v-model="visible" :title="form.id ? '编辑专题' : '新增专题'">
      <div class="bar"><button @click="fillPreset">填入示例数据</button></div>
      <div class="form-grid">
        <label>标题</label><input v-model="form.title" />
        <label>主图URL</label><input v-model="form.picture" />
        <label>描述</label><textarea v-model="form.description" rows="4"></textarea>
        <label></label><button class="primary" @click="save">保存</button>
      </div>
    </Modal>

    <Modal v-model="productVisible" title="关联商品">
      <p class="muted">当前专题：{{ currentSubject?.title }}（ID {{ currentSubject?.id }}），已关联商品ID：{{ currentIds.join(', ') || '无' }}</p>
      <div class="bar">
        <input v-model="productIds" placeholder="商品ID，逗号分隔，如 1,2,3" style="flex: 1" />
        <button class="primary" @click="saveRelations">保存关联</button>
      </div>
      <p class="muted">保存将追加不重复的商品关联。</p>
    </Modal>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import Modal from '@/components/Modal.vue'
import Pager from '@/components/Pager.vue'
import { subjectApi } from '@/api'
import { presets } from '@/presets'
import { clean, fmt, splitIds } from '@/utils/form'
import { confirmDo, toast } from '@/utils/ui'

const query = reactive({ current: 1, size: 10, title: '' })
const list = ref([])
const total = ref(0)
const visible = ref(false)
const productVisible = ref(false)
const currentSubject = ref(null)
const currentIds = ref([])
const productIds = ref('')
const form = reactive({ id: null, title: '', picture: '', description: '' })

async function load() {
  try {
    const data = await subjectApi.page(clean(query))
    list.value = data.records || []
    total.value = data.total || 0
  } catch (e) { /* ignore */ }
}

function openAdd() {
  Object.assign(form, { id: null, title: '', picture: '', description: '' })
  visible.value = true
}

function fillPreset() { Object.assign(form, presets.subject) }

function openEdit(s) {
  Object.assign(form, { id: s.id, title: s.title, picture: s.picture, description: s.description })
  visible.value = true
}

async function save() {
  try {
    if (form.id) await subjectApi.update(clean(form))
    else await subjectApi.save(clean(form))
    toast('保存成功')
    visible.value = false
    load()
  } catch (e) { /* ignore */ }
}

async function remove(id) {
  if (!confirmDo('确定删除该专题？')) return
  try { await subjectApi.remove([id]); toast('已删除'); load() } catch (e) { /* ignore */ }
}

async function toggleLoad(s) {
  try { await subjectApi.toggleLoad(s.id); toast('已设为当前专题') } catch (e) { /* ignore */ }
}

async function openProducts(s) {
  currentSubject.value = s
  productIds.value = ''
  try { currentIds.value = (await subjectApi.productIds(s.id)) || [] } catch (e) { currentIds.value = [] }
  productVisible.value = true
}

async function saveRelations() {
  const ids = splitIds(productIds.value).filter((id) => !currentIds.value.includes(id))
  if (!ids.length) return toast('请输入新的商品ID', 'error')
  const relations = ids.map((productId) => ({ subjectId: currentSubject.value.id, productId }))
  try {
    await subjectApi.saveRelations(relations)
    toast('关联成功')
    currentIds.value = [...currentIds.value, ...ids]
    productIds.value = ''
    load()
  } catch (e) { /* ignore */ }
}

onMounted(load)
</script>
