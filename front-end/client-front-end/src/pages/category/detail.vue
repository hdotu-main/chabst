<template>
  <div class="category-detail-page">
    <van-pull-refresh v-model="refreshing" @refresh="onRefresh" class="page-refresh">
    <!-- 导航栏显示分类名称 -->
    <div class="nav-bar">
      <van-icon name="arrow-left" @click="appBack()" />
      <span class="nav-title">{{ categoryName }}</span>
      <span class="nav-placeholder"></span>
    </div>

    <!-- 三级分类列表 -->
    <div class="level-three-nav" ref="levelThreeNavRef" @scroll.passive="onLevelThreeNavScroll">
      <div
        class="nav-item"
        :class="{ active: !activeCategoryId }"
        @click="onCategoryClick(null)"
      >
        全部
      </div>
      <div
        v-for="item in levelThreeCategories"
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
      <div v-if="loading && !refreshing" class="load-more">
        <van-loading size="24px">加载中...</van-loading>
      </div>
      <div v-else-if="!refreshing && finished && productList.length" class="load-more finished">
        没有更多了
      </div>
      <div v-else-if="!productList.length && !loading && !refreshing" class="empty-state">
        <van-empty description="暂无商品" />
      </div>
    </div>
    </van-pull-refresh>
    <van-back-top :bottom="84" :right="16" />
  </div>
</template>

<script setup>
import { ref, computed, watch, nextTick, onMounted, onUnmounted, onActivated, onDeactivated } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { categoryApi, productApi } from '@/api'
import { appBack } from '@/utils/navigation'

defineOptions({ name: 'CategoryDetail' })

const route = useRoute()
const router = useRouter()

const defaultCover = 'https://fastly.jsdelivr.net/npm/@vant/assets/cat.jpeg'

const twoId = computed(() => Number(route.params.twoId))
const categoryName = computed(() => route.query.name || '分类详情')

let savedScrollTop = 0
let savedNavScrollLeft = 0
let pageActive = true
let navRestoring = false
// 从商品详情/搜索页返回时保留当前列表与滚动位置；
// 从购买页等外部重新进入时重新生成种子并刷新推荐列表
let leavingToDetail = false
let activatedOnce = false
let loadedTwoId = null
let handledRouteChange = false
const levelThreeNavRef = ref(null)
const scrollStorageKey = () => `categoryDetailScrollTop_${twoId.value}`
const navScrollStorageKey = () => `categoryDetailNavScrollLeft_${twoId.value}`
const onLevelThreeNavScroll = () => {
  if (!pageActive || navRestoring) return
  savedNavScrollLeft = levelThreeNavRef.value?.scrollLeft || 0
  if (twoId.value) {
    sessionStorage.setItem(navScrollStorageKey(), String(savedNavScrollLeft))
  }
}
const restoreLevelThreeNavScroll = () => {
  const stored = sessionStorage.getItem(navScrollStorageKey())
  savedNavScrollLeft = stored !== null ? Number(stored) || 0 : savedNavScrollLeft
  const apply = () => {
    if (levelThreeNavRef.value) {
      levelThreeNavRef.value.scrollLeft = savedNavScrollLeft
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
  if (twoId.value) {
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

const levelThreeCategories = ref([])
const productList = ref([])
const loading = ref(false)
const finished = ref(false)
const refreshing = ref(false)
let listVersion = 0

const activeCategoryId = ref(null)
const currentPage = ref(1)
const pageSize = 20
// 综合排序的随机种子：进入页面/切换分类时重新生成，翻页时保持不变
const recommendSeed = ref(Math.floor(Math.random() * 1000000000) + 1)
const refreshRecommendSeed = () => {
  recommendSeed.value = Math.floor(Math.random() * 1000000000) + 1
}
// 重置商品列表并更换推荐种子
const resetList = () => {
  listVersion++
  loading.value = false
  finished.value = false
  currentPage.value = 1
  productList.value = []
  refreshRecommendSeed()
}

// 排序字段：comprehensive-综合, saleCount-销量, price-价格, newStatus-新品
const sortField = ref('comprehensive')
const ascStatus = ref(false) // true-升序, false-降序

const sortFields = [
  { key: 'comprehensive', label: '综合', order: null },
  { key: 'saleCount', label: '销量', order: 'sale_count' },
  { key: 'price', label: '价格', order: 'price' },
  { key: 'newStatus', label: '新品', order: 'create_time' }
]

const formatPrice = (price) => {
  return price.toFixed(2)
}

// 获取三级分类
const fetchLevelThree = async () => {
  if (!twoId.value) return

  try {
    const data = await categoryApi.listLevelThree(twoId.value)
    levelThreeCategories.value = data || []
  } catch (error) {
    console.error('获取三级分类失败', error)
  }
}

// 获取商品列表
const fetchProducts = async () => {
  if (loading.value || finished.value) return

  const version = listVersion
  loading.value = true
  try {
    const params = {
      current: currentPage.value,
      size: pageSize,
      status: 1
    }

    // 添加排序参数 - order是数据库字段名，ascStatus是排序方式
    const currentSort = sortFields.find(s => s.key === sortField.value)
    if (currentSort && currentSort.order) {
      params.order = currentSort.order
      params.ascStatus = ascStatus.value
    }
    // 综合排序不传 order 和 ascStatus

    if (activeCategoryId.value) {
      params.categoryId = activeCategoryId.value
    } else if (twoId.value) {
      params.categoryId = twoId.value
    }

    let data
    if (sortField.value === 'comprehensive') {
      // 综合排序使用推荐接口：随机排序并带有刷新种子，每次进入/切换分类结果都会变化
      data = await productApi.recommend({
        current: params.current,
        size: params.size,
        categoryId: params.categoryId,
        seed: recommendSeed.value
      })
    } else {
      data = await productApi.page(params)
    }
    if (version !== listVersion) return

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
    resetList()
    savedScrollTop = 0
    sessionStorage.setItem(scrollStorageKey(), '0')
    window.scrollTo({ top: 0, behavior: 'auto' })
    await fetchLevelThree()
    await fetchProducts()
  } catch (error) {
    console.error('刷新失败', error)
  } finally {
    refreshing.value = false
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
    // 切换排序顺序
    ascStatus.value = !ascStatus.value
  } else {
    sortField.value = field
    if (field !== 'comprehensive') {
      ascStatus.value = false // 默认降序
    }
  }
  resetList()
  fetchProducts()
}

// 排序方式点击切换
const onSortOrderClick = () => {
  ascStatus.value = !ascStatus.value
  resetList()
  fetchProducts()
}

const onCategoryClick = (id) => {
  activeCategoryId.value = id
  resetList()
  fetchProducts()
}

const goProduct = (id) => {
  leavingToDetail = true
  router.push(`/product/${id}`)
}

// 同一页面缓存复用到不同二级分类时，重置状态并重新加载
watch(twoId, (newId, oldId) => {
  if (!newId || newId === oldId) return
  loadedTwoId = newId
  handledRouteChange = true
  activeCategoryId.value = null
  sortField.value = 'comprehensive'
  ascStatus.value = false
  resetList()
  sessionStorage.removeItem(scrollStorageKey())
  sessionStorage.removeItem(navScrollStorageKey())
  savedNavScrollLeft = 0
  window.scrollTo({ top: 0, behavior: 'auto' })
  fetchLevelThree()
  fetchProducts()
})

onMounted(async () => {
  loadedTwoId = twoId.value
  await fetchLevelThree()
  fetchProducts()
  window.addEventListener('scroll', handleScroll)
  restoreScrollPosition()
  restoreLevelThreeNavScroll()
})

onActivated(() => {
  pageActive = true
  window.addEventListener('scroll', handleScroll)
  // onMounted 后首次激活，不重复加载
  if (!activatedOnce) {
    activatedOnce = true
    restoreScrollPosition()
    restoreLevelThreeNavScroll()
    return
  }
  // 从商品详情/搜索页返回，或路由参数变化已由 watch 处理：不重复加载
  if (leavingToDetail || handledRouteChange || loadedTwoId !== twoId.value) {
    leavingToDetail = false
    handledRouteChange = false
    restoreScrollPosition()
    restoreLevelThreeNavScroll()
    return
  }
  // 从购买页等外部重新进入：重新生成种子刷新推荐顺序
  resetList()
  window.scrollTo({ top: 0, behavior: 'auto' })
  sessionStorage.removeItem(scrollStorageKey())
  restoreLevelThreeNavScroll()
  fetchProducts()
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
.category-detail-page {
  min-height: 100vh;
  background: var(--bg);
}

.page-refresh {
  min-height: 100vh;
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

.nav-placeholder {
  width: 20px;
}

.level-three-nav {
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

.level-three-nav::-webkit-scrollbar {
  display: none;
}

.level-three-nav .nav-item {
  flex-shrink: 0;
  padding: 6px 4px;
  font-size: 15px;
  color: #666;
  cursor: pointer;
  position: relative;
  transition: all 0.2s;
}

.level-three-nav .nav-item.active {
  color: #000;
  font-weight: 600;
}

.level-three-nav .nav-item.active::after {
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
