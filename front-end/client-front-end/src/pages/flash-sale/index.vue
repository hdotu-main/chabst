<template>
  <div class="flash-sale-page">
    <van-sticky>
      <NavBar :title="flashPromotion?.title || '秒杀活动'" :left-arrow="true" @click-left="appBack()" />
    </van-sticky>

    <!-- 秒杀活动信息 -->
    <div v-if="flashPromotion" class="flash-header">
      <div class="flash-title">{{ flashPromotion.title }}</div>
      <div class="flash-time">
        <span v-if="flashPromotion.startDate && flashPromotion.endDate">
          {{ formatDate(flashPromotion.startDate) }} - {{ formatDate(flashPromotion.endDate) }}
        </span>
      </div>
    </div>

    <!-- 秒杀场次标签 -->
    <div v-if="sessions.length > 0" class="session-tabs">
      <div
        v-for="session in sessions"
        :key="session.id"
        class="session-tab"
        :class="{ active: activeSessionId === session.id }"
        @click="onSessionClick(session.id)"
      >
        <div class="session-name">{{ session.name || '场次' }}</div>
        <div class="session-time">{{ formatSessionTime(session.startTime, session.endTime) }}</div>
        <div class="session-status">{{ getSessionStatusText(session) }}</div>
      </div>
    </div>

    <!-- 商品列表 -->
    <div class="product-section">
      <div v-if="loading" class="loading">
        <van-loading size="24px">加载中...</van-loading>
      </div>
      <div v-else-if="productList.length === 0" class="empty">
        <van-empty description="暂无商品" />
      </div>
      <div v-else class="product-list">
        <div
          v-for="item in productList"
          :key="item.id"
          class="flash-product-item"
        >
          <img :src="item.cover || defaultCover" class="product-img" @click="goProduct(item.id)" />
          <div class="product-info" @click="goProduct(item.id)">
            <div class="product-name">{{ item.name }}</div>
            <div class="price-row">
              <span class="original-price">¥{{ formatPrice(item.price) }}</span>
              <span class="flash-price">¥{{ formatPrice(item.promotionPrice || item.price) }}</span>
            </div>
          </div>
          <van-button
            type="danger"
            size="small"
            class="buy-btn"
            :disabled="!isSessionActive"
            @click.stop="goBuy(item)"
          >
            {{ isSessionActive ? '马上抢' : getSessionStatusText(sessions.find(s => s.id === activeSessionId)) }}
          </van-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import { flashPromotionApi, productApi } from '@/api'
import { skuStockApi } from '@/api'
import NavBar from '@/components/common/NavBar.vue'
import { appBack } from '@/utils/navigation'

const router = useRouter()

const defaultCover = 'https://fastly.jsdelivr.net/npm/@vant/assets/cat.jpeg'

const flashPromotion = ref(null)
const sessions = ref([])
const productList = ref([])
const loading = ref(false)
const activeSessionId = ref(null)

const formatPrice = (price) => {
  return price.toFixed(2)
}

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return `${date.getMonth() + 1}/${date.getDate()}`
}

const formatSessionTime = (startTime, endTime) => {
  if (!startTime || !endTime) return ''
  // SQL Time类型返回格式为 "HH:mm:ss"
  const startStr = typeof startTime === 'string' ? startTime : startTime.toString()
  const endStr = typeof endTime === 'string' ? endTime : endTime.toString()
  // 只取时和分，去掉秒
  const start = startStr.substring(0, 5)
  const end = endStr.substring(0, 5)
  return `${start} - ${end}`
}

const getSessionStatusText = (session) => {
  const now = new Date()
  const currentTime = `${now.getHours().toString().padStart(2, '0')}:${now.getMinutes().toString().padStart(2, '0')}:00`

  const startStr = typeof session.startTime === 'string' ? session.startTime : session.startTime.toString()
  const endStr = typeof session.endTime === 'string' ? session.endTime : session.endTime.toString()

  if (currentTime < startStr) return '即将开始'
  if (currentTime >= startStr && currentTime <= endStr) return '进行中'
  return '已结束'
}

// 判断当前场次是否在进行中
const isSessionActive = computed(() => {
  if (!activeSessionId.value || !sessions.value.length) return false
  const currentSession = sessions.value.find(s => s.id === activeSessionId.value)
  if (!currentSession) return false

  const status = getSessionStatusText(currentSession)
  return status === '进行中'
})

// 获取当前秒杀活动
const fetchCurrentFlash = async () => {
  try {
    const data = await flashPromotionApi.getCurrentFlash()
    flashPromotion.value = data
  } catch (error) {
    console.error('获取秒杀活动失败', error)
    showToast('获取秒杀活动失败')
  }
}

// 获取秒杀商品
const fetchFlashProducts = async (sessionId) => {
  if (!flashPromotion.value?.id) return

  loading.value = true
  try {
    const data = await productApi.pageByFlash({
      current: 1,
      flashId: flashPromotion.value.id,
      flashSessionId: sessionId
    })
    productList.value = data || []
  } catch (error) {
    console.error('获取秒杀商品失败', error)
    showToast('获取商品失败')
  } finally {
    loading.value = false
  }
}

// 将时间字符串（HH:mm:ss）转为当天秒数
const toSeconds = (time) => {
  if (!time) return 0
  const str = typeof time === 'string' ? time : time.toString()
  const [h = 0, m = 0, s = 0] = str.split(':').map(Number)
  return h * 3600 + m * 60 + s
}

// 场次按开始时间升序排列，并把当前/最近即将开始的场次排在第一位
const sortSessionsByNearest = (list) => {
  const sorted = [...list].sort((a, b) => toSeconds(a.startTime) - toSeconds(b.startTime))
  if (!sorted.length) return sorted
  const now = new Date()
  const currentSeconds = now.getHours() * 3600 + now.getMinutes() * 60 + now.getSeconds()
  // 找到第一个尚未结束的场次
  const index = sorted.findIndex((session) => toSeconds(session.endTime) > currentSeconds)
  if (index <= 0) return sorted
  return [...sorted.slice(index), ...sorted.slice(0, index)]
}

// 获取秒杀场次
const fetchSessions = async () => {
  try {
    const data = await flashPromotionApi.listSessions()
    sessions.value = sortSessionsByNearest(data || [])
    // 默认选中第一个场次（当前/最近的场次）
    if (sessions.value.length > 0) {
      activeSessionId.value = sessions.value[0].id
      fetchFlashProducts(sessions.value[0].id)
    }
  } catch (error) {
    console.error('获取秒杀场次失败', error)
  }
}

// 点击场次
const onSessionClick = (sessionId) => {
  activeSessionId.value = sessionId
  fetchFlashProducts(sessionId)
}

// 跳转商品详情
const goProduct = (id) => {
  router.push(`/product/${id}`)
}

// 马上抢（秒杀直接购买）
const goBuy = async (product) => {
  // 检查场次状态
  if (!isSessionActive.value) {
    const currentSession = sessions.value.find(s => s.id === activeSessionId.value)
    if (currentSession) {
      const status = getSessionStatusText(currentSession)
      if (status === '即将开始') {
        showToast('秒杀尚未开始')
      } else if (status === '已结束') {
        showToast('秒杀已结束')
      }
    }
    return
  }

  // 秒杀商品需要获取SKU信息后再跳转
  try {
    // 获取商品的SKU列表
    const skuList = await skuStockApi.listByProductId(product.id)
    if (!skuList || skuList.length === 0) {
      showToast('该商品暂无可用规格')
      return
    }

    // 使用第一个SKU作为默认规格
    const defaultSku = skuList[0]

    router.push({
      name: 'OrderConfirm',
      query: {
        // CartDTO 字段
        productId: product.id,
        skuId: defaultSku.id,
        skuCode: defaultSku.skuCode || '',
        specs: defaultSku.saleValue || defaultSku.specs || '',
        quantity: 1,
        // 标记为单独购买
        type: 'direct',
        // 秒杀相关信息（供后端计算秒杀价格）
        flashPromotionId: flashPromotion.value?.id,
        flashPromotionSessionId: activeSessionId.value
      }
    })
  } catch (error) {
    console.error('获取商品规格失败', error)
    showToast('获取商品规格失败')
  }
}

onMounted(async () => {
  await fetchCurrentFlash()
  if (flashPromotion.value?.id) {
    await fetchSessions()
  }
})
</script>

<style scoped>
.flash-sale-page {
  min-height: 100vh;
  background: var(--bg);
  padding-bottom: 24px;
}

.flash-header {
  position: relative;
  margin: 12px 14px 0;
  padding: 22px 18px;
  color: #fff;
  background:
    radial-gradient(circle at 90% 10%, rgba(255, 255, 255, 0.24) 0%, transparent 40%),
    linear-gradient(135deg, #ff8a4c 0%, #ff4d5e 52%, #ff2f6d 100%);
  border-radius: var(--radius-lg);
  box-shadow: 0 12px 28px rgba(255, 60, 90, 0.24);
  overflow: hidden;
}

.flash-title {
  font-size: 21px;
  font-weight: 800;
  letter-spacing: 0.4px;
  margin-bottom: 8px;
  text-shadow: 0 2px 8px rgba(180, 20, 50, 0.18);
}

.flash-time {
  display: inline-flex;
  align-items: center;
  font-size: 12px;
  padding: 4px 10px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.18);
  backdrop-filter: blur(6px);
}

/* 场次标签 */
.session-tabs {
  display: flex;
  gap: 10px;
  padding: 12px 14px 2px;
  overflow-x: auto;
  scrollbar-width: none;
}

.session-tabs::-webkit-scrollbar {
  display: none;
}

.session-tab {
  flex-shrink: 0;
  min-width: 108px;
  padding: 10px 14px;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 16px;
  cursor: pointer;
  transition: all 0.2s ease;
  text-align: center;
  box-shadow: var(--shadow-card);
}

.session-tab.active {
  background: var(--brand-gradient);
  border-color: transparent;
  color: #fff;
  box-shadow: 0 8px 18px rgba(255, 77, 79, 0.26);
  transform: translateY(-1px);
}

.session-name {
  font-size: 13px;
  font-weight: 700;
  margin-bottom: 3px;
  color: var(--ink-1);
}

.session-tab.active .session-name {
  color: #fff;
}

.session-time {
  font-size: 11px;
  color: var(--ink-3);
  margin-bottom: 2px;
}

.session-tab.active .session-time {
  color: rgba(255, 255, 255, 0.9);
}

.session-status {
  font-size: 10px;
  color: var(--ink-4);
}

.session-tab.active .session-status {
  color: rgba(255, 255, 255, 0.82);
}

/* 商品列表 */
.product-section {
  padding: 12px 14px;
}

.loading {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 40px;
}

.empty {
  padding: 40px 0;
}

.product-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.flash-product-item {
  display: flex;
  align-items: center;
  gap: 12px;
  background: var(--surface);
  border-radius: var(--radius-md);
  padding: 10px;
  box-shadow: var(--shadow-card);
  transition: transform 0.2s ease;
}

.flash-product-item:active {
  transform: scale(0.985);
}

.flash-product-item .product-img {
  width: 96px;
  height: 96px;
  border-radius: 12px;
  object-fit: cover;
  background: #f1f2f6;
  flex-shrink: 0;
  cursor: pointer;
}

.flash-product-item .product-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-width: 0;
  cursor: pointer;
}

.flash-product-item .product-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-1);
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.flash-product-item .price-row {
  display: flex;
  align-items: baseline;
  gap: 6px;
}

.flash-product-item .original-price {
  font-size: 12px;
  color: var(--ink-4);
  text-decoration: line-through;
}

.flash-product-item .flash-price {
  font-size: 19px;
  font-weight: 800;
  color: var(--brand);
  font-family: var(--font-num);
  font-variant-numeric: tabular-nums;
}

.flash-product-item .buy-btn {
  flex-shrink: 0;
  padding: 0 16px;
  height: 34px;
  line-height: 34px;
  border-radius: 17px;
  font-weight: 700;
  font-size: 13px;
}

.flash-product-item .buy-btn:disabled {
  opacity: 0.6;
  background: #d9dce5 !important;
  border: none;
  box-shadow: none;
  color: #fff !important;
}
</style>
