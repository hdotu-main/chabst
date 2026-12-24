<template>
  <div class="favorite-page">
    <NavBar :left-arrow="true" @click-left="appBack()" title="我的收藏" />

    <!-- 类型切换 -->
    <div class="type-tabs">
      <div
        class="tab-item"
        :class="{ active: activeType === 'product' }"
        @click="switchType('product')"
      >
        商品收藏
      </div>
      <div
        class="tab-item"
        :class="{ active: activeType === 'strategy' }"
        @click="switchType('strategy')"
      >
        攻略收藏
      </div>
    </div>

    <!-- 加载中 -->
    <div v-if="loading && strategyList.length === 0 && productList.length === 0" class="loading">
      <van-loading size="24px">加载中...</van-loading>
    </div>

    <!-- 攻略收藏列表 -->
    <div v-else-if="activeType === 'strategy'" class="content">
      <van-list
        v-model:loading="loadingMore"
        :finished="finished"
        :finished-text="strategyList.length ? '没有更多了' : ''"
        @load="onLoad"
      >
        <div v-if="strategyList.length > 0" class="strategy-grid">
          <div
            v-for="item in strategyList"
            :key="item.id"
            class="strategy-item"
            @click="goToStrategyDetail(item)"
            @touchstart.native="handleTouchStart(item, 'strategy')"
            @touchend.native="handleTouchEnd"
            @touchmove.native="handleTouchMove"
          >
            <div class="strategy-cover">
              <img :src="item.cover" :alt="item.title" />
              <div class="strategy-like">
                <van-icon name="good-job-o" />
                <span>{{ formatCount(item.likeCount) }}</span>
              </div>
            </div>
            <div class="strategy-info">
              <h3 class="strategy-title">{{ item.title }}</h3>
              <div class="strategy-author">
                <img :src="item.memberAvatar" class="author-avatar" @click.stop="goToUser(item.memberId)" />
                <span class="author-name" @click.stop="goToUser(item.memberId)">{{ item.memberName }}</span>
              </div>
            </div>
          </div>
        </div>
        <van-empty v-else description="暂无收藏的攻略" />
      </van-list>
    </div>

    <!-- 商品收藏列表 -->
    <div v-else-if="activeType === 'product'" class="content">
      <van-list
        v-model:loading="loadingMore"
        :finished="finished"
        :finished-text="productList.length ? '没有更多了' : ''"
        @load="onLoad"
      >
        <div v-if="productList.length > 0" class="product-grid">
          <div
            v-for="item in productList"
            :key="item.id"
            class="product-item"
            @click="goToProductDetail(item)"
            @touchstart.native="handleTouchStart(item, 'product')"
            @touchend.native="handleTouchEnd"
            @touchmove.native="handleTouchMove"
          >
            <img :src="item.cover || defaultCover" :alt="item.name" />
            <div class="product-name">{{ item.name }}</div>
            <div class="product-price">¥{{ formatPrice(item.price) }}</div>
          </div>
        </div>
        <van-empty v-else description="暂无收藏的商品" />
      </van-list>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showConfirmDialog } from 'vant'
import { strategyApi, favoriteStrategyApi, favoriteProductApi, productApi, memberApi } from '@/api'
import NavBar from '@/components/common/NavBar.vue'
import { appBack } from '@/utils/navigation'

const router = useRouter()

const defaultCover = 'https://fastly.jsdelivr.net/npm/@vant/assets/cat.jpeg'

const activeType = ref('product') // strategy | product
const strategyList = ref([])
const productList = ref([])
const loading = ref(true)
const loadingMore = ref(false)
const finished = ref(false)

// 攻略分页
const lastTime = ref(null)

// 商品分页
const currentPage = ref(1)
const pageSize = 20
const productTotal = ref(0)

// 长按相关
let longPressTimer = null
let isLongPress = false
let hasMoved = false
const LONG_PRESS_DURATION = 500 // 长按时间阈值（毫秒）

// 格式化数量显示
const formatCount = (count) => {
  if (!count) return 0
  if (count >= 10000) {
    return (count / 10000).toFixed(1) + 'w'
  }
  return count
}

// 格式化价格
const formatPrice = (price) => {
  return price ? price.toFixed(2) : '0.00'
}

// 切换类型
const switchType = (type) => {
  if (activeType.value === type) return
  activeType.value = type
  resetAndFetch()
}

// 重置并获取数据
const resetAndFetch = () => {
  lastTime.value = null
  currentPage.value = 1
  finished.value = false
  loading.value = true
  loadingMore.value = false
  if (activeType.value === 'strategy') {
    strategyList.value = []
  } else {
    productList.value = []
  }
  fetchData()
}

// 加载更多
const onLoad = async () => {
  await fetchData()
}

// 获取数据
const fetchData = async () => {
  if (loadingMore.value || finished.value) return

  loadingMore.value = true
  try {
    if (activeType.value === 'strategy') {
      await fetchStrategyList()
    } else {
      await fetchProductList()
    }
  } catch (error) {
    console.error('获取收藏列表失败', error)
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

// 获取攻略收藏列表
const fetchStrategyList = async () => {
  try {
    const data = await strategyApi.rollPageFavorite(lastTime.value)
    if (data && data.length > 0) {
      strategyList.value.push(...data)
      // 获取最后一条的收藏时间用于下次分页
      lastTime.value = data[data.length - 1].favoriteTime
      if (data.length < 10) {
        finished.value = true
      }
    } else {
      finished.value = true
    }
  } catch (error) {
    console.error('获取攻略收藏失败', error)
    finished.value = true
  }
}

// 获取商品收藏列表
const fetchProductList = async () => {
  try {
    const data = await productApi.pageFavorite(currentPage.value)
    if (data && data.length > 0) {
      productList.value.push(...data)
      currentPage.value++
      if (data.length < pageSize) {
        finished.value = true
      }
    } else {
      finished.value = true
    }
  } catch (error) {
    console.error('获取商品收藏失败', error)
    finished.value = true
  }
}

// 长按开始
const handleTouchStart = (item, type) => {
  isLongPress = false
  hasMoved = false
  longPressTimer = setTimeout(() => {
    if (!hasMoved) {
      isLongPress = true
      showCancelConfirm(item, type)
    }
  }, LONG_PRESS_DURATION)
}

// 长按结束
const handleTouchEnd = () => {
  if (longPressTimer) {
    clearTimeout(longPressTimer)
    longPressTimer = null
  }
}

// 触摸移动（取消长按）
const handleTouchMove = () => {
  hasMoved = true
  if (longPressTimer) {
    clearTimeout(longPressTimer)
    longPressTimer = null
  }
}

// 显示取消收藏确认框
const showCancelConfirm = async (item, type) => {
  try {
    await showConfirmDialog({
      title: '取消收藏',
      message: `确定要取消收藏${type === 'strategy' ? '这篇攻略' : '这个商品'}吗？`
    })
    await cancelFavorite(item, type)
  } catch {
    // 用户点击了取消
  }
}

// 取消收藏
const cancelFavorite = async (item, type) => {
  try {
    if (type === 'strategy') {
      await favoriteStrategyApi.favorite(item.id)
      // 从列表中移除
      const index = strategyList.value.findIndex(s => s.id === item.id)
      if (index > -1) {
        strategyList.value.splice(index, 1)
      }
    } else {
      await favoriteProductApi.toggle(item.id)
      // 从列表中移除
      const index = productList.value.findIndex(p => p.id === item.id)
      if (index > -1) {
        productList.value.splice(index, 1)
      }
    }
    showToast({ type: 'success', message: '已取消收藏' })
  } catch (error) {
    console.error('取消收藏失败', error)
    showToast({ type: 'fail', message: '取消收藏失败，请重试' })
  }
}

// 跳转到攻略详情
const goToStrategyDetail = (strategy) => {
  if (isLongPress) {
    isLongPress = false
    return
  }
  router.push({
    name: 'StrategyDetail',
    params: { id: strategy.id }
  })
}

// 跳转到商品详情
const goToProductDetail = (product) => {
  if (isLongPress) {
    isLongPress = false
    return
  }
  router.push({
    name: 'ProductDetail',
    params: { id: product.id }
  })
}

// 跳转到用户详情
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

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
.favorite-page {
  min-height: 100vh;
  background: var(--bg);
  padding-bottom: 50px;
}

.type-tabs {
  display: flex;
  background: #fff;
  border-bottom: 1px solid #eee;
}

.tab-item {
  flex: 1;
  text-align: center;
  padding: 14px 0;
  font-size: 15px;
  color: #666;
  position: relative;
  cursor: pointer;
}

.tab-item.active {
  color: var(--brand);
  font-weight: 500;
}

.tab-item.active::after {
  content: '';
  position: absolute;
  bottom: 0;
  left: 50%;
  transform: translateX(-50%);
  width: 30px;
  height: 3px;
  background: var(--brand);
  border-radius: 2px;
}

.loading {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 40px;
}

.content {
  padding: 12px;
}

/* 攻略列表样式 */
.strategy-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
}

.strategy-item {
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
  cursor: pointer;
  user-select: none;
}

.strategy-cover {
  position: relative;
  aspect-ratio: 1;
  overflow: hidden;
}

.strategy-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.strategy-like {
  position: absolute;
  bottom: 8px;
  right: 8px;
  display: flex;
  align-items: center;
  gap: 2px;
  background: rgba(0, 0, 0, 0.5);
  color: #fff;
  padding: 4px 8px;
  border-radius: 12px;
  font-size: 12px;
}

.strategy-info {
  padding: 12px;
}

.strategy-title {
  font-size: 14px;
  font-weight: 500;
  color: #333;
  margin: 0 0 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  line-height: 1.4;
  min-height: 2.8em;
}

.strategy-author {
  display: flex;
  align-items: center;
  gap: 6px;
}

.author-avatar {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  object-fit: cover;
  cursor: pointer;
}

.author-name {
  font-size: 12px;
  color: #999;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 100px;
  cursor: pointer;
}

/* 商品列表样式 */
.product-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
}

.product-item {
  background: #fff;
  border-radius: 8px;
  overflow: hidden;
  cursor: pointer;
  user-select: none;
}

.product-item img {
  width: 100%;
  aspect-ratio: 1;
  object-fit: cover;
}

.product-name {
  padding: 8px 12px 4px;
  font-size: 13px;
  color: #333;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  line-height: 1.4;
  min-height: 2.8em;
}

.product-price {
  padding: 4px 12px 12px;
  font-size: 16px;
  font-weight: 500;
  color: #ff6b00;
}

.favorite-page { padding-bottom: 24px; }
.type-tabs { position: sticky; top: 0; z-index: 50; display: flex; gap: 8px; padding: 10px 12px; background: rgba(255,255,255,.88); backdrop-filter: saturate(180%) blur(18px); border-bottom: none; box-shadow: 0 4px 16px rgba(23,24,40,.04); }
.tab-item { padding: 8px 0; border-radius: 16px; font-size: 14px; font-weight: 500; color: var(--ink-2); transition: all .2s ease; }
.tab-item.active { color: #fff; background: var(--brand-gradient); box-shadow: 0 4px 12px rgba(255,77,79,.24); font-weight: 700; }
.tab-item.active::after { display: none; }
.strategy-grid, .product-grid { gap: 10px; }
.strategy-item, .product-item { background: var(--surface); border-radius: var(--radius-md); overflow: hidden; box-shadow: var(--shadow-card); }
.strategy-cover { aspect-ratio: 1; overflow: hidden; }
.strategy-cover img { width: 100%; height: 100%; object-fit: cover; }
.strategy-info { padding: 11px 12px; }
.strategy-title { font-weight: 600; color: var(--ink-1); }
.product-item img { width: 100%; aspect-ratio: 1; object-fit: cover; }
.product-item .product-name { padding: 10px 10px 0; font-size: 14px; font-weight: 600; color: var(--ink-1); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.product-item .product-price { padding: 6px 10px 12px; font-size: 17px; font-weight: 800; color: var(--brand); font-family: var(--font-num); }

</style>
