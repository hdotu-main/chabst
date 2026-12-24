<template>
  <div class="coupon-page">
    <van-sticky>
      <NavBar :left-arrow="true" right-text="去领券" @click-left="appBack()" @click-right="goCenter">
        优惠券
      </NavBar>
    </van-sticky>

    <!-- 优惠券类型标签 -->
    <van-tabs v-model:active="activeTab" @change="onTabChange">
      <van-tab :title="`可使用 ${usableCount}`" name="usable" />
      <van-tab :title="`已过期 ${expiredCount}`" name="expired" />
    </van-tabs>

    <div v-if="loading" class="loading">
      <van-loading size="24px">加载中...</van-loading>
    </div>

    <!-- 优惠券列表 -->
    <div v-else class="coupon-list">
      <div
        v-for="coupon in filteredCoupons"
        :key="coupon.id"
        class="coupon-item"
        :class="{
          'coupon-expired': isExpired(coupon)
        }"
        @click="goToDetail(coupon.id)"
      >
        <!-- 左侧金额 -->
        <div class="coupon-left">
          <div class="coupon-amount">
            <span class="amount-symbol">¥</span>
            <span class="amount-value">{{ formatAmount(coupon.amount) }}</span>
          </div>
          <div class="coupon-threshold">{{ formatThreshold(coupon.useThreshold) }}</div>
        </div>

        <!-- 分隔线 -->
        <div class="coupon-divider">
          <div class="divider-circle top"></div>
          <div class="divider-line"></div>
          <div class="divider-circle bottom"></div>
        </div>

        <!-- 右侧信息 -->
        <div class="coupon-right">
          <div class="coupon-name">{{ coupon.name }}</div>
          <div class="coupon-type">{{ getCouponType(coupon.type) }}</div>
          <div class="coupon-scope">{{ getUseScope(coupon.useScope) }}</div>
          <div class="coupon-time">{{ formatTime(coupon.beginTime) }} - {{ formatTime(coupon.endTime) }}</div>
          <div class="coupon-count">{{ coupon.stock || 0 }}张</div>
        </div>

        <!-- 状态标签 -->
        <div v-if="isExpired(coupon)" class="coupon-status expired">已过期</div>
      </div>

      <div v-if="filteredCoupons.length === 0 && activeTab === 'usable'" class="coupon-empty">
        <van-empty description="暂无可用优惠券" />
        <van-button round type="primary" size="small" class="empty-btn" @click="goCenter">去领券</van-button>
      </div>
      <van-empty v-else-if="filteredCoupons.length === 0" description="暂无已过期优惠券" />
    </div>

    <!-- 优惠券详情弹窗 -->
    <van-popup v-model:show="showDetail" position="bottom" round :style="{ maxHeight: '70vh' }">
      <div v-if="currentCoupon" class="coupon-detail">
        <div class="detail-header">
          <span class="detail-title">优惠券详情</span>
          <van-icon name="cross" @click="showDetail = false" />
        </div>

        <div class="detail-amount-section">
          <div class="detail-amount">
            <span class="amount-symbol">¥</span>
            <span class="amount-value">{{ formatAmount(currentCoupon.amount) }}</span>
          </div>
          <div class="detail-threshold">{{ formatThreshold(currentCoupon.useThreshold) }}</div>
        </div>

        <div class="detail-info">
          <div class="info-row">
            <span class="info-label">优惠券名称</span>
            <span class="info-value">{{ currentCoupon.name }}</span>
          </div>
          <div class="info-row">
            <span class="info-label">优惠券类型</span>
            <span class="info-value">{{ getCouponType(currentCoupon.type) }}</span>
          </div>
          <div class="info-row">
            <span class="info-label">使用范围</span>
            <span class="info-value">{{ getUseScope(currentCoupon.useScope) }}</span>
          </div>
          <div class="info-row">
            <span class="info-label">持有数量</span>
            <span class="info-value">{{ currentCoupon.stock || 0 }}张</span>
          </div>
          <div class="info-row">
            <span class="info-label">领取限制</span>
            <span class="info-value">{{ currentCoupon.collectLimit || 1 }}张</span>
          </div>
          <div class="info-row">
            <span class="info-label">有效期</span>
            <span class="info-value">{{ formatTime(currentCoupon.beginTime) }} 至 {{ formatTime(currentCoupon.endTime) }}</span>
          </div>
          <div class="info-row" v-if="currentCoupon.couponProductRelationList?.length">
            <span class="info-label">适用商品</span>
            <span class="info-value">{{ currentCoupon.couponProductRelationList.length }}件商品</span>
          </div>
          <div class="info-row" v-if="currentCoupon.couponCategoryRelationList?.length">
            <span class="info-label">适用分类</span>
            <span class="info-value">{{ currentCoupon.couponCategoryRelationList.length }}个分类</span>
          </div>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { couponApi } from '@/api'
import { useAuthStore } from '@/stores'
import NavBar from '@/components/common/NavBar.vue'
import { appBack } from '@/utils/navigation'

const router = useRouter()
const authStore = useAuthStore()

const activeTab = ref('usable')
const loading = ref(true)
const couponList = ref([])
const showDetail = ref(false)
const currentCoupon = ref(null)

// 可用数量
const usableCount = computed(() => {
  const now = new Date()
  return couponList.value.filter(coupon => {
    const endTime = new Date(coupon.endTime)
    return endTime >= now
  }).length
})

// 已过期数量
const expiredCount = computed(() => {
  const now = new Date()
  return couponList.value.filter(coupon => {
    const endTime = new Date(coupon.endTime)
    return endTime < now
  }).length
})

// 过滤后的优惠券列表
const filteredCoupons = computed(() => {
  const now = new Date()
  return couponList.value.filter(coupon => {
    const endTime = new Date(coupon.endTime)
    const isExpired = endTime < now

    if (activeTab.value === 'usable') {
      return !isExpired
    } else if (activeTab.value === 'expired') {
      return isExpired
    }
    return true
  })
})

// 判断是否已过期
const isExpired = (coupon) => {
  return new Date(coupon.endTime) < new Date()
}

// 格式化金额
const formatAmount = (amount) => {
  if (!amount) return '0'
  return Number(amount).toFixed(2)
}

// 格式化门槛
const formatThreshold = (threshold) => {
  if (!threshold || Number(threshold) === 0) {
    return '无门槛'
  }
  return `满${Number(threshold).toFixed(2)}元可用`
}

// 格式化时间
const formatTime = (timeStr) => {
  if (!timeStr) return ''
  const date = new Date(timeStr)
  return `${date.getMonth() + 1}/${date.getDate()}`
}

// 获取优惠券类型文本
const getCouponType = (type) => {
  const typeMap = {
    0: '全场赠券',
    1: '会员赠券',
    2: '购物赠券',
    3: '注册赠券'
  }
  return typeMap[type] || '未知类型'
}

// 获取使用范围文本
const getUseScope = (scope) => {
  const scopeMap = {
    0: '全场通用',
    1: '指定分类',
    2: '指定商品'
  }
  return scopeMap[scope] || '未知范围'
}

// 切换标签
const onTabChange = () => {
  // 标签切换时只需重新计算computed
}

// 跳转详情
const goToDetail = async (id) => {
  try {
    const data = await couponApi.getDetailById(id)
    const owned = couponList.value.find(coupon => coupon.id === id)
    currentCoupon.value = { ...data, stock: owned?.stock ?? 0 }
    showDetail.value = true
  } catch (error) {
    console.error('获取优惠券详情失败', error)
  }
}

// 跳转领券中心
const goCenter = () => {
  router.push({ name: 'CouponCenter' })
}

// 获取我的优惠券列表
const fetchCoupons = async () => {
  loading.value = true
  try {
    const data = await couponApi.listMine()
    couponList.value = data || []
  } catch (error) {
    console.error('获取优惠券列表失败', error)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchCoupons()
})
</script>

<style scoped>
.coupon-page {
  min-height: 100vh;
  background: var(--bg);
}

.loading {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 40px;
}

.coupon-list {
  padding: 12px;
}

.coupon-item {
  display: flex;
  background: #fff;
  border-radius: 8px;
  margin-bottom: 12px;
  position: relative;
  overflow: hidden;
}

.coupon-item.coupon-expired {
  opacity: 0.6;
}

.coupon-left {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 100px;
  padding: 16px;
  background: linear-gradient(135deg, var(--brand) 0%, #ff9500 100%);
  color: #fff;
}

.coupon-amount {
  display: flex;
  align-items: baseline;
}

.amount-symbol {
  font-size: 14px;
  margin-right: 2px;
}

.amount-value {
  font-size: 24px;
  font-weight: bold;
}

.coupon-threshold {
  font-size: 12px;
  margin-top: 4px;
  opacity: 0.9;
}

.coupon-divider {
  position: relative;
  width: 1px;
  background: #eee;
}

.divider-circle {
  position: absolute;
  left: 50%;
  transform: translateX(-50%);
  width: 12px;
  height: 12px;
  background: var(--bg);
  border-radius: 50%;
  border: 1px solid #eee;
}

.divider-circle.top {
  top: -6px;
}

.divider-circle.bottom {
  bottom: -6px;
}

.divider-line {
  position: absolute;
  top: 6px;
  bottom: 6px;
  left: 0;
  width: 1px;
  background: repeating-linear-gradient(
    to bottom,
    #ddd 0,
    #ddd 4px,
    transparent 4px,
    transparent 8px
  );
}

.coupon-right {
  flex: 1;
  padding: 12px 16px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.coupon-name {
  font-size: 15px;
  font-weight: 500;
  color: #333;
}

.coupon-type {
  font-size: 12px;
  color: var(--brand);
}

.coupon-scope {
  font-size: 12px;
  color: #666;
}

.coupon-time {
  font-size: 11px;
  color: #999;
}

.coupon-count {
  font-size: 12px;
  color: var(--brand);
  font-weight: 500;
  align-self: flex-start;
  background: rgba(255, 106, 0, 0.1);
  padding: 2px 8px;
  border-radius: 4px;
}

.coupon-status {
  position: absolute;
  top: 50%;
  right: 16px;
  transform: translateY(-50%) rotate(-15deg);
  padding: 4px 12px;
  font-size: 12px;
  font-weight: 500;
  border-radius: 4px;
}

.coupon-status.expired {
  background: rgba(0, 0, 0, 0.1);
  color: #999;
}

/* 优惠券详情弹窗 */
.coupon-detail {
  padding: 16px;
}

.detail-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.detail-title {
  font-size: 16px;
  font-weight: 500;
  color: #333;
}

.detail-amount-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 20px;
  background: linear-gradient(135deg, var(--brand) 0%, #ff9500 100%);
  border-radius: 8px;
  color: #fff;
  margin-bottom: 16px;
}

.detail-amount {
  display: flex;
  align-items: baseline;
}

.detail-amount .amount-symbol {
  font-size: 16px;
  margin-right: 2px;
}

.detail-amount .amount-value {
  font-size: 32px;
  font-weight: bold;
}

.detail-threshold {
  font-size: 14px;
  margin-top: 8px;
  opacity: 0.9;
}

.detail-info {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.info-row {
  display: flex;
  justify-content: space-between;
  padding: 8px 0;
  border-bottom: 1px solid var(--bg);
}

.info-label {
  font-size: 14px;
  color: #666;
}

.info-value {
  font-size: 14px;
  color: #333;
  text-align: right;
}

.coupon-item { border-radius: var(--radius-lg); box-shadow: var(--shadow-card); }
.coupon-left { background: var(--brand-gradient); }
.coupon-count { background: var(--brand-soft); border-radius: 10px; }
.detail-amount-section { border-radius: 14px; background: var(--brand-gradient); }
.coupon-detail { padding: 18px 16px 24px; }
.detail-title { font-weight: 700; color: var(--ink-1); }

.coupon-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding-bottom: 24px;
}

.empty-btn {
  background: var(--brand-gradient);
  border: none;
  padding: 0 24px;
}

:deep(.van-nav-bar__right) {
  color: #ee0a24;
  font-weight: 500;
}

</style>
