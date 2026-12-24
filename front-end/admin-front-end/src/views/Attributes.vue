<template>
  <div>
    <h2>属性管理</h2>
    <div class="card">
      <div class="bar">
        <input v-model.number="query.categoryId" placeholder="分类ID（可空）" class="small-input" />
        <button class="primary" @click="(query.current = 1, load())">查询</button>
        <button @click="openAdd">新增属性</button>
      </div>
      <table>
        <tr><th>ID</th><th>名称</th><th>类型</th><th>搜索类型</th><th>可选类型</th><th>可选值</th><th>操作</th></tr>
        <tr v-for="a in list" :key="a.id">
          <td>{{ a.id }}</td><td>{{ a.name }}</td>
          <td>{{ a.type === 0 ? '规格' : '参数' }}</td>
          <td>{{ a.searchType === 0 ? '需要' : '不需要' }}</td>
          <td>{{ a.selectType === 0 ? '需要' : '不需要' }}</td>
          <td class="muted">{{ a.selectValue }}</td>
          <td>
            <button class="small" @click="openEdit(a)">编辑</button>
            <button class="small danger" @click="remove(a.id)">删除</button>
          </td>
        </tr>
      </table>
      <Pager :current="query.current" :has-more="list.length < query.size" :total="total" @change="(p) => { query.current = p; load() }" />
    </div>

    <Modal v-model="visible" :title="form.id ? '编辑属性' : '新增属性'">
      <div class="bar"><button @click="fillPreset">填入示例数据</button><span class="muted">属性分组：{{ groups.map((g) => g.id + ':' + g.name).join('；') }}</span></div>
      <div class="form-grid">
        <label>名称</label><input v-model="form.name" />
        <label>属性类型</label><select v-model.number="form.type"><option :value="0">规格</option><option :value="1">参数</option></select>
        <label>搜索类型</label><select v-model.number="form.searchType"><option :value="0">需要</option><option :value="1">不需要</option></select>
        <label>可选类型</label><select v-model.number="form.selectType"><option :value="1">不需要</option><option :value="0">需要</option></select>
        <label>可选值</label><input v-model="form.selectValue" placeholder="用分号隔开：红色;蓝色" />
        <label>属性分组ID</label><input v-model="groupIds" placeholder="逗号分隔，如 1,2" />
        <label>分类ID</label><input v-model="categoryIds" placeholder="逗号分隔，如 1,2" />
        <label></label><button class="primary" @click="save">保存</button>
      </div>
    </Modal>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import Modal from '@/components/Modal.vue'
import Pager from '@/components/Pager.vue'
import { attributeApi } from '@/api'
import { presets } from '@/presets'
import { clean, splitIds } from '@/utils/form'
import { confirmDo, toast } from '@/utils/ui'

const query = reactive({ current: 1, size: 10, categoryId: '' })
const list = ref([])
const total = ref(0)
const visible = ref(false)
const groups = ref([])
const groupIds = ref('')
const categoryIds = ref('')
const form = reactive({ id: null, name: '', type: 1, searchType: 0, selectType: 1, selectValue: '' })

async function load() {
  try {
    const data = await attributeApi.page(clean(query))
    list.value = data.records || []
    total.value = data.total || 0
  } catch (e) { /* ignore */ }
}

async function loadGroups() {
  try { groups.value = (await attributeApi.groups()) || [] } catch (e) { groups.value = [] }
}

function openAdd() {
  Object.assign(form, { id: null, name: '', type: 1, searchType: 0, selectType: 1, selectValue: '' })
  groupIds.value = ''
  categoryIds.value = ''
  visible.value = true
}

function fillPreset() {
  const p = presets.attribute
  Object.assign(form, { id: form.id, name: p.name, type: p.type, searchType: p.searchType, selectType: p.selectType, selectValue: p.selectValue })
  groupIds.value = (p.attributeGroupIds || []).join(',')
  categoryIds.value = (p.categoryIds || []).join(',')
}

function openEdit(a) {
  Object.assign(form, { id: a.id, name: a.name, type: a.type, searchType: a.searchType, selectType: a.selectType, selectValue: a.selectValue })
  groupIds.value = ''
  categoryIds.value = ''
  visible.value = true
}

async function save() {
  const gids = splitIds(groupIds.value)
  const cids = splitIds(categoryIds.value)
  const data = clean({ ...form, attributeGroupIds: gids, categoryIds: cids })
  try {
    if (form.id) await attributeApi.update(data)
    else await attributeApi.save(data)
    toast('保存成功')
    visible.value = false
    load()
  } catch (e) { /* ignore */ }
}

async function remove(id) {
  if (!confirmDo('确定删除该属性？')) return
  try { await attributeApi.remove([id]); toast('已删除'); load() } catch (e) { /* ignore */ }
}

onMounted(() => { load(); loadGroups() })
</script>
