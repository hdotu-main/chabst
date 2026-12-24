<template>
  <div class="buy-page">
    <!-- 固定导航区域 -->
    <div class="sticky-header">
      <!-- 搜索栏 -->
      <div class="search-bar">
        <div class="search-pill" @click="goSearch">
          <van-icon name="search" class="search-icon" />
          <span>搜索商品、品牌</span>
        </div>
        <div class="scan-btn" @click.stop="goScan">
          <!-- 识图/AI识货图标：图片 + 放大镜 -->
          <svg
            class="recognize-icon"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            stroke-width="1.8"
            stroke-linecap="round"
            stroke-linejoin="round"
          >
            <rect x="2.5" y="4.5" width="13" height="11" rx="2" />
            <circle cx="6.2" cy="8.2" r="1.1" />
            <path d="M3 14l3.2-3.2 2.6 2.6 1.8-1.8 4 3.4" />
            <circle cx="16.5" cy="15.5" r="3" />
            <path d="M18.7 17.7L21.5 20.5" />
          </svg>
        </div>
      </div>

      <!-- 一级分类导航 -->
      <div class="level-one-nav">
        <div class="nav-scroll" ref="navScrollRef" @scroll.passive="onNavScroll">
          <div
            class="nav-item"
            :class="{ active: !activeCategoryId }"
            @click="onRecommendClick"
          >
            推荐
          </div>
          <div class="nav-item flash-sale-item" @click="goFlashSale">
            <van-icon name="fire-o" />
            秒杀
          </div>
          <div
            v-for="item in levelOneCategories"
            :key="item.id"
            class="nav-item"
            :class="{ active: activeCategoryId === item.id }"
            @click="onCategoryClick(item.id)"
          >
            {{ item.name }}
          </div>
        </div>
      </div>
    </div>

    <!-- 当前专题展示 -->
    <van-pull-refresh v-model="refreshing" @refresh="onRefresh" class="page-refresh">
      <div v-if="currentSubject" class="subject-banner" @click="goSubject">
        <img :src="currentSubject.picture" :alt="currentSubject.title" />
        <div class="subject-info">
          <div class="subject-title">{{ currentSubject.title }}</div>
          <div v-if="currentSubject.description" class="subject-desc">{{ currentSubject.description }}</div>
          <span class="subject-btn">立即探索 <van-icon name="arrow" /></span>
        </div>
      </div>

      <!-- 二级分类和品牌（选中分类时显示，图标形式） -->
      <div v-if="activeCategoryId" class="category-brand-grid">
        <!-- 二级分类 -->
        <div
          v-for="item in displayLevelTwo"
          :key="'cat-' + item.id"
          class="grid-item"
          @click="onLevelTwoClick(item.id, item.name)"
        >
          <div class="item-icon">
            <van-icon name="apps-o" size="22" />
          </div>
          <span class="item-name">{{ item.name }}</span>
        </div>
        <!-- 品牌 -->
        <div
          v-for="item in brands"
          :key="'brand-' + item.id"
          class="grid-item"
          @click="onBrandClick(item.id, item.name)"
        >
          <div class="item-icon">
            <img v-if="item.logo" :src="item.logo" />
            <van-icon v-else name="bag-o" size="22" />
          </div>
          <span class="item-name">{{ item.name }}</span>
        </div>
      </div>

      <!-- 商品列表 -->
      <div class="product-section">
        <div class="section-head">
          <div>
            <div class="section-title">{{ activeCategoryId ? '分类精选' : '为你推荐' }}</div>
            <div class="section-subtitle">发现更多品质好物</div>
          </div>
          <span class="section-more">实时更新</span>
        </div>
        <div class="product-grid">
          <div
            v-for="item in productList"
            :key="item.id"
            class="product-item"
            @click="goProduct(item.id)"
          >
            <div class="product-cover">
              <img :src="item.cover || defaultCover" />
              <span v-if="item.newStatus === 1" class="product-badge">新品</span>
            </div>
            <div class="product-body">
              <div class="product-name">{{ item.name }}</div>
              <div class="product-subtitle">{{ item.subTitle || '品质保障 · 极速发货' }}</div>
              <div class="product-footer">
                <span class="product-price"><small>¥</small>{{ formatPrice(item.price) }}</span>
                <span v-if="item.originalPrice && item.originalPrice > item.price" class="product-original">¥{{ formatPrice(item.originalPrice) }}</span>
              </div>
            </div>
          </div>
        </div>
        <!-- 加载状态 -->
        <div v-if="loading && !refreshing" class="load-more">
          <van-loading size="20px">加载中...</van-loading>
        </div>
        <div v-else-if="!refreshing && finished && productList.length" class="load-more finished">
          · 已经到底啦 ·
        </div>
      </div>
    </van-pull-refresh>

    <van-back-top :bottom="84" :right="16" />
    <TabBar />
  </div>
</template>

<script setup>
import { ref, computed, nextTick, onMounted, onUnmounted, onActivated, onDeactivated, watch } from 'vue'
import { useRouter } from 'vue-router'
import { categoryApi, brandApi, productApi, subjectApi } from '@/api'
import { useAppStore } from '@/stores'
import TabBar from '@/components/common/TabBar.vue'

defineOptions({ name: 'Buy' })

const router = useRouter()
const appStore = useAppStore()

const defaultCover = 'https://fastly.jsdelivr.net/npm/@vant/assets/cat.jpeg'
const SCROLL_KEY = 'buyScrollTop'
const NAV_SCROLL_KEY = 'buyLevelOneNavScrollLeft'

let savedScrollTop = Number(sessionStorage.getItem(SCROLL_KEY) || 0)
let savedNavScrollLeft = Number(sessionStorage.getItem(NAV_SCROLL_KEY) || 0)
let listVersion = 0
let pageActive = true
let navRestoring = false
const navScrollRef = ref(null)

// 一级分类导航条横向滚动位置保存/恢复
const onNavScroll = () => {
  // 页面未激活或正在恢复位置时忽略滚动事件，避免被重置为 0 覆盖
  if (!pageActive || navRestoring) return
  savedNavScrollLeft = navScrollRef.value?.scrollLeft || 0
  sessionStorage.setItem(NAV_SCROLL_KEY, String(savedNavScrollLeft))
}
const restoreNavScroll = () => {
  const stored = sessionStorage.getItem(NAV_SCROLL_KEY)
  savedNavScrollLeft = stored !== null ? Number(stored) || 0 : savedNavScrollLeft
  const apply = () => {
    if (navScrollRef.value) {
      navScrollRef.value.scrollLeft = savedNavScrollLeft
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

const refreshing = ref(false)
const currentSubject = ref(null)
const levelOneCategories = ref([])
const levelTwoCategories = ref([])
const brands = ref([])
const productList = ref([])
const loading = ref(false)
const finished = ref(false)

const activeCategoryId = ref(null) // null = 推荐
const activeBrandId = ref(null)
const activeTwoCategoryId = ref(null)
const currentPage = ref(1)
const pageSize = 20
// 推荐页刷新种子：每次下拉刷新/切换分类时重新生成，同一次浏览翻页内保持不变
const recommendSeed = ref(Math.floor(Math.random() * 1000000000) + 1)

// 按固定顺序显示前10个二级分类（只对商品随机，分类顺序保持固定）
const displayLevelTwo = computed(() => {
  return levelTwoCategories.value.slice(0, 10)
})

const formatPrice = (price) => {
  return Number(price || 0).toFixed(2)
}

// 获取当前专题
const fetchCurrentSubject = async () => {
  try {
    const data = await subjectApi.getCurrentSubject()
    currentSubject.value = data
  } catch (error) {
    console.error('获取当前专题失败', error)
  }
}

// 跳转专题页面
const goSubject = () => {
  if (currentSubject.value?.id) {
    router.push({ name: 'SubjectDetail', params: { id: currentSubject.value.id } })
  }
}

// 获取一级分类
const fetchLevelOne = async () => {
  try {
    const data = await categoryApi.listLevelOne()
    levelOneCategories.value = data || []
  } catch (error) {
    console.error('获取一级分类失败', error)
  }
}

// 获取二级分类
const fetchLevelTwo = async (oneId) => {
  try {
    const data = await categoryApi.listLevelTwo(oneId)
    levelTwoCategories.value = data || []
  } catch (error) {
    console.error('获取二级分类失败', error)
  }
}

// 获取品牌
const fetchBrands = async (oneId) => {
  try {
    const data = await brandApi.pageByCategoryId({
      categoryId: oneId,
      current: 1,
      size: 20
    })
    // 随机取5个品牌
    const allBrands = data?.records || data || []
    const shuffled = [...allBrands].sort(() => Math.random() - 0.5)
    brands.value = shuffled.slice(0, 5)
  } catch (error) {
    console.error('获取品牌失败', error)
  }
}

// 获取商品列表 - 调用 pms.product.page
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

    // 根据选中的分类或品牌筛选
    if (activeTwoCategoryId.value) {
      params.categoryId = activeTwoCategoryId.value
    } else if (activeCategoryId.value) {
      params.categoryId = activeCategoryId.value
    }
    if (activeBrandId.value) {
      params.brandId = activeBrandId.value
    }

    // 统一走推荐接口：结合用户偏好与刷新种子，一级分类/品牌筛选下每次刷新结果也会变化
    const data = await productApi.recommend({
      ...params,
      seed: recommendSeed.value
    })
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

// 重置商品列表
const resetList = () => {
  listVersion++
  loading.value = false
  finished.value = false
  currentPage.value = 1
  productList.value = []
  // 每次重置（下拉刷新/切换分类）都重新生成随机种子
  recommendSeed.value = Math.floor(Math.random() * 1000000000) + 1
}

// 下拉刷新：重新加载当前选中分类/推荐的数据
const onRefresh = async () => {
  refreshing.value = true
  try {
    resetList()
    savedScrollTop = 0
    sessionStorage.setItem(SCROLL_KEY, '0')
    window.scrollTo({ top: 0, behavior: 'auto' })
    await Promise.all([fetchLevelOne(), fetchCurrentSubject()])
    if (activeCategoryId.value) {
      await Promise.all([fetchLevelTwo(activeCategoryId.value), fetchBrands(activeCategoryId.value)])
    }
    await fetchProducts()
  } catch (error) {
    console.error('刷新失败', error)
  } finally {
    refreshing.value = false
  }
}

// 滚动事件处理
const handleScroll = () => {
  if (!pageActive) return
  const scrollTop = window.scrollY || document.documentElement.scrollTop
  savedScrollTop = scrollTop

  if (loading.value || finished.value) return

  const windowHeight = window.innerHeight
  const documentHeight = document.documentElement.scrollHeight

  // 当距离底部小于 200px 时触发加载
  if (scrollTop + windowHeight >= documentHeight - 200) {
    fetchProducts()
  }
}

// 保存/恢复滚动位置
const saveScrollPosition = () => {
  savedScrollTop = window.scrollY || document.documentElement.scrollTop
  sessionStorage.setItem(SCROLL_KEY, String(savedScrollTop))
}

const restoreScrollPosition = () => {
  const top = Number(sessionStorage.getItem(SCROLL_KEY) ?? savedScrollTop) || 0
  nextTick(() => {
    requestAnimationFrame(() => {
      window.scrollTo({ top, behavior: 'auto' })
    })
  })
}

// 点击推荐
const onRecommendClick = async () => {
  activeCategoryId.value = null
  activeBrandId.value = null
  activeTwoCategoryId.value = null
  resetList()
  levelTwoCategories.value = []
  brands.value = []
  await fetchProducts()
}

// 点击一级分类
const onCategoryClick = async (id) => {
  activeCategoryId.value = id
  activeBrandId.value = null
  activeTwoCategoryId.value = null
  resetList()

  await fetchLevelTwo(id)
  await fetchBrands(id)
  await fetchProducts()
}

// 点击二级分类 - 跳转三级分类页面
const onLevelTwoClick = async (id, name) => {
  router.push({
    name: 'CategoryDetail',
    params: { twoId: id },
    query: { name }
  })
}

// 点击品牌跳转到品牌详情页
const onBrandClick = (id, name) => {
  router.push(`/brand/${id}`)
}

const goSearch = () => {
  router.push('/search')
}

const goScan = () => {
  router.push('/search/scan')
}

const goProduct = (id) => {
  router.push(`/product/${id}`)
}

const goFlashSale = () => {
  router.push({ name: 'FlashSale' })
}

// 保存分类状态到localStorage
const saveCategoryState = () => {
  if (activeCategoryId.value) {
    localStorage.setItem('buyActiveCategoryId', activeCategoryId.value)
  } else {
    localStorage.removeItem('buyActiveCategoryId')
  }
}

// 恢复分类状态
const restoreCategoryState = () => {
  const savedCategoryId = localStorage.getItem('buyActiveCategoryId')
  if (savedCategoryId) {
    activeCategoryId.value = parseInt(savedCategoryId)
  }
}

// 监听状态变化，自动保存
watch(activeCategoryId, () => {
  saveCategoryState()
})

// 再次点击底部“购买”Tab 时刷新当前页面
watch(() => appStore.tabRefreshTrigger, (newVal, oldVal) => {
  if (newVal !== oldVal && newVal > 0 && appStore.tabRefreshName === 'Buy' && !refreshing.value) {
    onRefresh()
  }
})

onMounted(async () => {
  await fetchLevelOne()
  await fetchCurrentSubject()
  // 恢复之前的状态
  restoreCategoryState()
  // 根据状态加载对应数据
  if (activeCategoryId.value) {
    await onCategoryClick(activeCategoryId.value)
  } else {
    await onRecommendClick()
  }
  // 添加滚动监听
  window.addEventListener('scroll', handleScroll)
  // 数据渲染完成后恢复上次的滚动位置
  restoreScrollPosition()
  restoreNavScroll()
})

onActivated(() => {
  pageActive = true
  window.addEventListener('scroll', handleScroll)
  restoreScrollPosition()
  restoreNavScroll()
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
.buy-page {
  min-height: 100vh;
  background: var(--bg);
  padding-bottom: 78px;
}

.page-refresh {
  min-height: calc(100vh - 110px);
}

/* 顶部固定区域 */
.sticky-header {
  position: sticky;
  top: 0;
  z-index: 100;
  background: rgba(255, 255, 255, 0.88);
  backdrop-filter: saturate(180%) blur(18px);
  -webkit-backdrop-filter: saturate(180%) blur(18px);
  padding: 10px 14px 8px;
  box-shadow: 0 4px 20px rgba(23, 24, 40, 0.04);
}

.search-bar {
  display: flex;
  align-items: center;
  gap: 10px;
}

.search-pill {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 8px;
  height: 40px;
  padding: 0 14px;
  background: #f2f3f8;
  border-radius: 20px;
  color: var(--ink-3);
  font-size: 14px;
  transition: background 0.2s ease;
}

.search-pill:active {
  background: #e9ebf2;
}

.search-icon {
  font-size: 17px;
  color: var(--ink-3);
}

.scan-btn {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  background: var(--brand-gradient);
  color: #fff;
  font-size: 19px;
  border-radius: 14px;
  box-shadow: 0 6px 14px rgba(255, 77, 79, 0.25);
  transition: transform 0.15s ease;
}

.scan-btn:active {
  transform: scale(0.94);
}

.recognize-icon {
  width: 21px;
  height: 21px;
}

/* 一级分类导航 */
.level-one-nav {
  margin-top: 8px;
  padding-bottom: 2px;
}

.nav-scroll {
  display: flex;
  gap: 8px;
  overflow-x: auto;
  scrollbar-width: none;
  -ms-overflow-style: none;
  padding: 2px;
}

.nav-scroll::-webkit-scrollbar {
  display: none;
}

.level-one-nav .nav-item {
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 7px 14px;
  font-size: 14px;
  font-weight: 500;
  color: var(--ink-2);
  background: #f4f5f9;
  border-radius: 18px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.level-one-nav .nav-item.active {
  color: #fff;
  font-weight: 700;
  background: var(--brand-gradient);
  box-shadow: 0 4px 12px rgba(255, 77, 79, 0.26);
}

.level-one-nav .nav-item.flash-sale-item {
  color: #ff3b5c;
  font-weight: 700;
  background: linear-gradient(135deg, #fff0ec 0%, #ffe9ef 100%);
}

/* 专题横幅 */
.subject-banner {
  position: relative;
  height: 158px;
  margin: 12px 14px 0;
  border-radius: var(--radius-lg);
  overflow: hidden;
  cursor: pointer;
  box-shadow: var(--shadow-card);
  background: #e9ebf2;
}

.subject-banner img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.subject-banner:hover img {
  transform: scale(1.03);
}

.subject-info {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  padding: 16px;
  background: linear-gradient(180deg, rgba(0, 0, 0, 0) 25%, rgba(10, 10, 20, 0.68) 100%);
  color: #fff;
}

.subject-title {
  font-size: 19px;
  font-weight: 700;
  letter-spacing: 0.3px;
  margin-bottom: 4px;
}

.subject-desc {
  max-width: calc(100% - 86px);
  font-size: 12px;
  opacity: 0.86;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.subject-btn {
  position: absolute;
  right: 14px;
  bottom: 14px;
  display: inline-flex;
  align-items: center;
  gap: 2px;
  padding: 5px 10px;
  font-size: 11px;
  font-weight: 600;
  background: rgba(255, 255, 255, 0.22);
  border: 1px solid rgba(255, 255, 255, 0.35);
  backdrop-filter: blur(8px);
  border-radius: 12px;
}

/* 二级分类和品牌网格 */
.category-brand-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 12px 4px;
  margin: 12px 14px 0;
  padding: 14px 8px;
  background: var(--surface);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
}

.grid-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 2px;
  cursor: pointer;
  transition: transform 0.15s ease;
}

.grid-item:active {
  transform: scale(0.94);
}

.grid-item .item-icon {
  width: 42px;
  height: 42px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(145deg, #fff3ee 0%, #ffeef3 100%);
  color: var(--brand);
  border-radius: 14px;
}

.grid-item .item-icon img {
  width: 34px;
  height: 34px;
  object-fit: contain;
  border-radius: 8px;
}

.grid-item .item-name {
  font-size: 12px;
  color: var(--ink-2);
  text-align: center;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 100%;
}

/* 商品区域 */
.product-section {
  padding: 16px 0 8px;
  min-height: calc(100vh - 260px);
}

.section-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  padding: 0 16px 12px;
}

.section-title {
  font-size: 18px;
  font-weight: 800;
  color: var(--ink-1);
  letter-spacing: 0.2px;
  line-height: 1.2;
}

.section-title::after {
  content: '';
  display: block;
  width: 22px;
  height: 4px;
  margin-top: 5px;
  border-radius: 2px;
  background: var(--brand-gradient);
}

.section-subtitle {
  margin-top: 5px;
  font-size: 12px;
  color: var(--ink-3);
}

.section-more {
  padding: 4px 10px;
  font-size: 11px;
  color: var(--brand);
  background: var(--brand-soft);
  border-radius: 10px;
  font-weight: 600;
}

.product-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
  padding: 0 12px;
}

.product-item {
  background: var(--surface);
  border-radius: var(--radius-md);
  overflow: hidden;
  cursor: pointer;
  box-shadow: var(--shadow-card);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.product-item:active {
  transform: scale(0.975);
}

.product-cover {
  position: relative;
  width: 100%;
  aspect-ratio: 1 / 1;
  background: #f1f2f6;
  overflow: hidden;
}

.product-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.4s ease;
}

.product-item:hover .product-cover img {
  transform: scale(1.04);
}

.product-badge {
  position: absolute;
  top: 8px;
  left: 8px;
  padding: 2px 8px;
  background: linear-gradient(135deg, #ff7a45 0%, #ff3b5c 100%);
  color: #fff;
  font-size: 10px;
  font-weight: 600;
  border-radius: 8px;
}

.product-body {
  padding: 10px 11px 12px;
}

.product-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-1);
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 2.8em;
}

.product-subtitle {
  margin-top: 4px;
  font-size: 11px;
  color: var(--ink-3);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.product-footer {
  display: flex;
  align-items: baseline;
  gap: 6px;
  margin-top: 8px;
}

.product-price {
  font-size: 18px;
  font-weight: 800;
  color: var(--brand);
  font-family: var(--font-num);
  font-variant-numeric: tabular-nums;
  line-height: 1;
}

.product-price small {
  font-size: 12px;
  font-weight: 600;
  margin-right: 1px;
}

.product-original {
  font-size: 11px;
  color: var(--ink-4);
  text-decoration: line-through;
}

.load-more {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 20px 16px;
  color: var(--ink-4);
  font-size: 12px;
}

.load-more.finished {
  letter-spacing: 1px;
}
</style>
