<template>
  <div class="history-page">
    <NavBar :left-arrow="true" @click-left="appBack()" title="浏览历史">
      <template #right>
        <span v-if="currentList.length > 0" class="clear-btn" @click="onClear">清空</span>
      </template>
    </NavBar>

    <!-- 类型切换 -->
    <div class="type-tabs">
      <div
        class="tab-item"
        :class="{ active: activeType === 'product' }"
        @click="switchType('product')"
      >
        商品历史
      </div>
      <div
        class="tab-item"
        :class="{ active: activeType === 'strategy' }"
        @click="switchType('strategy')"
      >
        攻略历史
      </div>
    </div>

    <!-- 加载中 -->
    <div v-if="loading && productList.length === 0 && strategyList.length === 0" class="loading">
      <van-loading size="24px">加载中...</van-loading>
    </div>

    <!-- 商品历史列表 -->
    <div v-else-if="activeType === 'product'" class="content">
      <van-list
        v-model:loading="loadingMore"
        :finished="finished"
        :finished-text="productList.length ? '没有更多了' : ''"
        @load="onLoad"
      >
        <div v-if="productList.length > 0" class="product-list">
          <div
            v-for="item in productList"
            :key="item.id"
            class="product-item"
            @click="goToProductDetail(item)"
          >
            <img :src="item.cover || defaultCover" :alt="item.name" />
            <div class="product-info">
              <div class="product-name">{{ item.name }}</div>
              <div class="product-price">¥{{ formatPrice(item.price) }}</div>
              <div class="view-time">{{ formatTime(item.viewTime) }}</div>
            </div>
          </div>
        </div>
        <van-empty v-else description="暂无浏览历史" />
      </van-list>
    </div>

    <!-- 攻略历史列表 -->
    <div v-else-if="activeType === 'strategy'" class="content">
      <van-list
        v-model:loading="loadingMore"
        :finished="finished"
        :finished-text="strategyList.length ? '没有更多了' : ''"
        @load="onLoad"
      >
        <div v-if="strategyList.length > 0" class="strategy-list">
          <div
            v-for="item in strategyList"
            :key="item.id"
            class="strategy-item"
            @click="goToStrategyDetail(item)"
          >
            <img :src="item.cover" :alt="item.title" class="strategy-cover" />
            <div class="strategy-info">
              <div class="strategy-title">{{ item.title }}</div>
              <div class="strategy-meta">
                <span class="view-time">{{ formatTime(item.viewTime) }}</span>
              </div>
            </div>
          </div>
        </div>
        <van-empty v-else description="暂无浏览历史" />
      </van-list>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showConfirmDialog, showToast } from 'vant'
import { strategyApi, productApi } from '@/api'
import NavBar from '@/components/common/NavBar.vue'
import { appBack } from '@/utils/navigation'

const router = useRouter()

const defaultCover = 'https://fastly.jsdelivr.net/npm/@vant/assets/cat.jpeg'

const activeType = ref('product') // product | strategy
const productList = ref([])
const strategyList = ref([])
const loading = ref(true)
const loadingMore = ref(false)
const finished = ref(false)

const currentList = computed(() => activeType.value === 'product' ? productList.value : strategyList.value)

// 商品分页
const lastViewTime = ref(null)

// 攻略分页
const lastTime = ref(null)

// 格式化价格
const formatPrice = (price) => {
  return price ? price.toFixed(2) : '0.00'
}

// 格式化时间
const formatTime = (time) => {
  if (!time) return ''
  const date = new Date(time)
  const now = new Date()
  const diff = now - date

  // 小于1小时
  if (diff < 60 * 60 * 1000) {
    const minutes = Math.floor(diff / (60 * 1000))
    return minutes < 1 ? '刚刚' : `${minutes}分钟前`
  }
  // 小于24小时
  if (diff < 24 * 60 * 60 * 1000) {
    const hours = Math.floor(diff / (60 * 60 * 1000))
    return `${hours}小时前`
  }
  // 小于7天
  if (diff < 7 * 24 * 60 * 60 * 1000) {
    const days = Math.floor(diff / (24 * 60 * 60 * 1000))
    return `${days}天前`
  }
  // 大于7天显示具体日期
  const month = (date.getMonth() + 1).toString().padStart(2, '0')
  const day = date.getDate().toString().padStart(2, '0')
  return `${month}-${day}`
}

// 切换类型
const switchType = (type) => {
  if (activeType.value === type) return
  activeType.value = type
  resetAndFetch()
}

// 重置并获取数据
const resetAndFetch = () => {
  lastViewTime.value = null
  lastTime.value = null
  finished.value = false
  loading.value = true
  loadingMore.value = false
  if (activeType.value === 'product') {
    productList.value = []
  } else {
    strategyList.value = []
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
    if (activeType.value === 'product') {
      await fetchProductList()
    } else {
      await fetchStrategyList()
    }
  } catch (error) {
    console.error('获取历史列表失败', error)
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

// 获取商品历史列表
const fetchProductList = async () => {
  try {
    const data = await productApi.pageHistory(lastViewTime.value)
    if (data && data.length > 0) {
      productList.value.push(...data)
      // 获取最后一条的浏览时间用于下次分页
      lastViewTime.value = data[data.length - 1].viewTime
      if (data.length < 10) {
        finished.value = true
      }
    } else {
      finished.value = true
    }
  } catch (error) {
    console.error('获取商品历史失败', error)
    finished.value = true
  }
}

// 获取攻略历史列表
const fetchStrategyList = async () => {
  try {
    const data = await strategyApi.rollPageHistory(lastTime.value)
    if (data && data.length > 0) {
      strategyList.value.push(...data)
      // 获取最后一条的时间用于下次分页
      lastTime.value = data[data.length - 1].viewTime
      if (data.length < 10) {
        finished.value = true
      }
    } else {
      finished.value = true
    }
  } catch (error) {
    console.error('获取攻略历史失败', error)
    finished.value = true
  }
}

// 清空当前类型的历史记录
const onClear = async () => {
  const isProduct = activeType.value === 'product'
  try {
    await showConfirmDialog({
      title: '确认清空',
      message: `确定要清空全部${isProduct ? '商品' : '攻略'}浏览历史吗？`
    })
  } catch {
    return
  }
  try {
    if (isProduct) {
      await productApi.clearHistory()
      productList.value = []
      lastViewTime.value = null
    } else {
      await strategyApi.clearHistory()
      strategyList.value = []
      lastTime.value = null
    }
    finished.value = true
    loading.value = false
    showToast({ type: 'success', message: '已清空浏览历史' })
  } catch (error) {
    console.error('清空浏览历史失败', error)
    showToast(error?.message || '清空失败，请稍后重试')
  }
}

// 跳转到商品详情
const goToProductDetail = (product) => {
  router.push({
    name: 'ProductDetail',
    params: { id: product.id }
  })
}

// 跳转到攻略详情
const goToStrategyDetail = (strategy) => {
  router.push({
    name: 'StrategyDetail',
    params: { id: strategy.id }
  })
}

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
.history-page {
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

/* 商品列表样式 */
.product-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.product-item {
  display: flex;
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
  cursor: pointer;
}

.product-item img {
  width: 100px;
  height: 100px;
  object-fit: cover;
  flex-shrink: 0;
}

.product-info {
  flex: 1;
  padding: 12px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.product-name {
  font-size: 14px;
  color: #333;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  line-height: 1.4;
}

.product-price {
  font-size: 16px;
  font-weight: 500;
  color: #ff6b00;
}

.view-time {
  font-size: 12px;
  color: #999;
}

/* 攻略列表样式 */
.strategy-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.strategy-item {
  display: flex;
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
  cursor: pointer;
}

.strategy-cover {
  width: 100px;
  height: 100px;
  object-fit: cover;
  flex-shrink: 0;
}

.strategy-info {
  flex: 1;
  padding: 12px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.strategy-title {
  font-size: 14px;
  color: #333;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  line-height: 1.4;
}

.strategy-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.history-page { padding-bottom: 24px; }
.type-tabs { position: sticky; top: 0; z-index: 50; display: flex; gap: 8px; padding: 10px 12px; background: rgba(255,255,255,.88); backdrop-filter: saturate(180%) blur(18px); border-bottom: none; box-shadow: 0 4px 16px rgba(23,24,40,.04); }
.tab-item { padding: 8px 0; border-radius: 16px; font-size: 14px; font-weight: 500; color: var(--ink-2); transition: all .2s ease; }
.tab-item.active { color: #fff; background: var(--brand-gradient); box-shadow: 0 4px 12px rgba(255,77,79,.24); font-weight: 700; }
.tab-item.active::after { display: none; }
.product-list, .strategy-list { gap: 10px; }
.product-item, .strategy-item { background: var(--surface); border-radius: var(--radius-md); box-shadow: var(--shadow-card); padding: 10px; }
.product-item img { width: 86px; height: 86px; border-radius: 12px; object-fit: cover; flex-shrink: 0; }
.product-name, .strategy-title { font-weight: 600; color: var(--ink-1); }
.product-price { font-weight: 800; color: var(--brand); font-family: var(--font-num); }
.strategy-cover { width: 92px; height: 92px; border-radius: 12px; object-fit: cover; flex-shrink: 0; }
.clear-btn { font-size: 13px; font-weight: 600; color: var(--brand); padding: 4px 10px; border-radius: 12px; background: var(--brand-soft); }

</style>
