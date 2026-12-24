<template>
  <div class="brand-detail-page">
    <!-- 导航栏 -->
    <div class="nav-bar">
      <van-icon name="arrow-left" @click="appBack()" />
      <span class="nav-title">品牌详情</span>
      <van-icon name="search" @click="goSearch" />
    </div>

    <!-- 品牌信息 -->
    <div class="brand-info" v-if="brandInfo">
      <div class="brand-logo">
        <img :src="brandInfo.logo || defaultLogo" :alt="brandInfo.name" />
      </div>
      <div class="brand-content">
        <h2 class="brand-name">{{ brandInfo.name }}</h2>
      </div>
      <div class="follow-btn" @click="onFollowClick">
        {{ isFollowed ? '已关注' : '+ 关注' }}
      </div>
    </div>

    <!-- 品牌故事 -->
    <div class="brand-story" v-if="brandInfo?.brandStory">
      <div class="story-content" :class="{ expanded: storyExpanded }">
        {{ brandInfo.brandStory }}
      </div>
      <span v-if="isStoryLong" class="story-toggle" @click="storyExpanded = !storyExpanded">
        {{ storyExpanded ? '收起' : '展开' }}
      </span>
    </div>

    <!-- 一级分类导航 -->
    <div class="category-nav" v-if="brandCategories.length || brandInfo" ref="categoryNavRef" @scroll.passive="onCategoryNavScroll">
      <div
        class="nav-item"
        :class="{ active: !activeCategoryId }"
        @click="onCategoryClick(null)"
      >
        综合
      </div>
      <div
        v-for="item in brandCategories"
        :key="item.id"
        class="nav-item"
        :class="{ active: activeCategoryId === item.id }"
        @click="onCategoryClick(item.id)"
      >
        {{ item.name }}
      </div>
    </div>

    <!-- 排序栏 -->
    <div class="sort-bar">
      <div
        v-for="item in sortFields"
        :key="item.key"
        class="sort-item"
        :class="{ active: sortField === item.key }"
        @click="onSortFieldClick(item.key)"
      >
        {{ item.label }}
      </div>
      <!-- 排序方式 -->
      <div class="sort-item" @click="onSortOrderClick">
        {{ ascStatus ? '升序' : '降序' }}
      </div>
    </div>

    <!-- 商品列表 -->
    <div class="product-section">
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
      <!-- 加载状态 -->
      <div v-if="loading" class="load-more">
        <van-loading size="24px">加载中...</van-loading>
      </div>
      <div v-else-if="finished && productList.length" class="load-more finished">
        没有更多了
      </div>
      <div v-else-if="!productList.length && !loading" class="empty-state">
        <van-empty description="暂无商品" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, nextTick, onMounted, onUnmounted, onActivated, onDeactivated } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { productApi, categoryApi, brandApi, followBrandApi } from '@/api'
import { Toast } from 'vant'
import { appBack } from '@/utils/navigation'

defineOptions({ name: 'BrandDetail' })

const route = useRoute()
const router = useRouter()

const defaultLogo = 'https://fastly.jsdelivr.net/npm/@vant/assets/user-active.png'
const defaultCover = 'https://fastly.jsdelivr.net/npm/@vant/assets/cat.jpeg'

const brandId = computed(() => Number(route.params.id))

let savedScrollTop = 0
let savedNavScrollLeft = 0
let pageActive = true
let navRestoring = false
const categoryNavRef = ref(null)
const scrollStorageKey = () => `brandDetailScrollTop_${brandId.value}`
const navScrollStorageKey = () => `brandCategoryNavScrollLeft_${brandId.value}`
const onCategoryNavScroll = () => {
  if (!pageActive || navRestoring) return
  savedNavScrollLeft = categoryNavRef.value?.scrollLeft || 0
  if (brandId.value) {
    sessionStorage.setItem(navScrollStorageKey(), String(savedNavScrollLeft))
  }
}
const restoreCategoryNavScroll = () => {
  const stored = sessionStorage.getItem(navScrollStorageKey())
  savedNavScrollLeft = stored !== null ? Number(stored) || 0 : savedNavScrollLeft
  const apply = () => {
    if (categoryNavRef.value) {
      categoryNavRef.value.scrollLeft = savedNavScrollLeft
    }
  }
  navRestoring = true
  nextTick(() => {
    apply()
    requestAnimationFrame(() => {
      apply()
      requestAnimationFrame(apply)
    })
  })
  setTimeout(apply, 100)
  setTimeout(() => {
    apply()
    navRestoring = false
  }, 200)
}
const saveScrollPosition = () => {
  savedScrollTop = window.scrollY || document.documentElement.scrollTop || 0
  if (brandId.value) {
    sessionStorage.setItem(scrollStorageKey(), String(savedScrollTop))
  }
}
const restoreScrollPosition = () => {
  const top = Number(sessionStorage.getItem(scrollStorageKey()) ?? savedScrollTop) || 0
  nextTick(() => {
    requestAnimationFrame(() => {
      window.scrollTo({ top, behavior: 'auto' })
    })
  })
}

const brandInfo = ref(null)
const brandCategories = ref([])
const productList = ref([])
const loading = ref(false)
const finished = ref(false)

const activeCategoryId = ref(null)
const isFollowed = ref(false)
const storyExpanded = ref(false)
const currentPage = ref(1)
const pageSize = 20

// 品牌故事是否超过折叠阈值（80字符）
const isStoryLong = computed(() => {
  return brandInfo.value?.brandStory && brandInfo.value.brandStory.length > 80
})

// 排序字段：comprehensive-综合, saleCount-销量, price-价格, newStatus-新品
const sortField = ref('comprehensive')
const ascStatus = ref(false)

const sortFields = [
  { key: 'comprehensive', label: '综合', order: null },
  { key: 'saleCount', label: '销量', order: 'sale_count' },
  { key: 'price', label: '价格', order: 'price' },
  { key: 'newStatus', label: '新品', order: 'create_time' }
]

const formatPrice = (price) => {
  return price.toFixed(2)
}

// 获取品牌信息（包含followStatus字段）
const fetchBrandInfo = async () => {
  if (!brandId.value) return

  try {
    const data = await brandApi.getById(brandId.value)
    brandInfo.value = data
    // 从品牌信息中获取关注状态
    isFollowed.value = data?.followStatus || false
  } catch (error) {
    console.error('获取品牌信息失败', error)
    Toast.fail('获取品牌信息失败')
  }
}

// 获取品牌一级分类
const fetchBrandCategories = async () => {
  if (!brandId.value) return

  try {
    const data = await categoryApi.listByBrandId(brandId.value)
    brandCategories.value = data || []
  } catch (error) {
    console.error('获取品牌分类失败', error)
  }
}

// 获取商品列表
const fetchProducts = async () => {
  if (loading.value || finished.value) return

  loading.value = true
  try {
    const params = {
      current: currentPage.value,
      size: pageSize,
      status: 1,
      brandId: brandId.value
    }

    // 添加分类筛选
    if (activeCategoryId.value) {
      params.categoryId = activeCategoryId.value
    }

    // 添加排序参数
    const currentSort = sortFields.find(s => s.key === sortField.value)
    if (currentSort && currentSort.order) {
      params.order = currentSort.order
      params.ascStatus = ascStatus.value
    }

    const data = await productApi.page(params)

    if (data?.records) {
      productList.value.push(...data.records)
      if (productList.value.length >= data.total || data.records.length === 0) {
        finished.value = true
      } else {
        currentPage.value++
      }
    } else {
      finished.value = true
    }
  } catch (error) {
    console.error('获取商品失败', error)
    finished.value = true
  } finally {
    loading.value = false
  }
}

// 滚动监听
const handleScroll = () => {
  if (!pageActive || loading.value || finished.value) return

  const scrollTop = window.scrollY || document.documentElement.scrollTop
  const windowHeight = window.innerHeight
  const documentHeight = document.documentElement.scrollHeight

  if (scrollTop + windowHeight >= documentHeight - 200) {
    fetchProducts()
  }
}

const onSortFieldClick = (field) => {
  if (sortField.value === field && field !== 'comprehensive') {
    ascStatus.value = !ascStatus.value
  } else {
    sortField.value = field
    if (field !== 'comprehensive') {
      ascStatus.value = false
    }
  }
  currentPage.value = 1
  finished.value = false
  productList.value = []
  fetchProducts()
}

const onSortOrderClick = () => {
  ascStatus.value = !ascStatus.value
  currentPage.value = 1
  finished.value = false
  productList.value = []
  fetchProducts()
}

const onCategoryClick = (id) => {
  activeCategoryId.value = id
  currentPage.value = 1
  finished.value = false
  productList.value = []
  fetchProducts()
}

// 关注/取消关注
const onFollowClick = async () => {
  if (!brandId.value) return

  try {
    if (isFollowed.value) {
      await followBrandApi.unfollow(brandId.value)
      isFollowed.value = false
      Toast.success('已取消关注')
    } else {
      await followBrandApi.follow(brandId.value)
      isFollowed.value = true
      Toast.success('关注成功')
    }
  } catch (error) {
    console.error('操作失败', error)
    Toast.fail(isFollowed.value ? '取消关注失败' : '关注失败')
  }
}

const goSearch = () => {
  router.push('/search')
}

const goProduct = (id) => {
  router.push(`/product/${id}`)
}

// 同一页面缓存复用到不同品牌时，重置状态并重新加载
watch(brandId, (newId, oldId) => {
  if (!newId || newId === oldId) return
  activeCategoryId.value = null
  sortField.value = 'comprehensive'
  ascStatus.value = false
  currentPage.value = 1
  finished.value = false
  productList.value = []
  sessionStorage.removeItem(scrollStorageKey())
  sessionStorage.removeItem(navScrollStorageKey())
  savedNavScrollLeft = 0
  window.scrollTo({ top: 0, behavior: 'auto' })
  fetchBrandInfo()
  fetchBrandCategories()
  fetchProducts()
})

onMounted(async () => {
  await fetchBrandInfo()
  await fetchBrandCategories()
  fetchProducts()
  window.addEventListener('scroll', handleScroll)
  restoreScrollPosition()
  restoreCategoryNavScroll()
})

onActivated(() => {
  pageActive = true
  window.addEventListener('scroll', handleScroll)
  restoreScrollPosition()
  restoreCategoryNavScroll()
})

onDeactivated(() => {
  pageActive = false
  window.removeEventListener('scroll', handleScroll)
  saveScrollPosition()
})

onUnmounted(() => {
  pageActive = false
  saveScrollPosition()
  window.removeEventListener('scroll', handleScroll)
})
</script>

<style scoped>
.brand-detail-page {
  min-height: 100vh;
  background: var(--bg);
}

.nav-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  background: #fff;
  position: sticky;
  top: 0;
  z-index: 100;
}

.nav-title {
  font-size: 16px;
  font-weight: 500;
}

/* 品牌信息 */
.brand-info {
  display: flex;
  align-items: center;
  padding: 16px;
  background: #fff;
  gap: 12px;
}

.brand-logo {
  flex-shrink: 0;
  width: 60px;
  height: 60px;
  border-radius: 8px;
  overflow: hidden;
  background: var(--bg);
}

.brand-logo img {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.brand-content {
  flex: 1;
  min-width: 0;
}

.brand-name {
  font-size: 18px;
  font-weight: 600;
  margin: 0;
  color: #333;
}

.follow-btn {
  flex-shrink: 0;
  padding: 6px 16px;
  font-size: 14px;
  color: #fff;
  background: #000;
  border-radius: 16px;
  cursor: pointer;
}

/* 品牌故事 */
.brand-story {
  padding: 12px 16px;
  background: #fff;
  border-bottom: 1px solid var(--bg);
}

.story-content {
  font-size: 14px;
  color: #666;
  line-height: 1.6;
  margin-bottom: 8px;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  transition: all 0.3s;
}

.story-content.expanded {
  display: block;
  -webkit-line-clamp: unset;
}

.story-toggle {
  display: block;
  font-size: 13px;
  color: #999;
  cursor: pointer;
  text-align: right;
}

/* 分类导航 */
.category-nav {
  display: flex;
  gap: 12px;
  padding: 2px 8px 14px 8px;
  background: #fff;
  overflow-x: auto;
  border-bottom: 1px solid var(--bg);
  scrollbar-width: none;
  -ms-overflow-style: none;
  align-items: flex-end;
}

.category-nav::-webkit-scrollbar {
  display: none;
}

.category-nav .nav-item {
  flex-shrink: 0;
  padding: 6px 4px;
  font-size: 15px;
  color: #666;
  cursor: pointer;
  position: relative;
  transition: all 0.2s;
}

.category-nav .nav-item.active {
  color: #000;
  font-weight: 600;
}

.category-nav .nav-item.active::after {
  content: '';
  position: absolute;
  bottom: -1px;
  left: 0;
  width: 100%;
  height: 2px;
  background: #000;
  border-radius: 1px;
}

/* 排序栏 */
.sort-bar {
  display: flex;
  justify-content: space-between;
  padding: 12px 16px;
  background: #fff;
  border-bottom: 1px solid var(--bg);
  position: sticky;
  top: 44px;
  z-index: 99;
  align-items: center;
}

.sort-item {
  flex: 1;
  text-align: center;
  font-size: 14px;
  color: #666;
  cursor: pointer;
  transition: all 0.2s;
  white-space: nowrap;
}

.sort-item.active {
  color: #000;
  font-weight: bold;
}

/* 商品列表 */
.product-section {
  padding: 8px;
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

.load-more {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 16px;
  color: #999;
  font-size: 14px;
}

.load-more.finished {
  color: #ccc;
}

.empty-state {
  padding: 40px 0;
}
</style>
