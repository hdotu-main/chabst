<template>
  <div>
    <h2>订单管理</h2>
    <div class="card">
      <div class="bar">
        <button class="primary" @click="(query.current = 1, load())">刷新订单</button>
        <button class="danger" @click="batchAction('close')">批量关闭（待付款）</button>
        <button class="danger" @click="batchAction('remove')">批量删除</button>
        <span class="muted" v-if="stats.total !== undefined">共 {{ stats.total }} 单：待付款 {{ stats.status0 ?? 0 }}，待发货 {{ stats.status1 ?? 0 }}，已发货 {{ stats.status2 ?? 0 }}，已完成 {{ stats.status3 ?? 0 }}</span>
      </div>
      <div class="bar">
        <input v-model="query.orderSn" placeholder="订单号" />
        <select v-model="query.status">
          <option value="">全部状态</option>
          <option :value="0">待付款</option><option :value="1">待发货</option><option :value="2">已发货</option>
          <option :value="3">已完成</option><option :value="4">已关闭</option><option :value="5">无效订单</option>
        </select>
        <button @click="(query.current = 1, load())">查询</button>
      </div>
      <table>
        <tr><th><input type="checkbox" :checked="allChecked" @change="toggleAll" /></th><th>ID</th><th>订单号</th><th>会员</th><th>应付/实付</th><th>支付方式</th><th>状态</th><th>创建时间</th><th>操作</th></tr>
        <tr v-for="o in list" :key="o.id">
          <td><input type="checkbox" :value="o.id" v-model="selected" /></td>
          <td>{{ o.id }}</td><td>{{ o.orderSn }}</td><td>{{ o.memberName }}</td>
          <td>{{ o.totalAmount }} / {{ o.payAmount }}</td>
          <td>{{ payText(o.payType) }}</td>
          <td><span class="tag" :class="o.status === 1 ? 'green' : o.status === 4 ? 'red' : 'gray'">{{ statusText(o.status) }}</span></td>
          <td>{{ fmt(o.createTime) }}</td>
          <td>
            <button class="small" @click="openDetail(o)">详情</button>
            <button v-if="o.status === 1" class="small" @click="openShip(o)">发货</button>
            <button v-if="o.status !== 1 && o.status !== 2" class="small" @click="closeOne(o)">关闭</button>
            <button class="small danger" @click="removeOne(o)">删除</button>
          </td>
        </tr>
      </table>
      <Pager :current="query.current" :has-more="list.length < query.size" :total="total" @change="(p) => { query.current = p; load() }" />
    </div>

    <Modal v-model="detailVisible" title="订单详情">
      <div v-if="detail">
        <p><b>订单号：</b>{{ detail.orderSn }}　<b>状态：</b>{{ statusText(detail.status) }}　<b>会员：</b>{{ detail.memberName }}</p>
        <p><b>收货人：</b>{{ detail.receiverName }} {{ detail.receiverPhone }}　{{ detail.receiverProvince }}{{ detail.receiverCity }}{{ detail.receiverRegion }}{{ detail.receiverDetailAddress }}</p>
        <p><b>金额：</b>总额 {{ detail.totalAmount }}，运费 {{ detail.freightAmount }}，实付 {{ detail.payAmount }}</p>
        <p><b>物流：</b>{{ detail.deliveryCompany }} {{ detail.deliverySn }}</p>
        <h3>商品明细</h3>
        <table>
          <tr><th>商品</th><th>规格</th><th>单价</th><th>数量</th></tr>
          <tr v-for="(it, i) in detail.orderItemList || []" :key="i">
            <td>{{ it.productName }}</td><td>{{ it.productSku }}</td><td>{{ it.productPrice }}</td><td>{{ it.productQuantity }}</td>
          </tr>
        </table>
        <h3>修改状态</h3>
        <div class="bar">
          <select v-model.number="editStatus"><option v-for="s in 6" :key="s" :value="s - 1">{{ statusText(s - 1) }}</option></select>
          <button class="primary" @click="updateStatus">更新状态</button>
        </div>
      </div>
    </Modal>

    <Modal v-model="shipVisible" title="订单发货">
      <div class="form-grid">
        <label>订单</label><span>{{ shipOrder?.orderSn }}</span>
        <label>物流公司</label><input v-model="ship.deliveryCompany" placeholder="如 顺丰速运" />
        <label>物流单号</label><input v-model="ship.deliverySn" placeholder="4-40位字母数字或短横线" />
        <label></label><button class="primary" @click="submitShip">确认发货</button>
      </div>
    </Modal>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import Modal from '@/components/Modal.vue'
import Pager from '@/components/Pager.vue'
import { orderApi } from '@/api'
import { clean, fmt } from '@/utils/form'
import { confirmDo, toast } from '@/utils/ui'

const statusNames = ['待付款', '待发货', '已发货', '已完成', '已关闭', '无效订单']
const statusText = (s) => statusNames[s] ?? s
const payText = (p) => ({ 0: '未支付', 1: '支付宝', 2: '微信' }[p] ?? '-')

const query = reactive({ current: 1, size: 10, orderSn: '', status: '' })
const list = ref([])
const total = ref(0)
const selected = ref([])
const stats = reactive({})
const detailVisible = ref(false)
const detail = ref(null)
const editStatus = ref(0)
const shipVisible = ref(false)
const shipOrder = ref(null)
const ship = reactive({ deliveryCompany: '', deliverySn: '' })
const allChecked = computed(() => list.value.length > 0 && selected.value.length === list.value.length)

function toggleAll(e) { selected.value = e.target.checked ? list.value.map((x) => x.id) : [] }

async function load() {
  try {
    const data = await orderApi.page(clean(query))
    list.value = data.records || []
    total.value = data.total || 0
    selected.value = []
    Object.assign(stats, (await orderApi.stats()) || {})
  } catch (e) { /* ignore */ }
}

async function openDetail(o) {
  try {
    detail.value = await orderApi.detail(o.id)
    editStatus.value = detail.value.status
    detailVisible.value = true
  } catch (e) { /* ignore */ }
}

async function updateStatus() {
  try {
    await orderApi.update({ id: detail.value.id, status: editStatus.value })
    toast('状态已更新')
    detailVisible.value = false
    load()
  } catch (e) { /* ignore */ }
}

function openShip(o) {
  shipOrder.value = o
  ship.deliveryCompany = '顺丰速运'
  ship.deliverySn = 'SF' + Date.now()
  shipVisible.value = true
}

async function submitShip() {
  try {
    await orderApi.delivery([{ orderId: shipOrder.value.id, deliveryCompany: ship.deliveryCompany, deliverySn: ship.deliverySn }])
    toast('发货成功')
    shipVisible.value = false
    load()
  } catch (e) { /* ignore */ }
}

async function closeOne(o) {
  if (!confirmDo(`确定关闭订单 ${o.orderSn}？`)) return
  try { await orderApi.close([o.id]); toast('已关闭'); load() } catch (e) { /* ignore */ }
}

async function removeOne(o) {
  if (!confirmDo(`确定删除订单 ${o.orderSn}？`)) return
  try { await orderApi.remove([o.id]); toast('已删除'); load() } catch (e) { /* ignore */ }
}

async function batchAction(type) {
  if (!selected.value.length) return toast('请先勾选订单', 'error')
  if (!confirmDo(`确定对选中的 ${selected.value.length} 个订单执行${type === 'close' ? '关闭' : '删除'}？`)) return
  try {
    if (type === 'close') await orderApi.close(selected.value)
    else await orderApi.remove(selected.value)
    toast('操作成功')
    load()
  } catch (e) { /* ignore */ }
}

onMounted(load)
</script>
