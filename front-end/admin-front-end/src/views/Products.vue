<template>
  <div>
    <h2>商品管理</h2>
    <div class="card">
      <div class="bar">
        <input v-model="query.name" placeholder="商品名称" />
        <input v-model="query.productSn" placeholder="货号" />
        <input v-model.number="query.categoryId" placeholder="分类ID" class="small-input" />
        <input v-model.number="query.brandId" placeholder="品牌ID" class="small-input" />
        <select v-model="query.status"><option value="">全部状态</option><option :value="1">上架</option><option :value="0">下架</option></select>
        <button class="primary" @click="(query.current = 1, load())">搜索</button>
        <button @click="openAdd">新增商品</button>
      </div>
      <div class="bar">
        <button @click="batch('status')">批量切换上架</button>
        <button @click="batch('new')">批量切换新品</button>
        <button @click="batch('recommend')">批量切换推荐</button>
        <button @click="batch('preview')">批量切换预告</button>
        <button class="danger" @click="batchRemove">批量删除</button>
      </div>
      <table>
        <tr><th><input type="checkbox" :checked="allChecked" @change="toggleAll" /></th><th>ID</th><th>封面</th><th>名称</th><th>货号</th><th>分类/品牌</th><th>价格</th><th>状态</th><th>新品/推荐/预告</th><th>操作</th></tr>
        <tr v-for="p in list" :key="p.id">
          <td><input type="checkbox" :value="p.id" v-model="selected" /></td>
          <td>{{ p.id }}</td>
          <td><img v-if="p.cover" class="thumb" :src="p.cover" /></td>
          <td>{{ p.name }}</td><td>{{ p.productSn }}</td>
          <td>{{ p.categoryName || p.categoryId }} / {{ p.brandName || p.brandId }}</td>
          <td>{{ p.price }}</td>
          <td><span class="tag" :class="p.status === 1 ? 'green' : 'gray'">{{ p.status === 1 ? '上架' : '下架' }}</span></td>
          <td>{{ p.newStatus ? '新' : '-' }} / {{ p.recommendStatus ? '推' : '-' }} / {{ p.previewStatus ? '预' : '-' }}</td>
          <td>
            <button class="small" @click="openEdit(p)">编辑</button>
            <button class="small danger" @click="removeOne(p.id)">删除</button>
          </td>
        </tr>
      </table>
      <Pager :current="query.current" :has-more="list.length < query.size" :total="total" @change="(p) => { query.current = p; load() }" />
    </div>

    <Modal v-model="visible" :title="form.id ? '编辑商品' : '新增商品'">
      <div class="bar">
        <button @click="fillPreset">填入示例数据</button>
        <span class="muted">预设商品可直接保存，用于快速测试</span>
      </div>
      <div class="form-grid">
        <label>货号</label><input v-model="form.productSn" />
        <label>名称</label><input v-model="form.name" />
        <label>副标题</label><input v-model="form.subTitle" />
        <label>分类ID</label><input v-model.number="form.categoryId" type="number" />
        <label>品牌ID</label><input v-model.number="form.brandId" type="number" />
        <label>运费模板ID</label><input v-model.number="form.freightId" type="number" />
        <label>封面URL</label><input v-model="form.cover" />
        <label>上传封面</label><input type="file" accept="image/*" @change="(e) => uploadImage(e, 'cover')" />
        <label>描述</label><textarea v-model="form.description" rows="2"></textarea>
        <label>销售价/原价</label>
        <div class="bar" style="margin: 0"><input v-model.number="form.price" type="number" placeholder="销售价" /><input v-model.number="form.originalPrice" type="number" placeholder="原价" /></div>
        <label>赠送积分</label><input v-model.number="form.giftPoint" type="number" />
        <label>积分抵扣</label><select v-model.number="form.pointsUseLimit"><option :value="1">可用</option><option :value="0">不可用</option></select>
        <label>单位/重量</label>
        <div class="bar" style="margin: 0"><input v-model="form.unit" /><input v-model.number="form.weight" type="number" placeholder="重量kg" /></div>
        <label>状态/新品/推荐/预告</label>
        <div class="bar" style="margin: 0">
          <select v-model.number="form.status"><option :value="1">上架</option><option :value="0">下架</option></select>
          <select v-model.number="form.newStatus"><option :value="1">新品</option><option :value="0">非新品</option></select>
          <select v-model.number="form.recommendStatus"><option :value="1">推荐</option><option :value="0">不推荐</option></select>
          <select v-model.number="form.previewStatus"><option :value="1">预告</option><option :value="0">不预告</option></select>
        </div>
        <label>服务/限购/促销类型</label>
        <div class="bar" style="margin: 0">
          <input v-model="form.serviceValue" placeholder="如 1;3" />
          <input v-model.number="form.promotionLimit" type="number" placeholder="限购0不限" class="small-input" />
          <input v-model.number="form.promotionType" type="number" placeholder="0-4" class="small-input" />
        </div>
        <label>商品图片</label><textarea v-model="showPhotosText" rows="2" placeholder="每行一个图片URL"></textarea>
        <label>上传商品图</label><input type="file" accept="image/*" @change="(e) => uploadImage(e, 'showPhoto')" />
        <label>详情图片</label><textarea v-model="detailPhotosText" rows="2" placeholder="每行一个图片URL"></textarea>
        <label>商品属性(JSON)</label><textarea v-model="attributesText" rows="3"></textarea>
        <label>SKU库存(JSON)</label><textarea v-model="skusText" rows="4"></textarea>
        <label></label><button class="primary" @click="save">保存</button>
      </div>
    </Modal>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import Modal from '@/components/Modal.vue'
import Pager from '@/components/Pager.vue'
import { productApi } from '@/api'
import { presets } from '@/presets'
import { clean } from '@/utils/form'
import { confirmDo, toast } from '@/utils/ui'

const query = reactive({ current: 1, size: 10, name: '', productSn: '', categoryId: '', brandId: '', status: '' })
const list = ref([])
const total = ref(0)
const selected = ref([])
const visible = ref(false)
const showPhotosText = ref('')
const detailPhotosText = ref('')
const attributesText = ref('')
const skusText = ref('')
const form = reactive({})
const allChecked = computed(() => list.value.length > 0 && selected.value.length === list.value.length)

function toggleAll(e) { selected.value = e.target.checked ? list.value.map((x) => x.id) : [] }

async function load() {
  try {
    const data = await productApi.page(clean(query))
    list.value = data.records || []
    total.value = data.total || 0
    selected.value = []
  } catch (e) { /* ignore */ }
}

function resetForm(src = {}) {
  Object.assign(form, {
    id: src.id ?? null,
    productSn: src.productSn ?? '',
    name: src.name ?? '',
    subTitle: src.subTitle ?? '',
    categoryId: src.categoryId ?? '',
    brandId: src.brandId ?? '',
    freightId: src.freightId ?? '',
    cover: src.cover ?? '',
    description: src.description ?? '',
    price: src.price ?? '',
    originalPrice: src.originalPrice ?? '',
    promotionPrice: src.promotionPrice ?? '',
    giftPoint: src.giftPoint ?? 0,
    pointsUseLimit: src.pointsUseLimit ?? 1,
    unit: src.unit ?? '件',
    weight: src.weight ?? 0,
    status: src.status ?? 1,
    newStatus: src.newStatus ?? 0,
    recommendStatus: src.recommendStatus ?? 0,
    previewStatus: src.previewStatus ?? 0,
    serviceValue: src.serviceValue ?? '',
    promotionLimit: src.promotionLimit ?? 0,
    promotionType: src.promotionType ?? 0
  })
}

function openAdd() {
  resetForm({})
  showPhotosText.value = ''
  detailPhotosText.value = ''
  attributesText.value = ''
  skusText.value = ''
  visible.value = true
}

function fillPreset() {
  const p = presets.product
  resetForm({ ...p, id: form.id })
  showPhotosText.value = p.showPhotoList.join('\n')
  detailPhotosText.value = p.detailPhotoList.join('\n')
  attributesText.value = JSON.stringify(p.attributeValueDTOList)
  skusText.value = JSON.stringify(p.skuStockDTOList)
}

async function openEdit(p) {
  try {
    const d = await productApi.detail(p.id)
    resetForm(d)
    showPhotosText.value = (d.showPhotoList || []).join('\n')
    detailPhotosText.value = (d.detailPhotoList || []).join('\n')
    attributesText.value = JSON.stringify(d.attributeValueDTOList || [])
    skusText.value = JSON.stringify(d.skuStockDTOList || [])
    visible.value = true
  } catch (e) { /* ignore */ }
}

async function uploadImage(e, target) {
  const file = e.target.files[0]
  if (!file) return
  try {
    const url = await productApi.upload(file)
    if (target === 'cover') form.cover = url
    else {
      showPhotosText.value = (showPhotosText.value ? showPhotosText.value + '\n' : '') + url
      if (!form.cover) form.cover = url
    }
    toast('图片上传成功')
  } catch (err) { /* ignore */ }
  e.target.value = ''
}

function parseJson(text, label) {
  const v = String(text || '').trim()
  if (!v) return []
  try {
    const data = JSON.parse(v)
    if (!Array.isArray(data)) throw new Error()
    return data
  } catch (e) {
    toast(`${label} 不是合法的 JSON 数组`, 'error')
    throw e
  }
}

async function save() {
  let attributes, skus
  try {
    attributes = parseJson(attributesText.value, '商品属性')
    skus = parseJson(skusText.value, 'SKU库存')
  } catch (e) { return }
  const listFromText = (t) => String(t || '').split(/\n|,/).map((s) => s.trim()).filter(Boolean)
  const data = clean({
    ...form,
    showPhotoList: listFromText(showPhotosText.value),
    detailPhotoList: listFromText(detailPhotosText.value),
    attributeValueDTOList: attributes,
    skuStockDTOList: skus
  })
  if (!data.attributeValueDTOList) data.attributeValueDTOList = []
  if (!data.skuStockDTOList) data.skuStockDTOList = []
  try {
    if (form.id) await productApi.update(data)
    else await productApi.save(data)
    toast('保存成功')
    visible.value = false
    load()
  } catch (e) { /* ignore */ }
}

async function removeOne(id) {
  if (!confirmDo('确定删除该商品？')) return
  try { await productApi.remove([id]); toast('已删除'); load() } catch (e) { /* ignore */ }
}

async function batch(type) {
  if (!selected.value.length) return toast('请先勾选商品', 'error')
  try {
    const map = {
      status: productApi.toggleStatus,
      new: productApi.toggleNew,
      recommend: productApi.toggleRecommend,
      preview: productApi.togglePreview
    }
    await map[type](selected.value)
    toast('操作成功')
    load()
  } catch (e) { /* ignore */ }
}

async function batchRemove() {
  if (!selected.value.length) return toast('请先勾选商品', 'error')
  if (!confirmDo(`确定删除选中的 ${selected.value.length} 个商品？`)) return
  try { await productApi.remove(selected.value); toast('已删除'); load() } catch (e) { /* ignore */ }
}

onMounted(load)
</script>
