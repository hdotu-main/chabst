<template>
  <div class="coupon-center-page">
    <van-sticky>
      <NavBar :left-arrow="true" @click-left="appBack()">
        领券中心
      </NavBar>
    </van-sticky>

    <div class="center-banner">
      <div class="banner-title">每日限领 1 张优惠券</div>
      <div class="banner-desc">
        {{ todayClaimed ? '今日已领取，明天再来领取更多优惠券吧' : '先领券，下单更划算' }}
      </div>
    </div>

    <div v-if="loading" class="loading">
      <van-loading size="24px">加载中...</van-loading>
    </div>

    <div v-else class="coupon-list">
      <div
        v-for="coupon in couponList"
        :key="coupon.id"
        class="coupon-item"
        :class="{ 'coupon-disabled': coupon.status !== STATUS_CLAIMABLE }"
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
          <div class="coupon-meta">
            <span class="coupon-tag">{{ getCouponType(coupon.type) }}</span>
            <span class="coupon-tag">{{ getUseScope(coupon.useScope) }}</span>
          </div>
          <div class="coupon-time">
            {{ formatTime(coupon.beginTime) }} 至 {{ formatTime(coupon.endTime) }}
          </div>
          <div class="coupon-stock">
            <span>已领 {{ coupon.stock || 0 }}/{{ coupon.collectLimit || 1 }}</span>
            <span>剩余 {{ coupon.remainCount ?? 0 }} 张</span>
          </div>
          <van-button
            class="claim-btn"
            round
            size="small"
            :type="coupon.status === STATUS_CLAIMABLE ? 'primary' : 'default'"
            :disabled="coupon.status !== STATUS_CLAIMABLE"
            :loading="submittingId === coupon.id"
            @click="onClaim(coupon)"
          >
            {{ getStatusText(coupon.status) }}
          </van-button>
        </div>
      </div>

      <van-empty v-if="couponList.length === 0" description="暂无可领取的优惠券" />
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { showToast } from 'vant'
import { couponApi } from '@/api'
import NavBar from '@/components/common/NavBar.vue'
import { appBack } from '@/utils/navigation'

const STATUS_CLAIMABLE = 0
const STATUS_SOLD_OUT = 1
const STATUS_LIMIT_REACHED = 2
const STATUS_NOT_STARTED = 3
const STATUS_ENDED = 4
const STATUS_TODAY_CLAIMED = 5

const loading = ref(true)
const submittingId = ref(null)
const couponList = ref([])

const todayClaimed = computed(() => couponList.value.some(coupon => coupon.status === STATUS_TODAY_CLAIMED))

const getStatusText = (status) => {
  const statusMap = {
    [STATUS_CLAIMABLE]: '立即领取',
    [STATUS_SOLD_OUT]: '已领完',
    [STATUS_LIMIT_REACHED]: '已达上限',
    [STATUS_NOT_STARTED]: '未开始',
    [STATUS_ENDED]: '已结束',
    [STATUS_TODAY_CLAIMED]: '今日已领'
  }
  return statusMap[status] || '不可领取'
}

const getCouponType = (type) => {
  const typeMap = {
    0: '全场赠券',
    1: '会员赠券',
    2: '购物赠券',
    3: '注册赠券'
  }
  return typeMap[type] || '优惠券'
}

const getUseScope = (scope) => {
  const scopeMap = {
    0: '全场通用',
    1: '指定分类',
    2: '指定商品'
  }
  return scopeMap[scope] || '未知范围'
}

const formatAmount = (amount) => {
  if (!amount) return '0'
  return Number(amount).toFixed(2)
}

const formatThreshold = (threshold) => {
  if (!threshold || Number(threshold) === 0) {
    return '无门槛'
  }
  return `满${Number(threshold).toFixed(2)}元可用`
}

const formatTime = (timeStr) => {
  if (!timeStr) return ''
  const date = new Date(timeStr)
  if (Number.isNaN(date.getTime())) return ''
  return `${date.getFullYear()}/${date.getMonth() + 1}/${date.getDate()}`
}

const fetchCoupons = async () => {
  loading.value = true
  try {
    const data = await couponApi.listClaimable()
    couponList.value = data || []
  } catch (error) {
    console.error('获取可领取优惠券失败', error)
  } finally {
    loading.value = false
  }
}

const onClaim = async (coupon) => {
  if (coupon.status !== STATUS_CLAIMABLE || submittingId.value) return
  submittingId.value = coupon.id
  try {
    await couponApi.collect(coupon.id)
    showToast({ type: 'success', message: '领取成功' })
    await fetchCoupons()
  } catch (error) {
    // 请求拦截器已提示错误信息
    console.error('领取优惠券失败', error)
    await fetchCoupons()
  } finally {
    submittingId.value = null
  }
}

onMounted(() => {
  fetchCoupons()
})
</script>

<style scoped>
.coupon-center-page {
  min-height: 100vh;
  background: var(--bg);
}

.center-banner {
  margin: 12px;
  padding: 18px 20px;
  border-radius: 14px;
  background: var(--brand-gradient);
  color: #fff;
  box-shadow: var(--shadow-card);
}

.banner-title {
  font-size: 18px;
  font-weight: 700;
}

.banner-desc {
  margin-top: 6px;
  font-size: 12px;
  opacity: 0.9;
}

.loading {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 40px;
}

.coupon-list {
  padding: 0 12px 24px;
}

.coupon-item {
  display: flex;
  background: var(--surface);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
  margin-bottom: 12px;
  position: relative;
  overflow: hidden;
}

.coupon-item.coupon-disabled {
  opacity: 0.65;
}

.coupon-left {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 104px;
  flex-shrink: 0;
  padding: 16px 10px;
  background: var(--brand-gradient);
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
  font-weight: 700;
}

.coupon-threshold {
  font-size: 12px;
  margin-top: 4px;
  opacity: 0.9;
  text-align: center;
}

.coupon-divider {
  position: relative;
  width: 1px;
  background: #eee;
  flex-shrink: 0;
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
  min-width: 0;
  padding: 12px 14px;
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.coupon-name {
  font-size: 15px;
  font-weight: 600;
  color: var(--ink-1);
}

.coupon-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.coupon-tag {
  font-size: 11px;
  color: var(--brand);
  background: var(--brand-soft);
  padding: 2px 6px;
  border-radius: 6px;
}

.coupon-time {
  font-size: 11px;
  color: var(--muted, #999);
}

.coupon-stock {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  font-size: 11px;
  color: var(--muted, #999);
}

.claim-btn {
  align-self: flex-end;
  min-width: 76px;
  margin-top: 2px;
  background: var(--brand-gradient);
  border: none;
}

.claim-btn.van-button--disabled {
  background: #f2f3f5;
  color: #999;
}

:deep(.van-nav-bar__right) {
  color: var(--brand);
  font-weight: 500;
}
</style>
