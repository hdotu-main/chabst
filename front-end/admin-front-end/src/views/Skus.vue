<template>
  <div>
    <h2>SKU库存</h2>
    <div class="card">
      <div class="bar">
        <input v-model.number="productId" placeholder="商品ID" @keyup.enter="load" />
        <button class="primary" @click="load">查询SKU</button>
        <button @click="addRow">新增SKU行</button>
        <button @click="saveAll">保存修改</button>
        <button class="danger" @click="removeAll">删除该商品全部SKU</button>
        <span class="muted">预设数据：输入商品ID 1 即可查看</span>
      </div>
      <table>
        <tr><th>ID</th><th>SKU编码</th><th>规格值</th><th>价格</th><th>促销价</th><th>库存</th><th>预警值</th><th>锁定库存</th><th>图片URL</th><th>操作</th></tr>
        <tr v-for="s in list" :key="s._key">
          <td>{{ s.id || '新' }}</td>
          <td><input v-model="s.skuCode" /></td>
          <td><input v-model="s.saleValue" /></td>
          <td><input v-model.number="s.price" class="small-input" /></td>
          <td><input v-model.number="s.promotionPrice" class="small-input" /></td>
          <td><input v-model.number="s.stock" class="small-input" /></td>
          <td><input v-model.number="s.lowStock" class="small-input" /></td>
          <td>{{ s.lockStock ?? 0 }}</td>
          <td><input v-model="s.picture" style="width: 180px" /></td>
          <td><button class="small danger" @click="removeRow(s)">移除</button></td>
        </tr>
      </table>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { skuApi } from '@/api'
import { confirmDo, toast } from '@/utils/ui'

const productId = ref(1)
const list = ref([])

async function load() {
  if (!productId.value) return toast('请输入商品ID', 'error')
  try {
    const data = (await skuApi.list(productId.value)) || []
    list.value = data.map((s) => ({ ...s, _key: s.id || Math.random() }))
  } catch (e) { /* ignore */ }
}

function addRow() {
  list.value.push({ _key: Math.random(), productId: productId.value, skuCode: '', saleValue: '', price: 99, promotionPrice: '', stock: 100, lowStock: 10, lockStock: 0, picture: 'https://fastly.jsdelivr.net/npm/@vant/assets/apple-1.jpeg' })
}

async function saveAll() {
  if (!productId.value) return toast('请输入商品ID', 'error')
  const news = []
  const updates = []
  for (const s of list.value) {
    const { _key, ...raw } = s
    const item = { ...raw, productId: productId.value, price: raw.price || 0, stock: raw.stock || 0, lowStock: raw.lowStock || 0, picture: raw.picture || '', saleValue: raw.saleValue || '默认规格', skuCode: raw.skuCode || `SKU-${Date.now()}` }
    if (item.id) updates.push(item)
    else news.push(item)
  }
  try {
    if (news.length) await skuApi.saveBatch(news)
    if (updates.length) await skuApi.updateBatch(updates)
    toast('SKU已保存')
    load()
  } catch (e) { /* ignore */ }
}

async function removeRow(row) {
  if (!row.id) {
    list.value = list.value.filter((x) => x._key !== row._key)
    return
  }
  if (!confirmDo('后端仅支持按商品批量删除SKU，是否删除该商品全部SKU？')) return
  await removeAll()
}

async function removeAll() {
  if (!productId.value) return toast('请输入商品ID', 'error')
  if (!confirmDo(`确定删除商品 ${productId.value} 的全部SKU？`)) return
  try { await skuApi.removeByProducts([productId.value]); toast('已删除'); list.value = [] } catch (e) { /* ignore */ }
}
</script>
