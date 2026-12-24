<template>
  <div>
    <h2>商品讨论</h2>
    <div class="card">
      <div class="bar">
        <input v-model.number="productId" placeholder="商品ID（可空）" />
        <button class="primary" @click="(current = 1, load())">查询</button>
        <span class="muted">当前第 {{ current }} 页</span>
        <button :disabled="current <= 1" @click="(current--, load())">上一页</button>
        <button :disabled="list.length < 10" @click="(current++, load())">下一页</button>
      </div>
      <table>
        <tr><th>ID</th><th>会员</th><th>商品ID</th><th>层级</th><th>内容</th><th>点赞/回复</th><th>创建时间</th><th>操作</th></tr>
        <tr v-for="d in list" :key="d.id">
          <td>{{ d.id }}</td><td>{{ d.memberName }}</td><td>{{ d.productId }}</td>
          <td>{{ d.level === 0 ? '题主' : '回复' }}</td>
          <td>{{ d.content }}</td>
          <td>{{ d.likeCount || 0 }} / {{ d.replyCount || 0 }}</td>
          <td>{{ fmt(d.createTime) }}</td>
          <td><button class="small danger" @click="remove(d.id)">删除</button></td>
        </tr>
      </table>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { discussionApi } from '@/api'
import { fmt } from '@/utils/form'
import { confirmDo, toast } from '@/utils/ui'

const current = ref(1)
const productId = ref('')
const list = ref([])

async function load() {
  try {
    const params = { current: current.value }
    if (productId.value) params.productId = productId.value
    list.value = (await discussionApi.page(params)) || []
  } catch (e) { /* ignore */ }
}

async function remove(id) {
  if (!confirmDo('确定删除该讨论？')) return
  try { await discussionApi.remove(id); toast('已删除'); load() } catch (e) { /* ignore */ }
}

onMounted(load)
</script>
