<template>
  <div class="user-page">
    <div class="hero-bg"></div>

    <van-pull-refresh v-model="refreshing" @refresh="onRefresh" class="page-refresh">
    <!-- 用户信息卡片（包含头像、昵称、关注、粉丝） -->
    <div class="user-card">
      <div v-if="isLogin && userLoading && !refreshing" class="user-loading">
        <van-loading color="#fff" size="24px">加载中...</van-loading>
      </div>
      <div v-else-if="isLogin && userBasic" class="user-info" @click="goUserDetail">
        <div class="avatar">
          <img :src="userBasic.avatar || defaultAvatar" alt="avatar" />
        </div>
        <div class="info">
          <div class="name">{{ userBasic.nickname || '用户' }}</div>
          <div class="user-tag">
            <van-icon name="diamond-o" />
            Chabst 会员
          </div>
          <div class="stats">
            <span class="stat-item" @click.stop="goFollowList">
              <span class="stat-count">{{ userBasic.followCount || 0 }}</span>
              <span class="stat-label">关注</span>
            </span>
            <span class="stat-item" @click.stop="goFansList">
              <span class="stat-count">{{ userBasic.fanCount || 0 }}</span>
              <span class="stat-label">粉丝</span>
            </span>
            <span class="stat-item" @click.stop="goMyStrategies">
              <span class="stat-count">{{ userBasic.strategyCount || 0 }}</span>
              <span class="stat-label">攻略</span>
            </span>
            <span class="stat-item" @click.stop="goMyLikes">
              <span class="stat-count">{{ userBasic.likeCount || 0 }}</span>
              <span class="stat-label">获赞</span>
            </span>
          </div>
        </div>
      </div>
      <div v-else class="login-tip" @click="goLogin">
        <div class="avatar">
          <van-icon name="user-o" size="38" />
        </div>
        <div class="info">
          <div class="name">点击登录</div>
          <div class="login-sub">登录后享受更多会员权益</div>
        </div>
        <van-icon name="arrow" class="login-arrow" />
      </div>
    </div>

    <!-- 订单入口 -->
    <div v-if="isLogin" class="order-section">
      <div class="section-header" @click="goOrderList(null)">
        <span class="section-title">我的订单</span>
        <span class="section-more">全部订单 <van-icon name="arrow" /></span>
      </div>
      <div class="order-tabs">
        <div class="order-tab" @click="goOrderList(0)">
          <van-badge :content="orderCount.pendingPayment" :max="99" :show-zero="false" class="order-badge">
            <div class="order-icon icon-orange"><van-icon name="pending-payment" size="22" /></div>
          </van-badge>
          <span>待付款</span>
        </div>
        <div class="order-tab" @click="goOrderList(1)">
          <van-badge :content="orderCount.pendingShipment" :max="99" :show-zero="false" class="order-badge">
            <div class="order-icon icon-blue"><van-icon name="logistics" size="22" /></div>
          </van-badge>
          <span>待发货</span>
        </div>
        <div class="order-tab" @click="goOrderList(2)">
          <van-badge :content="orderCount.shipped" :max="99" :show-zero="false" class="order-badge">
            <div class="order-icon icon-green"><van-icon name="cart-o" size="22" /></div>
          </van-badge>
          <span>已发货</span>
        </div>
        <div class="order-tab" @click="goOrderList(3)">
          <div class="order-icon icon-purple"><van-icon name="passed" size="22" /></div>
          <span>已完成</span>
        </div>
        <div class="order-tab" @click="goOrderList(4)">
          <div class="order-icon icon-gray"><van-icon name="close" size="22" /></div>
          <span>已关闭</span>
        </div>
      </div>
    </div>

    <!-- 功能列表 -->
    <div class="menu-section">
      <div class="menu-group">
        <van-cell v-if="isLogin" is-link @click="goCustomerService">
          <template #title>
            <div class="cell-title-with-icon">
              <span class="menu-icon icon-blue"><van-icon name="chat-o" /></span>
              智能客服
            </div>
          </template>
        </van-cell>
        <van-cell v-if="isLogin" is-link @click="goReturnList">
          <template #title>
            <div class="cell-title-with-icon">
              <span class="menu-icon icon-orange"><van-icon name="service-o" /></span>
              退货退款
            </div>
          </template>
        </van-cell>
      </div>

      <div v-if="isLogin" class="menu-group">
        <van-cell is-link @click="goCart" class="cart-cell">
          <template #title>
            <div class="cell-title-with-icon">
              <van-badge :content="cartStore.count" :max="99" :show-zero="false" class="cart-badge">
                <span class="menu-icon icon-red"><van-icon name="cart-o" /></span>
              </van-badge>
              购物车
            </div>
          </template>
        </van-cell>
        <van-cell is-link @click="goAddress">
          <template #title>
            <div class="cell-title-with-icon">
              <span class="menu-icon icon-green"><van-icon name="location-o" /></span>
              我的地址
            </div>
          </template>
        </van-cell>
        <van-cell is-link @click="goFavorites">
          <template #title>
            <div class="cell-title-with-icon">
              <span class="menu-icon icon-yellow"><van-icon name="star-o" /></span>
              我的收藏
            </div>
          </template>
        </van-cell>
        <van-cell is-link @click="goHistory">
          <template #title>
            <div class="cell-title-with-icon">
              <span class="menu-icon icon-purple"><van-icon name="clock-o" /></span>
              浏览历史
            </div>
          </template>
        </van-cell>
        <van-cell is-link @click="goCoupons">
          <template #title>
            <div class="cell-title-with-icon">
              <span class="menu-icon icon-pink"><van-icon name="coupon-o" /></span>
              优惠券
            </div>
          </template>
        </van-cell>
        <van-cell class="points-cell">
          <template #title>
            <div class="cell-title-with-icon">
              <span class="menu-icon icon-gold"><van-icon name="point-gift-o" /></span>
              积分
            </div>
          </template>
          <template #value>
            <span class="points-value">{{ userBasic?.points || 0 }}</span>
          </template>
        </van-cell>
      </div>
    </div>

    <!-- 退出登录 -->
    <div v-if="isLogin" class="logout-section">
      <van-button block round class="logout-btn" @click="onLogout">退出登录</van-button>
    </div>
    </van-pull-refresh>

    <van-back-top :bottom="84" :right="16" />

    <!-- 底部导航 -->
    <TabBar />
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { showConfirmDialog, showToast } from 'vant'
import { nextTick, onActivated, onDeactivated, onMounted, onUnmounted, ref, watch } from 'vue'
import { useAuthStore, useAppStore, useCartStore } from '@/stores'
import { memberApi } from '@/api/user'
import { orderApi } from '@/api/order'
import TabBar from '@/components/common/TabBar.vue'

defineOptions({ name: 'User' })

const router = useRouter()
const authStore = useAuthStore()
const appStore = useAppStore()
const cartStore = useCartStore()

const defaultAvatar = 'https://fastly.jsdelivr.net/npm/@vant/assets/user-active.png'
const SCROLL_KEY = 'userScrollTop'
let savedScrollTop = Number(sessionStorage.getItem(SCROLL_KEY) || 0)
let refreshInFlight = false

const refreshing = ref(false)
const userBasic = ref(null)
// 使用token判断登录状态
const isLogin = ref(!!localStorage.getItem('token'))
// 用户信息加载状态
const userLoading = ref(isLogin.value)
// 各状态订单数量（待付款/待发货/已发货角标）
const orderCount = ref({ pendingPayment: 0, pendingShipment: 0, shipped: 0 })
let orderCountInFlight = null

// 获取各状态订单数量
const fetchOrderCount = async () => {
  if (!localStorage.getItem('token')) {
    orderCount.value = { pendingPayment: 0, pendingShipment: 0, shipped: 0 }
    return
  }
  if (orderCountInFlight) return orderCountInFlight
  orderCountInFlight = orderApi.getStatusCount()
    .then((res) => {
      if (res) {
        orderCount.value = {
          pendingPayment: Number(res.pendingPayment) || 0,
          pendingShipment: Number(res.pendingShipment) || 0,
          shipped: Number(res.shipped) || 0
        }
      }
    })
    .catch((error) => {
      console.error('获取订单数量失败:', error)
    })
    .finally(() => {
      orderCountInFlight = null
    })
  return orderCountInFlight
}

// 获取用户基本信息
const fetchUserBasic = async ({ silent = false } = {}) => {
  // 检查token存在即视为登录
  const hasToken = localStorage.getItem('token')
  if (hasToken) {
    if (!silent) userLoading.value = true
    try {
      const res = await memberApi.getBasic()
      // request.js 响应拦截器已经返回 res.data，所以 res 就是数据对象
      if (res) {
        userBasic.value = res
      } else if (!silent || !userBasic.value) {
        // API返回空数据，使用默认值
        userBasic.value = { nickname: '用户', level: '普通会员' }
      }
    } catch (error) {
      console.error('获取用户信息失败:', error)
      // 静默刷新失败时保留已有数据，避免覆盖
      if (!silent || !userBasic.value) {
        userBasic.value = { nickname: '用户', level: '普通会员' }
      }
    } finally {
      if (!silent) userLoading.value = false
    }
  }
}

// 保存/恢复滚动位置
const saveScrollPosition = () => {
  savedScrollTop = window.scrollY || document.documentElement.scrollTop
  sessionStorage.setItem(SCROLL_KEY, String(savedScrollTop))
}

const restoreScrollPosition = () => {
  const stored = sessionStorage.getItem(SCROLL_KEY)
  const top = stored == null ? 0 : Number(stored) || 0
  nextTick(() => {
    requestAnimationFrame(() => {
      window.scrollTo({ top, behavior: 'auto' })
    })
  })
}

let pageActive = true

const handleScroll = () => {
  if (!pageActive) return
  savedScrollTop = window.scrollY || document.documentElement.scrollTop
}

// 下拉刷新（也用于再次点击底部“我的”Tab）
const onRefresh = async () => {
  if (refreshInFlight) return
  refreshInFlight = true
  refreshing.value = true
  try {
    isLogin.value = !!localStorage.getItem('token')
    savedScrollTop = 0
    sessionStorage.setItem(SCROLL_KEY, '0')
    window.scrollTo({ top: 0, behavior: 'auto' })
    await fetchUserBasic({ silent: true })
    if (isLogin.value) {
      await fetchOrderCount()
    } else {
      orderCount.value = { pendingPayment: 0, pendingShipment: 0, shipped: 0 }
    }
  } catch (error) {
    console.error('刷新失败', error)
  } finally {
    refreshInFlight = false
    refreshing.value = false
  }
}

onMounted(async () => {
  await fetchOrderCount()
  await fetchUserBasic()
  // 获取购物车数量
  if (isLogin.value) {
    await cartStore.fetchCart()
  }
  window.addEventListener('scroll', handleScroll)
  restoreScrollPosition()
})

onActivated(() => {
  pageActive = true
  window.addEventListener('scroll', handleScroll)
  // 缓存页面重新激活时同步登录状态（例如在其他页面登录/退出后返回）
  const tokenLogin = !!localStorage.getItem('token')
  if (tokenLogin !== isLogin.value) {
    isLogin.value = tokenLogin
    if (tokenLogin) {
      fetchUserBasic()
      cartStore.fetchCart()
      fetchOrderCount()
    } else {
      userBasic.value = null
      orderCount.value = { pendingPayment: 0, pendingShipment: 0, shipped: 0 }
    }
  }
  restoreScrollPosition()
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

// 再次点击底部“我的”Tab 时刷新
watch(() => appStore.tabRefreshTrigger, (newVal, oldVal) => {
  if (newVal !== oldVal && newVal > 0 && appStore.tabRefreshName === 'User' && !refreshInFlight) {
    onRefresh()
  }
})

const goLogin = () => {
  router.push({ name: 'Login', query: { redirect: '/user' } })
}

const goUserDetail = () => {
  if (!isLogin.value) {
    goLogin()
    return
  }
  router.push({ name: 'UserDetail' })
}

const goOrderList = (status) => {
  if (status === null) {
    router.push({ name: 'OrderList' })
  } else {
    router.push({ name: 'OrderList', query: { status: String(status) } })
  }
}

const goReturnList = () => {
  router.push({ name: 'ReturnList' })
}

const goCustomerService = () => {
  if (!isLogin.value) {
    router.push({ name: 'Login', query: { redirect: '/customer-service' } })
    return
  }
  router.push({ name: 'CustomerService' })
}

const goFollowList = () => {
  router.push({ name: 'FollowList' })
}

const goFansList = () => {
  router.push({ name: 'FansList' })
}

const goMyStrategies = () => {
  if (!isLogin.value) {
    goLogin()
    return
  }
  router.push({ name: 'MyStrategies' })
}

const goMyLikes = () => {
  if (!isLogin.value) {
    goLogin()
    return
  }
  router.push({ name: 'MyLikes' })
}

const goCart = () => {
  router.push({ name: 'Cart' })
}

const goFavorites = () => {
  router.push({ name: 'Favorite' })
}

const goHistory = () => {
  router.push({ name: 'History' })
}

const goCoupons = () => {
  router.push({ name: 'Coupon' })
}

const goAddress = () => {
  router.push({ name: 'AddressList' })
}

const onLogout = async () => {
  try {
    await showConfirmDialog({
      title: '确认退出',
      message: '确定要退出登录吗？'
    })
    await authStore.logout()
    userBasic.value = null
    orderCount.value = { pendingPayment: 0, pendingShipment: 0, shipped: 0 }
    isLogin.value = false
    showToast({ type: 'success', message: '已退出登录' })
  } catch {
    // 取消操作
  }
}
</script>

<style scoped>
.user-page {
  position: relative;
  min-height: 100vh;
  background: var(--bg);
  padding-top: 14px;
  padding-bottom: 84px;
  overflow: hidden;
}

.page-refresh {
  position: relative;
  z-index: 1;
  min-height: calc(100vh - 98px);
}

.hero-bg {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 230px;
  background:
    radial-gradient(circle at 88% 12%, rgba(255, 255, 255, 0.22) 0%, transparent 38%),
    radial-gradient(circle at 8% 78%, rgba(255, 255, 255, 0.14) 0%, transparent 36%),
    linear-gradient(135deg, #ff8a4c 0%, #ff5a5f 48%, #ff3b6b 100%);
  border-radius: 0 0 32px 32px;
}

/* 用户信息卡片 */
.user-card {
  position: relative;
  z-index: 1;
  margin: 0 14px 14px;
  padding: 20px 18px;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.16);
  border: 1px solid rgba(255, 255, 255, 0.28);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  box-shadow: 0 12px 32px rgba(255, 60, 90, 0.18);
  color: #fff;
}

.user-info,
.login-tip {
  display: flex;
  align-items: center;
  gap: 16px;
}

.user-info {
  cursor: pointer;
}

.user-loading {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 68px;
}

.user-loading :deep(.van-loading__text) {
  color: rgba(255, 255, 255, 0.9);
}

.avatar {
  width: 68px;
  height: 68px;
  border-radius: 50%;
  overflow: hidden;
  background: rgba(255, 255, 255, 0.24);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  flex-shrink: 0;
  border: 2px solid rgba(255, 255, 255, 0.75);
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.12);
}

.avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.info {
  flex: 1;
  min-width: 0;
}

.name {
  font-size: 19px;
  font-weight: 700;
  color: #fff;
  margin-bottom: 4px;
  letter-spacing: 0.2px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.user-tag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 8px;
  font-size: 11px;
  font-weight: 500;
  color: #fff;
  background: rgba(255, 255, 255, 0.2);
  border-radius: 10px;
}

.stats {
  display: flex;
  align-items: center;
  gap: 44px;
  margin-top: 12px;
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 1px;
  cursor: pointer;
}

.stat-count {
  font-size: 17px;
  font-weight: 800;
  color: #fff;
  font-family: var(--font-num);
  font-variant-numeric: tabular-nums;
  line-height: 1.2;
}

.stat-label {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.78);
}

.login-tip {
  cursor: pointer;
}

.login-tip .name {
  margin-bottom: 2px;
}

.login-sub {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.78);
}

.login-arrow {
  font-size: 16px;
  color: rgba(255, 255, 255, 0.85);
}

/* 订单区域 */
.order-section {
  position: relative;
  z-index: 1;
  background: var(--surface);
  margin: 0 14px 12px;
  border-radius: var(--radius-lg);
  overflow: hidden;
  box-shadow: var(--shadow-card);
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 16px 12px;
  cursor: pointer;
}

.section-title {
  font-size: 16px;
  font-weight: 700;
  color: var(--ink-1);
}

.section-more {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  font-size: 12px;
  color: var(--ink-3);
}

.order-tabs {
  display: flex;
  padding: 4px 8px 16px;
}

.order-tab {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 7px;
  font-size: 12px;
  color: var(--ink-2);
  cursor: pointer;
  transition: transform 0.15s ease;
}

.order-tab:active {
  transform: scale(0.94);
}

.order-badge {
  display: inline-flex;
}

.order-badge :deep(.van-badge) {
  border: 2px solid var(--surface);
  font-weight: 600;
}

.order-icon {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 14px;
}

.icon-orange { background: #fff3e8; color: #ff8a2a; }
.icon-blue { background: #eaf3ff; color: #3b82f6; }
.icon-green { background: #e9f9f1; color: #16a34a; }
.icon-purple { background: #f1ecff; color: #7c5cfc; }
.icon-gray { background: #f1f2f6; color: #8b90a0; }
.icon-red { background: #fff0f0; color: #ff4d4f; }
.icon-yellow { background: #fff8e1; color: #f5a623; }
.icon-pink { background: #ffeef4; color: #ff4d88; }
.icon-gold { background: #fff4dd; color: #e89b00; }

/* 功能列表 */
.menu-section {
  position: relative;
  z-index: 1;
}

.menu-group {
  margin: 0 14px 12px;
  background: var(--surface);
  border-radius: var(--radius-lg);
  overflow: hidden;
  box-shadow: var(--shadow-card);
}

.menu-group :deep(.van-cell) {
  padding: 13px 16px;
}

.menu-group :deep(.van-cell::after) {
  left: 58px !important;
}

.menu-group :deep(.van-cell__right-icon) {
  font-size: 14px;
}

.cell-title-with-icon {
  display: flex;
  align-items: center;
  gap: 11px;
  font-weight: 500;
  color: var(--ink-1);
}

.menu-icon {
  width: 30px;
  height: 30px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 17px;
  border-radius: 10px;
  flex-shrink: 0;
}

.points-cell :deep(.van-cell__title) {
  flex: none;
}

.cart-cell :deep(.van-cell__title) {
  display: inline-flex;
  align-items: center;
}

.cart-badge {
  display: inline-flex;
}

.cart-badge :deep(.van-badge) {
  border: 2px solid var(--surface);
  font-weight: 600;
}

.points-value {
  font-size: 16px;
  font-weight: 800;
  color: #f59e0b;
  font-family: var(--font-num);
}

.logout-section {
  position: relative;
  z-index: 1;
  padding: 8px 14px 0;
}

.logout-btn {
  height: 46px;
  background: var(--surface) !important;
  border: 1px solid rgba(255, 77, 79, 0.15) !important;
  color: var(--brand) !important;
  font-weight: 600;
  box-shadow: var(--shadow-card);
}
</style>
