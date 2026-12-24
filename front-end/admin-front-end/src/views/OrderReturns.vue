<template>
  <div>
    <h2>退货管理</h2>
    <div class="card">
      <div class="bar">
        <select v-model="query.status">
          <option value="">全部状态</option><option :value="0">待处理</option><option :value="1">退货中</option><option :value="2">已完成</option><option :value="3">已拒绝</option>
        </select>
        <button class="primary" @click="(query.current = 1, load())">查询</button>
        <span class="muted">当前第 {{ query.current }} 页</span>
      </div>
      <table>
        <tr><th>ID</th><th>订单号</th><th>会员</th><th>商品</th><th>退货金额</th><th>原因/描述</th><th>状态</th><th>处理备注</th><th>创建时间</th><th>操作</th></tr>
        <tr v-for="r in list" :key="r.id">
          <td>{{ r.id }}</td><td>{{ r.orderSn }}</td><td>{{ r.memberName }}</td>
          <td>{{ r.productName }} ×{{ r.productCount }}<br /><span class="muted">{{ r.specs }}</span></td>
          <td>{{ r.returnAmount }}</td>
          <td>{{ r.reason }}<br /><span class="muted">{{ r.description }}</span></td>
          <td><span class="tag" :class="statusClass(r.status)">{{ statusText(r.status) }}</span></td>
          <td class="muted">{{ r.handleNote }}</td>
          <td>{{ fmt(r.createTime) }}</td>
          <td>
            <button v-if="r.status === 0" class="small" @click="approve(r)">通过并退款</button>
            <button v-if="r.status === 0" class="small danger" @click="reject(r)">拒绝</button>
            <button v-if="r.status === 0" class="small" @click="setStatus(r, 1)">标记退货中</button>
            <button v-if="r.status === 1" class="small" @click="setStatus(r, 2)">完成退货</button>
            <button class="small danger" @click="remove(r)">删除</button>
          </td>
        </tr>
      </table>
      <div class="pager">
        <button :disabled="query.current <= 1" @click="(query.current--, load())">上一页</button>
        <button :disabled="list.length < 10" @click="(query.current++, load())">下一页</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { orderReturnApi } from '@/api'
import { clean, fmt } from '@/utils/form'
import { confirmDo, toast } from '@/utils/ui'

const query = reactive({ current: 1, status: '' })
const list = ref([])
const statusNames = ['待处理', '退货中', '已完成', '已拒绝']
const statusText = (s) => statusNames[s] ?? s
const statusClass = (s) => (s === 2 ? 'green' : s === 3 ? 'red' : 'gray')

async function load() {
  try { list.value = (await orderReturnApi.page(clean(query))) || [] } catch (e) { /* ignore */ }
}

async function approve(r) {
  if (!confirmDo(`确定通过退货申请 ${r.id} 并退款？`)) return
  try { await orderReturnApi.approve(r.id); toast('已通过并退款'); load() } catch (e) { /* ignore */ }
}

async function reject(r) {
  const reason = window.prompt('请输入拒绝原因')
  if (!reason) return
  try { await orderReturnApi.reject(r.id, reason); toast('已拒绝'); load() } catch (e) { /* ignore */ }
}

async function setStatus(r, status) {
  try {
    await orderReturnApi.updateStatus({ id: r.id, status, handleNote: status === 1 ? '商家确认退货中' : '退货已完成' })
    toast('状态已更新')
    load()
  } catch (e) { /* ignore */ }
}

async function remove(r) {
  if (!confirmDo(`确定删除退货记录 ${r.id}？`)) return
  try { await orderReturnApi.remove([r.id]); toast('已删除'); load() } catch (e) { /* ignore */ }
}

onMounted(load)
</script>
