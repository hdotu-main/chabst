<template>
  <div>
    <h2>满减与阶梯价</h2>
    <div class="card">
      <div class="bar">
        <input v-model.number="productId" placeholder="商品ID，如 1" />
        <button class="primary" @click="load">查询</button>
        <span class="muted">预设数据：输入商品ID 1～20 可查看部分商品规则</span>
      </div>
    </div>

    <div class="card">
      <h3>商品满减（保存会覆盖该商品原有满减）</h3>
      <table>
        <tr><th>ID</th><th>满价格</th><th>减价格</th></tr>
        <tr v-for="r in fulls" :key="r.id">
          <td>{{ r.id }}</td>
          <td><input v-model.number="r.fullPrice" class="small-input" /></td>
          <td><input v-model.number="r.reducePrice" class="small-input" /></td>
        </tr>
      </table>
      <div class="bar" style="margin-top: 8px">
        <button @click="addFull">新增规则行</button>
        <button class="primary" @click="saveFull">保存满减</button>
        <button class="danger" @click="removeFull">删除该商品满减</button>
      </div>
    </div>

    <div class="card">
      <h3>商品阶梯价（保存会覆盖该商品原有阶梯价）</h3>
      <table>
        <tr><th>ID</th><th>满足数量</th><th>折扣</th><th>价格</th></tr>
        <tr v-for="r in ladders" :key="r.id">
          <td>{{ r.id }}</td>
          <td><input v-model.number="r.productCount" class="small-input" /></td>
          <td><input v-model.number="r.discount" class="small-input" /></td>
          <td><input v-model.number="r.price" class="small-input" /></td>
        </tr>
      </table>
      <div class="bar" style="margin-top: 8px">
        <button @click="addLadder">新增规则行</button>
        <button class="primary" @click="saveLadder">保存阶梯价</button>
        <button class="danger" @click="removeLadder">删除该商品阶梯价</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { promotionApi } from '@/api'
import { confirmDo, toast } from '@/utils/ui'

const productId = ref(1)
const fulls = ref([])
const ladders = ref([])

async function load() {
  if (!productId.value) return toast('请输入商品ID', 'error')
  try {
    fulls.value = ((await promotionApi.fullReductionList(productId.value)) || []).map((r) => ({ ...r, _key: r.id || Math.random() }))
    ladders.value = ((await promotionApi.ladderList(productId.value)) || []).map((r) => ({ ...r, _key: r.id || Math.random() }))
  } catch (e) { /* ignore */ }
}

function addFull() { fulls.value.push({ _key: Math.random(), fullPrice: 100, reducePrice: 10 }) }
function addLadder() { ladders.value.push({ _key: Math.random(), productCount: 2, discount: 0.9, price: 80 }) }

async function saveFull() {
  if (!fulls.value.length) return toast('请先新增满减规则', 'error')
  const list = fulls.value.map(({ _key, id, ...r }) => ({ id, productId: productId.value, fullPrice: r.fullPrice, reducePrice: r.reducePrice }))
  try { await promotionApi.fullReductionSave(list); toast('满减已保存'); load() } catch (e) { /* ignore */ }
}

async function saveLadder() {
  if (!ladders.value.length) return toast('请先新增阶梯价规则', 'error')
  const list = ladders.value.map(({ _key, id, ...r }) => ({ id, productId: productId.value, productCount: r.productCount, discount: r.discount, price: r.price }))
  try { await promotionApi.ladderSave(list); toast('阶梯价已保存'); load() } catch (e) { /* ignore */ }
}

async function removeFull() {
  if (!confirmDo('确定删除该商品全部满减？')) return
  try { await promotionApi.fullReductionRemove([productId.value]); toast('已删除'); load() } catch (e) { /* ignore */ }
}

async function removeLadder() {
  if (!confirmDo('确定删除该商品全部阶梯价？')) return
  try { await promotionApi.ladderRemove([productId.value]); toast('已删除'); load() } catch (e) { /* ignore */ }
}

onMounted(load)
</script>
