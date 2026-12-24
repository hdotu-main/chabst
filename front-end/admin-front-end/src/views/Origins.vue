<template>
  <div>
    <h2>发货地址</h2>
    <div class="card">
      <div class="bar">
        <button class="primary" @click="load">刷新</button>
        <button @click="openAdd">新增发货地址</button>
      </div>
      <table>
        <tr><th>ID</th><th>联系人</th><th>电话</th><th>省/市/区</th><th>详细地址</th><th>默认发货</th><th>默认收货</th><th>操作</th></tr>
        <tr v-for="o in list" :key="o.id">
          <td>{{ o.id }}</td><td>{{ o.handlerName }}</td><td>{{ o.handlerPhone }}</td>
          <td>{{ o.province }} / {{ o.city }} / {{ o.region }}</td>
          <td>{{ o.address }} {{ o.detail }}</td>
          <td>{{ o.defaultDeliveryStatus === 1 ? '是' : '否' }}</td>
          <td>{{ o.defaultReceiveStatus === 1 ? '是' : '否' }}</td>
          <td>
            <button class="small" @click="openEdit(o)">编辑</button>
            <button class="small danger" @click="remove(o)">删除</button>
          </td>
        </tr>
      </table>
    </div>

    <Modal v-model="visible" :title="form.id ? '编辑发货地址' : '新增发货地址'">
      <div class="bar"><button @click="fillPreset">填入示例数据</button></div>
      <div class="form-grid">
        <label>联系人</label><input v-model="form.handlerName" />
        <label>手机号</label><input v-model="form.handlerPhone" />
        <label>省</label><input v-model="form.province" />
        <label>市</label><input v-model="form.city" />
        <label>区</label><input v-model="form.region" />
        <label>地址简称</label><input v-model="form.address" />
        <label>详细地址</label><input v-model="form.detail" />
        <label>默认发货</label><select v-model.number="form.defaultDeliveryStatus"><option :value="1">是</option><option :value="0">否</option></select>
        <label>默认收货</label><select v-model.number="form.defaultReceiveStatus"><option :value="1">是</option><option :value="0">否</option></select>
        <label></label><button class="primary" @click="save">保存</button>
      </div>
    </Modal>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import Modal from '@/components/Modal.vue'
import { originApi } from '@/api'
import { presets } from '@/presets'
import { clean } from '@/utils/form'
import { confirmDo, toast } from '@/utils/ui'

const list = ref([])
const visible = ref(false)
const form = reactive({})

function resetForm(src = {}) {
  Object.assign(form, {
    id: src.id ?? null, address: src.address ?? '', defaultDeliveryStatus: src.defaultDeliveryStatus ?? 0,
    defaultReceiveStatus: src.defaultReceiveStatus ?? 0, handlerName: src.handlerName ?? '',
    handlerPhone: src.handlerPhone ?? '', province: src.province ?? '', city: src.city ?? '',
    region: src.region ?? '', detail: src.detail ?? ''
  })
}

async function load() {
  try { list.value = (await originApi.list()) || [] } catch (e) { /* ignore */ }
}

function openAdd() { resetForm({}); visible.value = true }
function openEdit(o) { resetForm(o); visible.value = true }
function fillPreset() { resetForm({ ...presets.origin, id: form.id }) }

async function save() {
  try {
    await originApi.save(clean(form))
    toast('保存成功')
    visible.value = false
    load()
  } catch (e) { /* ignore */ }
}

async function remove(o) {
  if (!confirmDo(`确定删除发货地址 ${o.id}？`)) return
  try { await originApi.remove(o.id); toast('已删除'); load() } catch (e) { /* ignore */ }
}

onMounted(load)
</script>
