<template>
  <div class="order-confirm-page">
    <NavBar title="确认订单" :left-arrow="true" @click-left="appBack()" />

    <div v-if="loading" class="loading">
      <van-loading size="24px">加载中...</van-loading>
    </div>

    <div v-else class="confirm-content">
      <!-- 收货地址 -->
      <div class="address-section" @click="showAddressPicker = true">
        <van-icon name="location-o" size="20" />
        <div v-if="orderData?.address" class="address-info">
          <div class="address-user">
            {{ orderData.address.userName }}
            <span>{{ orderData.address.phone }}</span>
          </div>
          <div class="address-detail">
            {{ orderData.address.province }}{{ orderData.address.city }}{{ orderData.address.region }}{{ orderData.address.detailAddress }}
          </div>
        </div>
        <div v-else class="no-address">
          <span>请选择收货地址</span>
          <van-icon name="arrow" />
        </div>
      </div>

      <!-- 商品列表 -->
      <div class="goods-section">
        <div class="section-title">商品信息</div>
        <div
          v-for="item in orderData?.cartItems || []"
          :key="item.id"
          class="goods-item"
        >
          <img :src="item.cover" :alt="item.productName" />
          <div class="goods-info">
            <div class="goods-name">{{ item.productName }}</div>
            <div class="goods-specs">{{ item.specs }}</div>
            <div class="goods-price-row">
              <span class="goods-price">¥{{ formatPrice(item.amount / item.quantity) }}</span>
              <span class="goods-quantity">x{{ item.quantity }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 优惠券 -->
      <div class="coupon-section" @click="showCouponPicker = true">
        <span>优惠券</span>
        <div class="coupon-value">
          <span v-if="selectedCoupon">-¥{{ formatPrice(selectedCoupon.amount) }}</span>
          <span v-else-if="usableCouponList.length">{{ usableCouponList.length }}张可用</span>
          <span v-else class="placeholder">暂无可用</span>
          <van-icon name="arrow" />
        </div>
      </div>

      <!-- 积分 -->
      <div class="points-section">
        <div class="points-header">
          <span>积分</span>
          <van-switch v-model="usePoints" size="20" />
        </div>
        <div v-if="usePoints" class="points-content">
          <span>可用{{ orderData?.pointes || 0 }}积分，最多可用{{ maxUsablePoints }}积分</span>
          <van-stepper v-model="usedPoints" :min="0" :max="maxUsablePoints" integer button-size="32" input-width="60px" />
        </div>
      </div>

      <!-- 价格明细 -->
      <div class="price-section">
        <div class="price-row">
          <span>商品金额</span>
          <span>¥{{ formatPrice(orderData?.totalAmount || 0) }}</span>
        </div>
        <div class="price-row">
          <span>
            运费
            <span v-if="freightDetail?.freeShipping" class="freight-free-tag">免运费</span>
          </span>
          <span>¥{{ formatPrice(orderData?.freightAmount || 0) }}</span>
        </div>
        <div
          v-if="freightDetail && !freightDetail.freeShipping && freightDetail.nextFreeThreshold"
          class="freight-tip"
        >
          再买 ¥{{ formatPrice(freightDetail.nextFreeThreshold) }} 即可免运费
        </div>
        <div v-if="freightDetail?.items?.length" class="freight-detail">
          <div v-for="item in freightDetail.items" :key="item.freightId" class="freight-detail-row">
            <span class="freight-detail-name">
              {{ item.templateName }}
              <template v-if="item.chargeType === 1">（{{ item.quantity }}件）</template>
              <template v-else-if="item.weight > 0">（{{ item.weight }}kg）</template>
            </span>
            <span>{{ item.freeShipping ? '免运费' : `¥${formatPrice(item.amount)}` }}</span>
          </div>
        </div>
        <div v-if="discountAmount > 0" class="price-row">
          <span>优惠</span>
          <span class="discount">-¥{{ formatPrice(discountAmount) }}</span>
        </div>
      </div>

      <!-- 提交订单栏 -->
      <div class="submit-bar">
        <div class="total">
          <span>合计:</span>
          <span class="total-price">¥{{ formatPrice(payAmount) }}</span>
        </div>
        <van-button type="primary" round :loading="submitting" :disabled="submitting" loading-text="提交中..." @click="onSubmit">提交订单</van-button>
      </div>
    </div>

    <!-- 生成订单加载遮罩，防止重复提交和页面操作 -->
    <van-overlay :show="submitting" :z-index="9999" class-name="order-submit-overlay">
      <div class="order-submit-loading" @click.stop>
        <van-loading size="32px" color="#fff" />
        <span>正在生成订单，请稍候...</span>
      </div>
    </van-overlay>

    <!-- 地址选择弹窗 -->
    <van-popup v-model:show="showAddressPicker" position="bottom" round>
      <van-picker
        :columns="addressList"
        title="选择收货地址"
        @confirm="onAddressConfirm"
        @cancel="showAddressPicker = false"
      />
    </van-popup>

    <!-- 优惠券选择弹窗 -->
    <van-popup v-model:show="showCouponPicker" position="bottom" round :style="{ maxHeight: '60vh' }">
      <div class="coupon-popup">
        <div class="coupon-popup-header">
          <span class="coupon-popup-title">选择优惠券</span>
          <van-icon name="cross" @click="showCouponPicker = false" />
        </div>
        <div class="coupon-list">
          <div
            v-for="coupon in orderData?.couponDTOList || []"
            :key="coupon.id"
            class="coupon-item"
            :class="{
              selected: selectedCouponId === coupon.id,
              disabled: !isCouponEligible(coupon)
            }"
            @click="onSelectCoupon(coupon)"
          >
            <div class="coupon-amount">¥{{ formatPrice(coupon.amount) }}</div>
            <div class="coupon-info">
              <div class="coupon-name">{{ coupon.name }}</div>
              <div class="coupon-desc">
                {{ Number(coupon.useThreshold) > 0 ? `满¥${formatPrice(coupon.useThreshold)}可用` : '无门槛' }}
              </div>
            </div>
            <van-icon v-if="selectedCouponId === coupon.id" name="checked" color="#ff5000" />
            <span v-else-if="!isCouponEligible(coupon)" class="coupon-disabled-tag">未满门槛</span>
          </div>
          <div
            v-if="!orderData?.couponDTOList?.length"
            class="coupon-empty"
          >
            暂无可用优惠券
          </div>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import { orderApi } from '@/api'
import NavBar from '@/components/common/NavBar.vue'
import { appBack } from '@/utils/navigation'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const submitting = ref(false)
const orderData = ref(null)
const idempotencyKey = (typeof crypto !== 'undefined' && crypto.randomUUID)
  ? crypto.randomUUID()
  : `${Date.now()}-${Math.random().toString(36).slice(2)}-${Math.random().toString(36).slice(2)}`
const addressList = ref([])
const selectedAddressId = ref(null)
const selectedCouponId = ref(null)
const selectedCoupon = ref(null)
const showAddressPicker = ref(false)
const showCouponPicker = ref(false)

// 积分相关
const usePoints = ref(false)
const usedPoints = ref(0)

const freightDetail = computed(() => orderData.value?.freightDetail || null)

// 最大可用积分 = 商品金额的5%
const maxUsablePoints = computed(() => {
  const totalAmount = orderData.value?.totalAmount || 0
  const maxPoints = Math.floor(totalAmount * 0.05)
  const userPoints = orderData.value?.pointes || 0
  return Math.min(maxPoints, userPoints)
})

const payAmount = computed(() => {
  const baseAmount = (orderData.value?.payAmount || 0) - (selectedCoupon.value?.amount || 0)
  return Math.max(0, baseAmount - usedPoints.value)
})

const discountAmount = computed(() => {
  return (selectedCoupon.value?.amount || 0) + usedPoints.value
})

const formatPrice = (price) => {
  // 后端返回的BigDecimal已经是元为单位的金额，不需要除以100
  return Number(price).toFixed(2)
}

// 判断优惠券是否满足当前订单金额门槛
const isCouponEligible = (coupon) => {
  if (!coupon) return false
  const threshold = Number(coupon.useThreshold || 0)
  const goodsTotal = Number(orderData.value?.totalAmount || 0)
  return goodsTotal >= threshold
}

// 当前订单可用优惠券（满足使用门槛）
const usableCouponList = computed(() => {
  return (orderData.value?.couponDTOList || []).filter(coupon => isCouponEligible(coupon))
})

// 订单金额或优惠券数据变化时，若已选优惠券不再满足门槛则自动取消
watch(
  () => [orderData.value?.totalAmount, orderData.value?.couponDTOList],
  () => {
    if (selectedCoupon.value && !isCouponEligible(selectedCoupon.value)) {
      selectedCoupon.value = null
      selectedCouponId.value = null
    }
  }
)

const fetchOrderData = async (addressId = null, silent = false) => {
  if (!silent) loading.value = true
  try {
    // 判断是购物车购买还是单独购买
    const cartIdsStr = route.query.cartIds
    const skuId = route.query.skuId ? Number(route.query.skuId) : null
    const skuCode = route.query.skuCode || ''
    const productId = route.query.productId ? Number(route.query.productId) : null
    const specs = route.query.specs || ''
    const quantity = route.query.quantity ? Number(route.query.quantity) : 1
    const flashPromotionId = route.query.flashPromotionId ? Number(route.query.flashPromotionId) : null
    const flashPromotionSessionId = route.query.flashPromotionSessionId ? Number(route.query.flashPromotionSessionId) : null
    const addressParams = addressId ? { addressId } : {}

    let data
    if (cartIdsStr) {
      // 购物车购买：传递 cartIds 作为查询参数
      const cartIds = cartIdsStr.split(',').map(Number)
      data = await orderApi.getConfirmOrder(null, {
        params: { cartIds, ...addressParams }
      })
    } else if (skuId) {
      // 单独购买：传递 cartDTO 作为请求体
      data = await orderApi.getConfirmOrder({
        skuId,
        skuCode,
        productId,
        specs,
        quantity
      }, {
        params: { flashPromotionId, flashPromotionSessionId, ...addressParams }
      })
    } else {
      showToast('参数错误')
      return
    }

    const prevCouponId = selectedCouponId.value
    orderData.value = data
    // 地址切换可能改变运费，保留用户已选优惠券（若不满足门槛则自动取消）
    if (prevCouponId) {
      const coupon = (data?.couponDTOList || []).find(item => item.id === prevCouponId)
      if (coupon && isCouponEligible(coupon)) {
        selectedCouponId.value = coupon.id
        selectedCoupon.value = coupon
      } else {
        selectedCouponId.value = null
        selectedCoupon.value = null
      }
    }

    if (data?.address) {
      selectedAddressId.value = data.address.id
    }
  } catch (error) {
    console.error('获取订单信息失败', error)
    if (!silent) {
      showToast('获取订单信息失败')
    }
  } finally {
    if (!silent) loading.value = false
  }
}

// 监听 orderData 变化，更新地址列表和当前选中地址
watch(() => orderData.value?.memberAddressDTOList, (list) => {
  if (list && list.length > 0) {
    addressList.value = list.map(item => ({
      text: `${item.userName} ${item.phone} ${item.province}${item.city}${item.region} ${item.detailAddress}`,
      value: item.id
    }))
  } else {
    addressList.value = []
  }
}, { immediate: true })

// 监听 orderData 变化，更新默认选中地址
watch(() => orderData.value?.address, (address) => {
  if (address) {
    selectedAddressId.value = address.id
  }
}, { immediate: true })

const onAddressConfirm = async ({ selectedOptions }) => {
  const selectedId = selectedOptions[0]?.value
  selectedAddressId.value = selectedId
  showAddressPicker.value = false
  // 切换地址后重新询价，按收货地区重算运费
  await fetchOrderData(selectedId, true)
}

const onSelectCoupon = (coupon) => {
  if (!isCouponEligible(coupon)) {
    const threshold = Number(coupon?.useThreshold || 0)
    showToast(`订单金额满¥${formatPrice(threshold)}才可使用该优惠券`)
    return
  }
  if (selectedCouponId.value === coupon.id) {
    // 取消选择
    selectedCouponId.value = null
    selectedCoupon.value = null
  } else {
    selectedCouponId.value = coupon.id
    selectedCoupon.value = coupon
  }
  showCouponPicker.value = false
}

const onSubmit = async () => {
  if (submitting.value) {
    return
  }
  if (!selectedAddressId.value) {
    showToast('请选择收货地址')
    return
  }
  if (selectedCoupon.value && !isCouponEligible(selectedCoupon.value)) {
    showToast(`订单金额满¥${formatPrice(selectedCoupon.value.useThreshold)}才可使用该优惠券`)
    return
  }

  submitting.value = true
  try {
    const cartIds = route.query.cartIds?.split(',').map(Number)
    const skuId = route.query.skuId ? Number(route.query.skuId) : null

    const result = await orderApi.generateOrder({
      userAddressId: selectedAddressId.value,
      couponId: selectedCouponId.value,
      cartIds,
      skuId,
      specs: route.query.specs,
      quantity: route.query.quantity ? Number(route.query.quantity) : 1,
      useIntegration: usePoints.value ? usedPoints.value : null,
      flashPromotionId: route.query.flashPromotionId ? Number(route.query.flashPromotionId) : null,
      flashPromotionSessionId: route.query.flashPromotionSessionId ? Number(route.query.flashPromotionSessionId) : null,
      idempotencyKey
    })

    showToast({ type: 'success', message: '订单创建成功' })

    // 跳转到订单详情页
    const orderId = result?.order?.id
    if (orderId) {
      router.replace(`/order/detail/${orderId}`)
    } else {
      showToast('获取订单ID失败')
    }
  } catch (error) {
    console.error('提交订单失败', error)
  } finally {
    submitting.value = false
  }
}

// 监听积分开关，关闭时清零
watch(usePoints, (val) => {
  if (!val) {
    usedPoints.value = 0
  }
})

onMounted(() => {
  fetchOrderData()
})
</script>

<style scoped>
.order-confirm-page {
  min-height: 100vh;
  background: var(--bg);
  padding-bottom: 60px;
}

.loading {
  display: flex;
  justify-content: center;
  padding: 40px;
}

.address-section {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px;
  background: #fff;
  margin-bottom: 8px;
  cursor: pointer;
}

.address-info {
  flex: 1;
}

.address-user {
  font-size: 16px;
  font-weight: 500;
  margin-bottom: 4px;
}

.address-user span {
  margin-left: 12px;
  font-size: 14px;
  font-weight: normal;
  color: #666;
}

.address-detail {
  font-size: 14px;
  color: #666;
}

.no-address {
  flex: 1;
  display: flex;
  justify-content: space-between;
  align-items: center;
  color: #999;
}

.goods-section {
  background: #fff;
  padding: 16px;
  margin-bottom: 8px;
}

.section-title {
  font-size: 16px;
  font-weight: 500;
  margin-bottom: 12px;
}

.goods-item {
  display: flex;
  gap: 12px;
  padding: 12px 0;
}

.goods-item:not(:last-child) {
  border-bottom: 1px solid var(--bg);
}

.goods-item img {
  width: 80px;
  height: 80px;
  object-fit: cover;
  border-radius: 4px;
}

.goods-info {
  flex: 1;
}

.goods-name {
  font-size: 14px;
  color: #1a1a1a;
  margin-bottom: 4px;
}

.goods-specs {
  font-size: 12px;
  color: #999;
  margin-bottom: 8px;
}

.goods-price-row {
  display: flex;
  justify-content: space-between;
}

.goods-price {
  font-size: 16px;
  font-weight: bold;
  color: var(--brand);
}

.goods-quantity {
  font-size: 14px;
  color: #999;
}

.coupon-section {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  background: #fff;
  margin-bottom: 8px;
  cursor: pointer;
}

.coupon-value {
  display: flex;
  align-items: center;
  gap: 4px;
  color: var(--brand);
}

.coupon-value .placeholder {
  color: #999;
}

.points-section {
  background: #fff;
  padding: 16px;
  margin-bottom: 8px;
}

.points-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.points-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 12px;
  font-size: 13px;
  color: #666;
}

.price-section {
  background: #fff;
  padding: 16px;
  margin-bottom: 8px;
}

.price-row {
  display: flex;
  justify-content: space-between;
  padding: 8px 0;
}

.price-row .discount {
  color: var(--brand);
}

.freight-free-tag {
  margin-left: 6px;
  padding: 1px 6px;
  font-size: 11px;
  color: #07c160;
  background: rgba(7, 193, 96, 0.12);
  border-radius: 8px;
}

.freight-tip {
  padding: 0 0 6px;
  font-size: 12px;
  color: var(--brand);
}

.freight-detail {
  padding: 4px 0 2px;
  border-top: 1px dashed #f0f0f0;
}

.freight-detail-row {
  display: flex;
  justify-content: space-between;
  padding: 2px 0;
  font-size: 12px;
  color: var(--ink-3);
}

.freight-detail-name {
  flex: 1;
  min-width: 0;
  margin-right: 12px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.submit-bar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  background: #fff;
  border-top: 1px solid #eee;
}

.total {
  font-size: 14px;
}

.total-price {
  font-size: 20px;
  font-weight: bold;
  color: var(--brand);
  margin-left: 8px;
}

/* 优惠券弹窗 */
.coupon-popup {
  padding: 16px;
}

.coupon-popup-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.coupon-popup-title {
  font-size: 16px;
  font-weight: 500;
}

.coupon-list {
  max-height: 40vh;
  overflow-y: auto;
}

.coupon-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  background: #fff8f0;
  border: 1px solid #ffdec4;
  border-radius: 8px;
  margin-bottom: 8px;
  cursor: pointer;
}

.coupon-item.selected {
  border-color: var(--brand);
  background: #fff0e6;
}

.coupon-item.disabled {
  opacity: 0.55;
}

.coupon-disabled-tag {
  font-size: 12px;
  color: #969799;
  white-space: nowrap;
}

.coupon-amount {
  font-size: 20px;
  font-weight: bold;
  color: var(--brand);
  min-width: 60px;
}

.coupon-info {
  flex: 1;
}

.coupon-name {
  font-size: 14px;
  color: #333;
  margin-bottom: 4px;
}

.coupon-desc {
  font-size: 12px;
  color: #999;
}

.coupon-empty {
  text-align: center;
  padding: 40px;
  color: #999;
}

/* ========== 底部提交栏优化 ========== */
.order-confirm-page { padding-bottom: 84px; }
.submit-bar { padding: 10px 16px calc(10px + env(safe-area-inset-bottom)); background: rgba(255, 255, 255, 0.94); backdrop-filter: saturate(180%) blur(18px); -webkit-backdrop-filter: saturate(180%) blur(18px); border-top: none; box-shadow: 0 -6px 20px rgba(23, 24, 40, 0.08); }
.submit-bar :deep(.van-button) { height: 40px; border-radius: 20px; padding: 0 22px; }
.total-price { font-weight: 800; font-family: var(--font-num); }
.address-section, .goods-section { border-radius: var(--radius-md); }
.order-submit-overlay { display: flex; align-items: center; justify-content: center; background: rgba(15, 17, 28, 0.55); }
.order-submit-loading { display: flex; flex-direction: column; align-items: center; gap: 14px; padding: 28px 34px; border-radius: 18px; background: rgba(24, 26, 42, 0.92); color: #fff; font-size: 14px; font-weight: 500; box-shadow: 0 16px 40px rgba(0, 0, 0, 0.28); }

</style>
