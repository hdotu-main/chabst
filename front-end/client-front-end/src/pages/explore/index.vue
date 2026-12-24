<template>
  <div class="explore-page">
    <!-- 固定导航区域 -->
    <div class="sticky-header">
      <!-- 搜索栏 -->
      <div class="search-bar">
        <div class="search-pill" @click="goSearch">
          <van-icon name="search" class="search-icon" />
          <span>搜索攻略、商品</span>
        </div>
        <!-- 发布按钮 -->
        <div class="add-btn" @click.stop="goToCreate">
          <van-icon name="plus" />
        </div>
      </div>

      <!-- 分类导航 -->
      <div class="category-nav" ref="categoryNavRef" @scroll.passive="onCategoryNavScroll">
        <!-- 关注分类 -->
        <div
          class="nav-item"
          :class="{ active: activeTab === 'follow' }"
          @click="onFollowClick"
        >
          关注
        </div>
        <!-- 推荐选项 -->
        <div
          class="nav-item"
          :class="{ active: activeTab === 'recommend' }"
          @click="onRecommendClick"
        >
          推荐
        </div>
        <!-- 一级分类 -->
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

    <!-- 攻略列表 -->
    <van-pull-refresh v-model="refreshing" @refresh="onRefresh" class="page-refresh">
      <div class="strategy-section">
        <!-- 关注模式：每行一个 -->
        <div v-if="activeTab === 'follow'" class="strategy-list-single">
          <div
            v-for="item in strategyList"
            :key="item.id"
            class="strategy-item-single"
            @click="goToDetail(item.id)"
          >
            <img :src="item.cover || defaultCover" />
            <div class="strategy-info">
              <div class="strategy-title">{{ item.title }}</div>
              <div class="strategy-meta">
                <img :src="item.memberAvatar || defaultAvatar" class="user-avatar" @click.stop="goToUser(item.memberId)" />
                <span class="user-name" @click.stop="goToUser(item.memberId)">{{ item.memberName }}</span>
                <span class="like-count">
                  <van-icon name="good-job-o" />
                  {{ item.likeCount || 0 }}
                </span>
              </div>
            </div>
          </div>
        </div>

        <!-- 其他模式：每行两个 -->
        <div v-else class="strategy-grid">
          <div
            v-for="item in strategyList"
            :key="item.id"
            class="strategy-item"
            @click="goToDetail(item.id)"
          >
            <img :src="item.cover || defaultCover" />
            <div class="strategy-title">{{ item.title }}</div>
            <div class="strategy-meta">
              <img :src="item.memberAvatar || defaultAvatar" class="user-avatar" @click.stop="goToUser(item.memberId)" />
              <span class="user-name" @click.stop="goToUser(item.memberId)">{{ item.memberName }}</span>
              <span class="like-count">
                <van-icon name="good-job-o" />
                {{ item.likeCount || 0 }}
              </span>
            </div>
          </div>
        </div>

        <!-- 加载状态 -->
        <div v-if="loading && !refreshing" class="load-more">
          <van-loading size="20px">加载中...</van-loading>
        </div>
        <div v-else-if="!refreshing && finished && strategyList.length" class="load-more finished">
          · 已经到底啦 ·
        </div>
        <van-empty
          v-if="!loading && !refreshing && finished && !strategyList.length"
          description="暂无相关攻略"
        />
      </div>
    </van-pull-refresh>

    <van-back-top :bottom="84" :right="16" />
    <TabBar />
  </div>
</template>

<script setup>
import { ref, nextTick, onMounted, onUnmounted, onActivated, onDeactivated, watch } from 'vue'
import { useRouter } from 'vue-router'
import { categoryApi, strategyApi, memberApi } from '@/api'
import { useAppStore } from '@/stores'
import TabBar from '@/components/common/TabBar.vue'

defineOptions({ name: 'Explore' })

const router = useRouter()
const appStore = useAppStore()

const defaultCover = 'https://fastly.jsdelivr.net/npm/@vant/assets/cat.jpeg'
const defaultAvatar = 'https://fastly.jsdelivr.net/npm/@vant/assets/user-inactive.png'
const SCROLL_KEY = 'exploreScrollTop'
const NAV_SCROLL_KEY = 'exploreCategoryNavScrollLeft'

let savedScrollTop = Number(sessionStorage.getItem(SCROLL_KEY) || 0)
let savedNavScrollLeft = Number(sessionStorage.getItem(NAV_SCROLL_KEY) || 0)
let listVersion = 0
let pageActive = true
let navRestoring = false
const categoryNavRef = ref(null)

// 分类导航条横向滚动位置保存/恢复
const onCategoryNavScroll = () => {
  if (!pageActive || navRestoring) return
  savedNavScrollLeft = categoryNavRef.value?.scrollLeft || 0
  sessionStorage.setItem(NAV_SCROLL_KEY, String(savedNavScrollLeft))
}
const restoreCategoryNavScroll = () => {
  const stored = sessionStorage.getItem(NAV_SCROLL_KEY)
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

const refreshing = ref(false)

// 分类数据
const levelOneCategories = ref([])

// 攻略列表
const strategyList = ref([])
const loading = ref(false)
const finished = ref(false)

// 当前激活的选项
const activeTab = ref('recommend') // 'follow' | 'recommend' | categoryId
const activeCategoryId = ref(null)

// 分页数据
const currentPage = ref(1)
const lastStrategyId = ref(null)

// 获取一级分类
const fetchLevelOne = async () => {
  try {
    const data = await categoryApi.listLevelOne()
    levelOneCategories.value = data || []
  } catch (error) {
    console.error('获取一级分类失败', error)
  }
}

// 获取推荐攻略
const fetchRecommend = async () => {
  if (loading.value || finished.value) return

  const version = listVersion
  loading.value = true
  try {
    const data = await strategyApi.rollPageRecommend(lastStrategyId.value)
    if (version !== listVersion) return
    if (data && data.length > 0) {
      strategyList.value.push(...data)
      lastStrategyId.value = data[data.length - 1].id
      if (data.length < 10) {
        finished.value = true
      }
    } else {
      finished.value = true
    }
  } catch (error) {
    if (version !== listVersion) return
    console.error('获取推荐攻略失败', error)
    finished.value = true
  } finally {
    if (version === listVersion) {
      loading.value = false
    }
  }
}

// 获取关注攻略
const fetchFollow = async () => {
  if (loading.value || finished.value) return

  const version = listVersion
  loading.value = true
  try {
    const data = await strategyApi.pageFollow(currentPage.value)
    if (version !== listVersion) return
    if (data && data.length > 0) {
      strategyList.value.push(...data)
      currentPage.value++
      if (data.length < 10) {
        finished.value = true
      }
    } else {
      finished.value = true
    }
  } catch (error) {
    if (version !== listVersion) return
    console.error('获取关注攻略失败', error)
    finished.value = true
  } finally {
    if (version === listVersion) {
      loading.value = false
    }
  }
}

// 根据分类获取攻略
const fetchByCategory = async () => {
  if (loading.value || finished.value || !activeCategoryId.value) return

  const version = listVersion
  loading.value = true
  try {
    const data = await strategyApi.rollPageByCategoryId(activeCategoryId.value, lastStrategyId.value)
    if (version !== listVersion) return
    if (data && data.length > 0) {
      strategyList.value.push(...data)
      lastStrategyId.value = data[data.length - 1].id
      if (data.length < 10) {
        finished.value = true
      }
    } else {
      finished.value = true
    }
  } catch (error) {
    if (version !== listVersion) return
    console.error('获取分类攻略失败', error)
    finished.value = true
  } finally {
    if (version === listVersion) {
      loading.value = false
    }
  }
}

// 重置列表
const resetList = () => {
  listVersion++
  loading.value = false
  strategyList.value = []
  currentPage.value = 1
  lastStrategyId.value = null
  finished.value = false
}

// 加载当前激活的列表
const fetchCurrentList = async () => {
  if (activeTab.value === 'follow') {
    await fetchFollow()
  } else if (activeTab.value === 'recommend') {
    await fetchRecommend()
  } else if (activeTab.value === 'category' && activeCategoryId.value) {
    await fetchByCategory()
  } else {
    await fetchRecommend()
  }
}

// 下拉刷新：重新加载当前分类/推荐数据
const onRefresh = async () => {
  refreshing.value = true
  try {
    resetList()
    savedScrollTop = 0
    sessionStorage.setItem(SCROLL_KEY, '0')
    window.scrollTo({ top: 0, behavior: 'auto' })
    await fetchLevelOne()
    await fetchCurrentList()
    strategyApi.initReceiver().catch(err => console.error('初始化收件箱失败', err))
  } catch (error) {
    console.error('刷新失败', error)
  } finally {
    refreshing.value = false
  }
}

// 点击关注
const onFollowClick = async () => {
  activeTab.value = 'follow'
  activeCategoryId.value = null
  resetList()
  await fetchFollow()
}

// 点击推荐
const onRecommendClick = async () => {
  activeTab.value = 'recommend'
  activeCategoryId.value = null
  resetList()
  await fetchRecommend()
}

// 点击分类
const onCategoryClick = async (id) => {
  activeTab.value = 'category'
  activeCategoryId.value = id
  resetList()
  await fetchByCategory()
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

// 滚动加载
const handleScroll = () => {
  if (!pageActive) return
  const scrollTop = window.scrollY || document.documentElement.scrollTop
  savedScrollTop = scrollTop

  if (loading.value || finished.value) return

  const windowHeight = window.innerHeight
  const documentHeight = document.documentElement.scrollHeight

  if (scrollTop + windowHeight >= documentHeight - 200) {
    if (activeTab.value === 'follow') {
      fetchFollow()
    } else if (activeTab.value === 'recommend') {
      fetchRecommend()
    } else if (activeTab.value === 'category') {
      fetchByCategory()
    }
  }
}

// 跳转搜索
const goSearch = () => {
  router.push('/search?type=strategy')
}

// 跳转详情
const goToDetail = (id) => {
  router.push(`/strategy/${id}`)
}

// 跳转到用户详情页
const goToUser = async (userId) => {
  if (!userId) return
  try {
    const userInfo = await memberApi.getById(userId)
    sessionStorage.setItem('userDetailInfo', JSON.stringify(userInfo))
  } catch (error) {
    console.error('获取用户信息失败', error)
  }
  router.push({ name: 'UserDetail', query: { userId } })
}

// 跳转创建攻略页面
const goToCreate = () => {
  router.push('/strategy/create')
}

// 保存分类状态到localStorage
const saveTabState = () => {
  localStorage.setItem('exploreActiveTab', activeTab.value)
  if (activeCategoryId.value) {
    localStorage.setItem('exploreActiveCategoryId', activeCategoryId.value)
  } else {
    localStorage.removeItem('exploreActiveCategoryId')
  }
}

// 恢复分类状态
const restoreTabState = () => {
  const savedTab = localStorage.getItem('exploreActiveTab')
  const savedCategoryId = localStorage.getItem('exploreActiveCategoryId')
  if (savedTab) {
    activeTab.value = savedTab
  }
  if (savedCategoryId) {
    activeCategoryId.value = parseInt(savedCategoryId)
  }
}

// 监听状态变化，自动保存
watch([activeTab, activeCategoryId], () => {
  saveTabState()
})

// 再次点击底部“探索”Tab 时刷新当前页面
watch(() => appStore.tabRefreshTrigger, (newVal, oldVal) => {
  if (newVal !== oldVal && newVal > 0 && appStore.tabRefreshName === 'Explore' && !refreshing.value) {
    onRefresh()
  }
})

onMounted(async () => {
  await fetchLevelOne()
  // 恢复之前的状态
  restoreTabState()
  // 根据状态加载对应数据
  await fetchCurrentList()
  // 初始化收件箱
  strategyApi.initReceiver().catch(err => console.error('初始化收件箱失败', err))
  window.addEventListener('scroll', handleScroll)
  // 数据渲染完成后恢复上次的滚动位置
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
.explore-page {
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

.add-btn {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  background: var(--brand-gradient);
  color: #fff;
  font-size: 21px;
  border-radius: 14px;
  cursor: pointer;
  box-shadow: 0 6px 14px rgba(255, 77, 79, 0.25);
  transition: transform 0.15s ease;
}

.add-btn:active {
  transform: scale(0.94);
}

/* 分类导航 */
.category-nav {
  display: flex;
  gap: 8px;
  margin-top: 8px;
  padding: 2px;
  overflow-x: auto;
  scrollbar-width: none;
  -ms-overflow-style: none;
}

.category-nav::-webkit-scrollbar {
  display: none;
}

.category-nav .nav-item {
  flex-shrink: 0;
  padding: 7px 14px;
  font-size: 14px;
  font-weight: 500;
  color: var(--ink-2);
  background: #f4f5f9;
  border-radius: 18px;
  cursor: pointer;
  transition: all 0.2s ease;
  white-space: nowrap;
}

.category-nav .nav-item.active {
  color: #fff;
  font-weight: 700;
  background: var(--brand-gradient);
  box-shadow: 0 4px 12px rgba(255, 77, 79, 0.26);
}

/* 攻略列表区 */
.strategy-section {
  padding: 12px 0 8px;
  min-height: calc(100vh - 150px);
}

/* 关注模式：每行一个 */
.strategy-list-single {
  padding: 0 12px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.strategy-item-single {
  background: var(--surface);
  border-radius: var(--radius-lg);
  overflow: hidden;
  cursor: pointer;
  box-shadow: var(--shadow-card);
  transition: transform 0.2s ease;
}

.strategy-item-single:active {
  transform: scale(0.985);
}

.strategy-item-single img {
  width: 100%;
  aspect-ratio: 4 / 3;
  object-fit: cover;
  display: block;
  background: #f1f2f6;
  transition: transform 0.5s ease;
}

.strategy-item-single:hover img {
  transform: scale(1.03);
}

.strategy-item-single .strategy-info {
  padding: 12px 14px 14px;
}

.strategy-item-single .strategy-title {
  font-size: 16px;
  font-weight: 700;
  color: var(--ink-1);
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  line-height: 1.45;
  margin-bottom: 10px;
}

.strategy-item-single .strategy-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: var(--ink-3);
}

.strategy-item-single .user-avatar {
  width: 22px;
  height: 22px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
  border: 1px solid #fff;
  box-shadow: 0 1px 4px rgba(23, 24, 40, 0.12);
}

.strategy-item-single .user-name {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--ink-2);
  font-weight: 500;
}

.strategy-item-single .like-count {
  display: flex;
  align-items: center;
  gap: 3px;
  flex-shrink: 0;
  margin-left: auto;
  padding: 3px 8px;
  background: #f5f6fa;
  border-radius: 10px;
  color: var(--ink-2);
}

/* 其他模式：每行两个 */
.strategy-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
  padding: 0 12px;
}

.strategy-item {
  background: var(--surface);
  border-radius: var(--radius-md);
  overflow: hidden;
  cursor: pointer;
  box-shadow: var(--shadow-card);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.strategy-item:active {
  transform: scale(0.975);
}

.strategy-item > img {
  width: 100%;
  aspect-ratio: 3 / 4;
  object-fit: cover;
  background: #f1f2f6;
  transition: transform 0.4s ease;
}

.strategy-item:hover > img {
  transform: scale(1.04);
}

.strategy-item .strategy-title {
  padding: 10px 11px 0;
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-1);
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  line-height: 1.4;
  min-height: 2.8em;
}

.strategy-item .strategy-meta {
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 8px 11px 11px;
  font-size: 11px;
  color: var(--ink-3);
}

.strategy-item .user-avatar {
  width: 18px;
  height: 18px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
}

.strategy-item .user-name {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--ink-2);
}

.user-avatar {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  object-fit: cover;
  cursor: pointer;
}

.user-name {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  cursor: pointer;
  color: var(--ink-2);
}

.user-name:active {
  opacity: 0.7;
}

.like-count {
  display: flex;
  align-items: center;
  gap: 3px;
  flex-shrink: 0;
  color: var(--ink-3);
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
