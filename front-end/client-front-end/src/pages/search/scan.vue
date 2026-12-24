<template>
  <div class="scan-page">
    <NavBar title="AI识货" :left-arrow="true" @click-left="appBack()" />

    <div class="content">
      <!-- 上传图片区域 -->
      <div class="upload-area" @click="selectImage">
        <img v-if="selectedImage" :src="selectedImage" class="uploaded-image" />
        <template v-else>
          <van-icon name="photograph" size="48" color="#999" />
          <p>点击上传商品图片</p>
        </template>
        <van-icon v-if="selectedImage" name="clear" class="clear-icon" @click.stop="clearImage" />
      </div>

      <!-- 搜索结果 -->
      <template v-if="productList.length || searched">
        <!-- 排序选择 -->
        <div class="sort-bar">
          <div
            class="sort-item"
            :class="{ active: sort === 0 }"
            @click="onSortClick(0)"
          >
            销量
          </div>
          <div
            class="sort-item price-btn"
            :class="{ active: sort === 1 || sort === 2 }"
            @click="onPriceClick"
          >
            价格
            <span class="arrows">
              <span class="arrow-up" :class="{ bold: sort === 2 }"></span>
              <span class="arrow-down" :class="{ bold: sort === 1 }"></span>
            </span>
          </div>
        </div>

        <!-- 搜索加载中 -->
        <div v-if="loading && !productList.length" class="search-loading">
          <van-loading size="32" vertical>识别中...</van-loading>
        </div>

        <div v-if="productList.length" class="result-section">
          <div class="section-title">识别结果</div>
          <van-list
            v-model:loading="loading"
            :finished="finished"
            :finished-text="productList.length ? '没有更多了' : ''"
            @load="onLoad"
          >
            <div class="product-grid">
              <div
                v-for="item in productList"
                :key="item.id"
                class="product-item"
                @click="goProduct(item.id)"
              >
                <img :src="item.cover || defaultCover" />
                <div class="product-name">{{ item.name }}</div>
                <div class="product-price">¥{{ formatPrice(item.price) }}</div>
              </div>
            </div>
          </van-list>
        </div>

        <van-empty v-if="searched && !loading && !productList.length" description="未识别到相关商品" />
      </template>
    </div>

    <!-- 隐藏的文件输入 -->
    <input
      ref="fileInput"
      type="file"
      accept="image/*"
      style="display: none"
      @change="onFileChange"
    />
  </div>
</template>

<script setup>
import { ref, onActivated, onDeactivated, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import { productApi } from '@/api'
import NavBar from '@/components/common/NavBar.vue'
import { appBack } from '@/utils/navigation'
import { compressImage, validateUploadSize } from '@/utils/image'

defineOptions({ name: 'SearchScan' })

const router = useRouter()

// 记录滚动位置，返回该页面时恢复
let savedScrollTop = 0
const saveScrollPosition = () => {
  savedScrollTop = window.scrollY || document.documentElement.scrollTop || 0
}
const restoreScrollPosition = () => {
  requestAnimationFrame(() => {
    window.scrollTo({ top: savedScrollTop, behavior: 'auto' })
  })
}

onActivated(() => {
  restoreScrollPosition()
})
onDeactivated(() => {
  saveScrollPosition()
})
onUnmounted(() => {
  saveScrollPosition()
})

const defaultCover = 'https://fastly.jsdelivr.net/npm/@vant/assets/cat.jpeg'

const fileInput = ref(null)
const selectedImage = ref(null)
const imageFile = ref(null)

const productList = ref([])
const loading = ref(false)
const finished = ref(false)
const searched = ref(false)
const currentPage = ref(1)
const sort = ref(0) // 0-按销量 1-价格从高到低 2-价格从低到高

const formatPrice = (price) => {
  return Number(price).toFixed(2)
}

const selectImage = () => {
  fileInput.value?.click()
}

const onFileChange = async (e) => {
  const file = e.target.files?.[0]
  e.target.value = ''
  if (!file) return

  if (!file.type || !file.type.startsWith('image/')) {
    showToast('请选择图片文件')
    return
  }

  selectedImage.value = URL.createObjectURL(file)

  try {
    // 压缩后上传识别，减少传输与模型处理耗时
    const compressed = await compressImage(file, {
      maxDimension: 1280,
      maxSizeMB: 2
    })
    validateUploadSize(compressed, 10)
    imageFile.value = compressed
  } catch (error) {
    console.warn('图片压缩失败，使用原图识别', error)
    imageFile.value = file
  }

  productList.value = []
  searched.value = false
  currentPage.value = 1
  finished.value = false
  sort.value = 0

  // 开始搜索
  searchByImage()
}

const clearImage = () => {
  selectedImage.value = null
  imageFile.value = null
  productList.value = []
  searched.value = false
  currentPage.value = 1
  finished.value = false
  sort.value = 0
}

const onSortChange = () => {
  currentPage.value = 1
  finished.value = false
  productList.value = []
  searchByImage()
}

const onSortClick = (value) => {
  if (sort.value === value) return
  sort.value = value
  onSortChange()
}

const onPriceClick = () => {
  // 在价格从高到低(1)和价格从低到高(2)之间切换
  sort.value = sort.value === 1 ? 2 : 1
  onSortChange()
}

const searchByImage = async () => {
  if (!imageFile.value) return

  loading.value = true
  searched.value = true

  try {
    // 直接使用图片文件搜索商品
    const data = await productApi.pageByPhoto({
      file: imageFile.value,
      current: currentPage.value,
      sort: sort.value
    })

    if (data?.records) {
      productList.value.push(...data.records)
      if (productList.value.length >= data.total) {
        finished.value = true
      }
    } else {
      finished.value = true
    }
  } catch (error) {
    console.error('图片搜索失败', error)
    showToast('搜索失败，请重试')
  } finally {
    loading.value = false
  }
}

const onLoad = async () => {
  if (loading.value || finished.value || !imageFile.value) return

  currentPage.value++
  loading.value = true

  try {
    // 直接使用图片文件搜索商品
    const data = await productApi.pageByPhoto({
      file: imageFile.value,
      current: currentPage.value,
      sort: sort.value
    })

    if (data?.records) {
      productList.value.push(...data.records)
      if (productList.value.length >= data.total) {
        finished.value = true
      }
    } else {
      finished.value = true
    }
  } catch (error) {
    console.error('加载更多失败', error)
    finished.value = true
  } finally {
    loading.value = false
  }
}

const goProduct = (id) => {
  router.push(`/product/${id}`)
}
</script>

<style scoped>
.scan-page {
  min-height: 100vh;
  background: var(--bg);
}

.content {
  padding: 16px;
}

.upload-area {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  height: 200px;
  background: #fff;
  border-radius: 12px;
  border: 2px dashed #ddd;
  cursor: pointer;
  overflow: hidden;
}

.upload-area p {
  margin-top: 12px;
  color: #999;
  font-size: 14px;
}

.uploaded-image {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.clear-icon {
  position: absolute;
  top: 8px;
  right: 8px;
  font-size: 24px;
  color: #fff;
  background: rgba(0,0,0,0.5);
  border-radius: 50%;
  padding: 4px;
  cursor: pointer;
}

.sort-bar {
  display: flex;
  align-items: center;
  background: #fff;
  padding: 8px 12px;
  margin: 16px -16px 0 -16px;
  gap: 8px;
}

.sort-item {
  flex: 1;
  text-align: center;
  padding: 6px 0;
  font-size: 14px;
  color: #666;
  cursor: pointer;
  transition: color 0.2s;
}

.sort-item.active {
  color: var(--brand);
  font-weight: 500;
}

.price-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 2px;
}

.arrows {
  display: inline-flex;
  flex-direction: column;
  gap: 2px;
  margin-left: 4px;
}

.arrow-up {
  width: 0;
  height: 0;
  border-left: 4px solid transparent;
  border-right: 4px solid transparent;
  border-bottom: 4px solid #999;
}

.arrow-down {
  width: 0;
  height: 0;
  border-left: 4px solid transparent;
  border-right: 4px solid transparent;
  border-top: 4px solid #999;
}

.arrow-up.bold,
.arrow-down.bold {
  border-bottom-color: var(--brand);
  border-top-color: var(--brand);
}

.search-loading {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 60px 0;
}

.result-section {
  margin-top: 16px;
}

.section-title {
  font-size: 16px;
  font-weight: 500;
  margin-bottom: 12px;
}

.product-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px;
}

.product-item {
  background: #fff;
  border-radius: 8px;
  overflow: hidden;
  cursor: pointer;
}

.product-item img {
  width: 100%;
  height: 180px;
  object-fit: cover;
}

.product-name {
  padding: 8px;
  font-size: 14px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.product-price {
  padding: 0 8px 8px;
  font-size: 16px;
  font-weight: bold;
  color: var(--brand);
}
</style>
