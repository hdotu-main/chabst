<template>
  <div class="category-page">
    <div class="category-layout">
      <!-- 左侧一级分类 -->
      <div class="category-sidebar">
        <div
          v-for="item in levelOneCategories"
          :key="item.id"
          class="sidebar-item"
          :class="{ active: activeCategoryId === item.id }"
          @click="onCategoryChange(item.id)"
        >
          {{ item.name }}
        </div>
      </div>

      <!-- 右侧内容 -->
      <div class="category-content">
        <van-pull-refresh v-model="refreshing" @refresh="onRefresh" class="page-refresh">
          <!-- 二级分类 -->
          <div class="level-two">
            <van-tabs v-model:active="activeLevelTwoId" @update:active="onLevelTwoChange">
              <van-tab
                v-for="item in levelTwoCategories"
                :key="item.id"
                :title="item.name"
              />
            </van-tabs>
          </div>

          <!-- 品牌筛选 -->
          <div v-if="brands.length" class="brand-filter">
            <div class="brand-title">品牌</div>
            <div class="brand-list">
              <div
                v-for="item in brands"
                :key="item.id"
                class="brand-item"
                :class="{ active: selectedBrandId === item.id }"
                @click="onBrandChange(item.id)"
              >
                <img v-if="item.logo" :src="item.logo" :alt="item.name" />
                <span>{{ item.name }}</span>
              </div>
            </div>
          </div>

          <!-- 商品列表 -->
          <GoodsList
            :list="productList"
            :loading="loading && !refreshing"
            :finished="finished && !refreshing"
            layout="grid"
            @click="onProductClick"
          />
        </van-pull-refresh>
      </div>
    </div>

    <!-- 底部导航 -->
    <TabBar />
    <van-back-top target=".category-content" :bottom="84" :right="16" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { productApi, categoryApi, brandApi } from '@/api'
import TabBar from '@/components/common/TabBar.vue'
import GoodsList from '@/components/goods/GoodsList.vue'

const route = useRoute()
const router = useRouter()

const levelOneCategories = ref([])
const levelTwoCategories = ref([])
const brands = ref([])
const productList = ref([])
const loading = ref(false)
const finished = ref(false)
const refreshing = ref(false)
let listVersion = 0

const activeCategoryId = ref(null)
const activeLevelTwoId = ref(0)
const selectedBrandId = ref(null)

const currentPage = ref(1)
const pageSize = 10
// 二级分类商品随机推荐种子：切换一级/二级分类时重新生成，翻页时保持不变
const recommendSeed = ref(Math.floor(Math.random() * 1000000000) + 1)
const refreshRecommendSeed = () => {
  recommendSeed.value = Math.floor(Math.random() * 1000000000) + 1
}

// 获取一级分类
const fetchLevelOneCategories = async () => {
  try {
    const data = await categoryApi.listLevelOne()
    levelOneCategories.value = data || []
    if (levelOneCategories.value.length && !activeCategoryId.value) {
      activeCategoryId.value = levelOneCategories.value[0].id
    }
  } catch (error) {
    console.error('获取分类失败', error)
  }
}

// 获取二级分类
const fetchLevelTwoCategories = async () => {
  if (!activeCategoryId.value) return

  try {
    const data = await categoryApi.listLevelTwo(activeCategoryId.value)
    levelTwoCategories.value = data || []
    activeLevelTwoId.value = 0
    await fetchBrands()
  } catch (error) {
    console.error('获取二级分类失败', error)
  }
}

// 获取品牌
const fetchBrands = async () => {
  const categoryId = levelTwoCategories.value[activeLevelTwoId.value]?.id || activeCategoryId.value
  if (!categoryId) return

  try {
    const data = await brandApi.pageByCategoryId({
      categoryId,
      current: 1,
      size: 20
    })
    brands.value = data || []
  } catch (error) {
    console.error('获取品牌失败', error)
  }
}

// 获取商品列表
const fetchProducts = async () => {
  if (loading.value || finished.value) return

  const version = listVersion
  const categoryId = levelTwoCategories.value[activeLevelTwoId.value]?.id

  loading.value = true
  try {
    const params = {
      current: currentPage.value,
      size: pageSize,
      status: 1
    }

    if (categoryId) {
      params.categoryId = categoryId
    }
    if (selectedBrandId.value) {
      params.brandId = selectedBrandId.value
    }

    const data = await productApi.recommend({
      ...params,
      seed: recommendSeed.value
    })
    if (version !== listVersion) return

    if (data?.records) {
      if (currentPage.value === 1) {
        productList.value = data.records
      } else {
        productList.value.push(...data.records)
      }

      if (productList.value.length >= data.total) {
        finished.value = true
      } else {
        currentPage.value++
      }
    } else {
      finished.value = true
    }
  } catch (error) {
    if (version !== listVersion) return
    console.error('获取商品失败', error)
    finished.value = true
  } finally {
    if (version === listVersion) {
      loading.value = false
    }
  }
}

// 下拉刷新：重新生成推荐种子并刷新当前分类商品
const onRefresh = async () => {
  refreshing.value = true
  try {
    listVersion++
    loading.value = false
    finished.value = false
    currentPage.value = 1
    productList.value = []
    refreshRecommendSeed()
    fetchBrands()
    await fetchProducts()
  } catch (error) {
    console.error('刷新失败', error)
  } finally {
    refreshing.value = false
  }
}

// 切换一级分类
const onCategoryChange = (id) => {
  activeCategoryId.value = id
  selectedBrandId.value = null
  currentPage.value = 1
  finished.value = false
  productList.value = []
  refreshRecommendSeed()
  fetchLevelTwoCategories()
}

// 切换二级分类
const onLevelTwoChange = () => {
  selectedBrandId.value = null
  currentPage.value = 1
  finished.value = false
  productList.value = []
  refreshRecommendSeed()
  fetchBrands()
  fetchProducts()
}

// 点击品牌跳转到品牌详情页
const onBrandChange = (id) => {
  router.push(`/brand/${id}`)
}

// 点击商品
const onProductClick = (item) => {
  router.push(`/product/${item.id}`)
}

onMounted(() => {
  fetchLevelOneCategories()
})

watch(() => route.query.categoryId, (val) => {
  if (val) {
    activeCategoryId.value = Number(val)
    // 重置状态并加载二级分类
    selectedBrandId.value = null
    currentPage.value = 1
    finished.value = false
    productList.value = []
    refreshRecommendSeed()
    fetchLevelTwoCategories()
  }
}, { immediate: true })
</script>

<style scoped>
.category-page {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: var(--bg);
}

.category-layout {
  flex: 1;
  display: flex;
  overflow: hidden;
  padding-bottom: 64px;
}

.category-sidebar {
  width: 88px;
  padding: 8px 6px;
  background: #f0f2f7;
  overflow-y: auto;
  scrollbar-width: none;
}

.category-sidebar::-webkit-scrollbar {
  display: none;
}

.sidebar-item {
  position: relative;
  padding: 14px 6px;
  margin-bottom: 4px;
  text-align: center;
  font-size: 13px;
  color: var(--ink-2);
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.sidebar-item.active {
  background: var(--surface);
  color: var(--brand);
  font-weight: 700;
  box-shadow: var(--shadow-card);
}

.sidebar-item.active::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  width: 3px;
  height: 16px;
  border-radius: 2px;
  background: var(--brand-gradient);
  transform: translateY(-50%);
}

.category-content {
  flex: 1;
  min-width: 0;
  background: var(--surface);
  overflow-y: auto;
  border-radius: 20px 0 0 0;
}

.page-refresh {
  min-height: 100%;
}

.level-two {
  position: sticky;
  top: 0;
  z-index: 10;
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: blur(12px);
}

.level-two :deep(.van-tabs__nav) {
  padding-left: 4px;
  padding-right: 4px;
}

.level-two :deep(.van-tab) {
  font-size: 13px;
}

.brand-filter {
  padding: 14px 12px;
  border-bottom: 8px solid var(--bg);
}

.brand-title {
  font-size: 13px;
  font-weight: 700;
  color: var(--ink-1);
  margin-bottom: 10px;
}

.brand-list {
  display: flex;
  gap: 8px;
  overflow-x: auto;
  scrollbar-width: none;
}

.brand-list::-webkit-scrollbar {
  display: none;
}

.brand-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  flex-shrink: 0;
  background: #f4f5f9;
  border: 1px solid transparent;
  border-radius: 16px;
  font-size: 12px;
  color: var(--ink-2);
  white-space: nowrap;
  cursor: pointer;
  transition: all 0.2s ease;
}

.brand-item.active {
  background: var(--brand-soft);
  border-color: rgba(255, 77, 79, 0.3);
  color: var(--brand);
  font-weight: 600;
}

.brand-item img {
  width: 16px;
  height: 16px;
  border-radius: 50%;
  object-fit: cover;
}
</style>
