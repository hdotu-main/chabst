<template>
  <div>
    <h2>积分设置</h2>
    <div class="card">
      <div class="bar"><button class="primary" @click="load">刷新</button><button @click="openAdd">新增设置</button></div>
      <table>
        <tr><th>ID</th><th>每元抵扣积分</th><th>订单最高积分比例</th><th>使用积分最小单元</th><th>可与优惠券叠加</th><th>操作</th></tr>
        <tr v-for="p in list" :key="p.id">
          <td>{{ p.id }}</td><td>{{ p.deductionPerAmount }}</td><td>{{ p.maxPercentPerOrder }}</td><td>{{ p.useUnit }}</td>
          <td>{{ p.couponOverlay === 1 ? '是' : '否' }}</td>
          <td><button class="small" @click="openEdit(p)">编辑</button><button class="small danger" @click="remove(p)">删除</button></td>
        </tr>
      </table>
    </div>

    <Modal v-model="visible" :title="form.id ? '编辑积分设置' : '新增积分设置'">
      <div class="bar"><button @click="fillPreset">填入示例数据</button></div>
      <div class="form-grid">
        <label>每元抵扣积分</label><input v-model.number="form.deductionPerAmount" type="number" />
        <label>订单最高积分比例</label><input v-model.number="form.maxPercentPerOrder" type="number" />
        <label>使用积分最小单元</label><input v-model.number="form.useUnit" type="number" />
        <label>可与优惠券叠加</label><select v-model.number="form.couponOverlay"><option :value="1">是</option><option :value="0">否</option></select>
        <label></label><button class="primary" @click="save">保存</button>
      </div>
    </Modal>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import Modal from '@/components/Modal.vue'
import { pointsApi } from '@/api'
import { presets } from '@/presets'
import { clean } from '@/utils/form'
import { confirmDo, toast } from '@/utils/ui'

const list = ref([])
const visible = ref(false)
const form = reactive({})

async function load() {
  try { list.value = (await pointsApi.list()) || [] } catch (e) { /* ignore */ }
}

function openAdd() { Object.assign(form, { id: null, ...presets.points }); visible.value = true }
function fillPreset() { Object.assign(form, { ...presets.points, id: form.id }) }
function openEdit(p) { Object.assign(form, { id: p.id, deductionPerAmount: p.deductionPerAmount, maxPercentPerOrder: p.maxPercentPerOrder, useUnit: p.useUnit, couponOverlay: p.couponOverlay }); visible.value = true }

async function save() {
  try {
    const data = clean(form)
    if (form.id) await pointsApi.update(data)
    else await pointsApi.save(data)
    toast('保存成功'); visible.value = false; load()
  } catch (e) { /* ignore */ }
}

async function remove(p) {
  if (!confirmDo(`确定删除积分设置 ${p.id}？`)) return
  try { await pointsApi.remove(p.id); toast('已删除'); load() } catch (e) { /* ignore */ }
}

onMounted(load)
</script>
