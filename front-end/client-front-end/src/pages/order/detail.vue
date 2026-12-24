<template>
  <div class="order-detail-page">
    <NavBar title="订单详情" :left-arrow="true" @click-left="appBack()" />

    <div v-if="loading" class="loading">
      <van-loading size="24px">加载中...</van-loading>
    </div>

    <div v-else-if="order" class="detail-content">
      <!-- 订单状态 -->
      <div class="status-section">
        <div class="status-icon">
          <van-icon
            :name="getStatusIcon(order.status)"
            :color="getStatusColor(order.status)"
            size="48"
          />
        </div>
        <div class="status-text">{{ getStatusText(order.status) }}</div>
        <div v-if="order.status === 0" class="status-tip">请尽快完成支付</div>
        <div v-if="order.status === 1" class="status-tip">商品将尽快发货</div>
        <div v-if="order.status === 2" class="status-tip">请确认收货</div>
      </div>

      <!-- 退货信息 -->
      <div v-if="order.orderReturnInfo" class="return-section">
        <div class="section-title">退货信息</div>
        <div class="info-row">
          <span>退货状态</span>
          <span class="return-status" :class="`return-status-${order.orderReturnInfo.status}`">
            {{ getReturnStatusText(order.orderReturnInfo.status) }}
          </span>
        </div>
        <div v-if="order.orderReturnInfo.reason" class="return-row">
          <span class="return-label">退货原因</span>
          <span class="return-value">{{ order.orderReturnInfo.reason }}</span>
        </div>
        <div v-if="order.orderReturnInfo.description" class="return-row">
          <span class="return-label">详细描述</span>
          <span class="return-value">{{ order.orderReturnInfo.description }}</span>
        </div>
        <div v-if="order.orderReturnInfo.handleNote" class="return-row">
          <span class="return-label">处理备注</span>
          <span class="return-value">{{ order.orderReturnInfo.handleNote }}</span>
        </div>
      </div>

      <!-- 收货地址 -->
      <div class="address-section">
        <div class="address-user">
          {{ order.receiverName }}
          <span>{{ order.receiverPhone }}</span>
        </div>
        <div class="address-detail">
          {{ order.receiverProvince }}{{ order.receiverCity }}{{ order.receiverRegion }}{{ order.receiverDetailAddress }}
        </div>
      </div>

      <!-- 商品列表 -->
      <div class="goods-section">
        <div class="section-title">商品信息</div>
        <div
          v-for="item in order.orderItemList || []"
          :key="item.id"
          class="goods-item"
          @click="goProduct(item.productId)"
        >
          <img :src="item.cover" :alt="item.productName" />
          <div class="goods-info">
            <div class="goods-name">{{ item.productName }}</div>
            <div class="goods-specs">{{ item.specs }}</div>
            <div class="goods-price-row">
              <span class="goods-price">¥{{ formatPrice(item.amount) }}</span>
              <span class="goods-quantity">x{{ item.quantity }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 价格明细 -->
      <div class="price-section">
        <div class="price-row">
          <span>商品金额</span>
          <span>¥{{ formatPrice(order.totalAmount) }}</span>
        </div>
        <div class="price-row">
          <span>
            运费
            <span v-if="order.freightDetailInfo?.freeShipping" class="freight-free-tag">免运费</span>
          </span>
          <span>¥{{ formatPrice(order.freightAmount || 0) }}</span>
        </div>
        <div v-if="order.freightDetailInfo?.items?.length" class="freight-detail">
          <div
            v-for="item in order.freightDetailInfo.items"
            :key="item.freightId"
            class="freight-detail-row"
          >
            <span class="freight-detail-name">
              {{ item.templateName }}
              <template v-if="item.chargeType === 1">（{{ item.quantity }}件）</template>
              <template v-else-if="item.weight > 0">（{{ item.weight }}kg）</template>
            </span>
            <span>{{ item.freeShipping ? '免运费' : `¥${formatPrice(item.amount)}` }}</span>
          </div>
        </div>
        <div v-if="order.discountAmount" class="price-row">
          <span>优惠</span>
          <span class="discount">-¥{{ formatPrice(order.discountAmount) }}</span>
        </div>
        <div class="price-row total">
          <span>实付金额</span>
          <span class="total-price">¥{{ formatPrice(order.payAmount || order.totalAmount) }}</span>
        </div>
      </div>

      <!-- 物流信息 -->
      <div v-if="showLogistics" class="logistics-section">
        <div class="section-title">物流信息</div>
        <div v-if="!order.deliverySn && !logistics?.traces?.length" class="logistics-empty">
          暂无物流信息，商家发货后可在订单列表查询
        </div>
        <div v-if="order.deliveryCompany" class="info-row">
          <span>物流公司</span>
          <span>{{ order.deliveryCompany }}</span>
        </div>
        <div v-if="order.deliverySn" class="info-row">
          <span>物流单号</span>
          <span class="logistics-sn">
            {{ order.deliverySn }}
            <span class="copy-btn" @click="copyDeliverySn">复制</span>
          </span>
        </div>
        <div v-if="order.deliveryTime" class="info-row">
          <span>发货时间</span>
          <span>{{ formatTime(order.deliveryTime) }}</span>
        </div>
        <div v-if="logistics?.traces?.length" class="logistics-traces">
          <div v-for="(trace, index) in logistics.traces" :key="index" class="logistics-trace">
            <span class="trace-dot" :class="{ active: index === 0 }"></span>
            <div class="trace-content">
              <div class="trace-text">{{ trace.content }}</div>
              <div class="trace-time">{{ formatTime(trace.time) }}</div>
            </div>
          </div>
        </div>
      </div>

      <!-- 订单信息 -->
      <div class="info-section">
        <div class="section-title">订单信息</div>
        <div class="info-row">
          <span>订单编号</span>
          <span>{{ order.orderSn }}</span>
        </div>
        <div class="info-row">
          <span>创建时间</span>
          <span>{{ formatTime(order.createTime) }}</span>
        </div>
        <div v-if="order.payType" class="info-row">
          <span>支付方式</span>
          <span>{{ order.payType === 1 ? '支付宝' : '微信支付' }}</span>
        </div>
        <div v-if="order.tradeNo" class="info-row">
          <span>交易号</span>
          <span>{{ order.tradeNo }}</span>
        </div>
        <div v-if="order.payTime" class="info-row">
          <span>支付时间</span>
          <span>{{ formatTime(order.payTime) }}</span>
        </div>
      </div>

      <!-- 操作按钮 -->
      <div v-if="[0, 2, 3].includes(order.status)" class="actions">
        <van-button
          v-if="order.status === 0"
          type="danger"
          round
          block
          @click="onPay"
        >
          立即支付
        </van-button>
        <van-button
          v-if="order.status === 2"
          type="primary"
          round
          block
          @click="onConfirmReceived"
        >
          确认收货
        </van-button>
        <van-button
          v-if="order.status === 3"
          :type="isOrderCommented ? 'default' : 'warning'"
          round
          block
          :disabled="isOrderCommented"
          @click="onComment"
        >
          {{ isOrderCommented ? '已评价' : '去评价' }}
        </van-button>
        <van-button
          v-if="order.status === 0"
          plain
          round
          block
          @click="onCancel"
        >
          取消订单
        </van-button>
      </div>
    </div>

    <!-- 支付方式选择 -->
    <van-action-sheet
      v-model:show="showPaySheet"
      :actions="payActions"
      title="选择支付方式"
      cancel-text="取消"
      close-on-click-action
      @select="onPaySelect"
    />

    <van-overlay :show="paying" class-name="pay-overlay">
      <div class="pay-loading">
        <van-loading color="#fff" size="28px" />
        <span>正在拉起支付...</span>
      </div>
    </van-overlay>

    <!-- 评价弹窗 -->
    <van-popup v-model:show="showCommentDialog" round position="bottom" :style="{ padding: '20px' }">
      <div class="comment-dialog">
        <div class="comment-title">商品评价</div>

        <!-- 多商品选择 -->
        <div v-if="commentItems.length > 1" class="product-select">
          <div class="select-label">选择要评价的商品</div>
          <van-radio-group v-model="selectedProductIndex">
            <van-radio
              v-for="(item, index) in commentItems"
              :key="item.id"
              :name="index"
              class="product-radio"
            >
              <div class="radio-product">
                <img :src="item.cover" />
                <div class="radio-product-info">
                  <div class="radio-product-name">{{ item.productName }}</div>
                  <div class="radio-product-specs">{{ item.specs }}</div>
                </div>
              </div>
            </van-radio>
          </van-radio-group>
        </div>

        <!-- 单商品显示 -->
        <div v-else-if="commentItems.length === 1" class="single-product">
          <img :src="commentItems[0].cover" />
          <div class="single-product-info">
            <div class="single-product-name">{{ commentItems[0].productName }}</div>
            <div class="single-product-specs">{{ commentItems[0].specs }}</div>
          </div>
        </div>

        <!-- 评分 -->
        <div class="star-section">
          <div class="star-label">商品评分</div>
          <van-rate v-model="commentForm.star" :size="24" color="#ffd21e" void-color="#eee" />
        </div>

        <!-- 评价内容 -->
        <div class="content-section">
          <van-field
            v-model="commentForm.content"
            type="textarea"
            placeholder="请输入评价内容"
            rows="4"
            maxlength="500"
            show-word-limit
            :rules="[{ required: true, message: '请输入评价内容' }]"
          />
        </div>

        <!-- 提交按钮 -->
        <div class="comment-actions">
          <van-button plain type="default" @click="showCommentDialog = false">取消</van-button>
          <van-button type="primary" @click="submitComment">提交评价</van-button>
        </div>
      </div>
    </van-popup>

    <LoadingOverlay :show="!!actionLoading" :text="actionLoading" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showConfirmDialog, showToast } from 'vant'
import { orderApi, paymentApi, productCommentApi } from '@/api'
import NavBar from '@/components/common/NavBar.vue'
import LoadingOverlay from '@/components/common/LoadingOverlay.vue'
import { appBack } from '@/utils/navigation'

const route = useRoute()
const router = useRouter()

const orderId = computed(() => Number(route.params.id))
const order = ref(null)
const logistics = ref(null)
const showLogistics = computed(() => {
  const current = order.value
  if (!current) return false
  return Boolean(
    current.deliverySn ||
    current.deliveryCompany ||
    current.deliveryTime ||
    logistics.value?.traces?.length ||
    [2, 3].includes(Number(current.status))
  )
})
const loading = ref(false)
const actionLoading = ref('')
const showPaySheet = ref(false)
const paying = ref(false)
const payActions = [
  { name: '支付宝支付', subname: '使用支付宝完成付款', value: 1 },
  { name: '微信支付', subname: '跳转微信H5收银台', value: 2 }
]

// 评价相关状态
const showCommentDialog = ref(false)
const selectedProductIndex = ref(0)
const commentForm = ref({
  star: 5,
  content: ''
})

// 当前订单已评价的商品id
const commentedProductIds = ref([])

const isProductCommented = (productId) => {
  return commentedProductIds.value.some(id => Number(id) === Number(productId))
}

const isOrderCommented = computed(() => {
  const items = order.value?.orderItemList || []
  if (!items.length) return false
  return items.every(item => isProductCommented(item.productId))
})

// 当前订单中尚未评价的商品项
const commentItems = computed(() => {
  return (order.value?.orderItemList || []).filter(
    item => !isProductCommented(item.productId)
  )
})

// 当前选中的商品项
const selectedProductItem = computed(() => {
  return commentItems.value[selectedProductIndex.value] || null
})

const fetchCommentedProductIds = async (orderData) => {
  commentedProductIds.value = []
  if (!orderData || Number(orderData.status) !== 3) return
  try {
    const ids = await productCommentApi.getCommentedProductIds(orderData.id)
    commentedProductIds.value = Array.isArray(ids) ? ids : []
  } catch (error) {
    console.warn('获取评价状态失败', error)
  }
}

const statusMap = {
  0: { text: '待付款', icon: 'clock-o', color: '#ff976a' },
  1: { text: '待发货', icon: 'logistics', color: '#1989fa' },
  2: { text: '已发货', icon: 'logistics', color: '#07c160' },
  3: { text: '已完成', icon: 'checked', color: '#07c160' },
  4: { text: '已关闭', icon: 'close', color: '#969799' },
  5: { text: '售后中', icon: 'service-o', color: '#ff976a' }
}

const getStatusText = (status) => {
  return statusMap[status]?.text || '未知'
}

const getStatusIcon = (status) => {
  return statusMap[status]?.icon || 'info-o'
}

const getStatusColor = (status) => {
  return statusMap[status]?.color || '#969799'
}

const returnStatusMap = {
  0: '待处理',
  1: '退货中',
  2: '已完成',
  3: '已拒绝'
}

const getReturnStatusText = (status) => {
  return returnStatusMap[Number(status)] || '未知'
}

const formatPrice = (price) => {
  return Number(price).toFixed(2)
}

const formatTime = (time) => {
  if (!time) return ''
  return new Date(time).toLocaleString('zh-CN')
}

const goProduct = (productId) => {
  if (!productId) return
  router.push(`/product/${productId}`)
}

const fetchOrderDetail = async () => {
  loading.value = true
  try {
    const data = await orderApi.getById(orderId.value)
    order.value = data
    fetchCommentedProductIds(data)
    logistics.value = null
    if (data?.deliverySn || [2, 3].includes(Number(data?.status))) {
      try {
        logistics.value = await orderApi.getLogistics(orderId.value)
      } catch (error) {
        console.warn('获取物流信息失败', error)
      }
    }
  } catch (error) {
    console.error('获取订单详情失败', error)
    showToast('获取订单详情失败')
  } finally {
    loading.value = false
  }
}

const copyDeliverySn = async () => {
  const sn = order.value?.deliverySn
  if (!sn) return
  try {
    if (navigator.clipboard?.writeText) {
      await navigator.clipboard.writeText(sn)
    } else {
      const input = document.createElement('textarea')
      input.value = sn
      document.body.appendChild(input)
      input.select()
      document.execCommand('copy')
      document.body.removeChild(input)
    }
    showToast('物流单号已复制')
  } catch (error) {
    showToast('复制失败，请手动复制')
  }
}

const getPendingPayType = () => {
  const raw = sessionStorage.getItem(`pending_pay_${orderId.value}`)
  return raw ? Number(raw) : null
}

const submitAlipayForm = (html) => {
  const doc = new DOMParser().parseFromString(html, 'text/html')
  const sourceForm = doc.querySelector('form')
  if (!sourceForm) {
    throw new Error('支付宝支付表单生成失败')
  }
  const form = document.createElement('form')
  form.method = sourceForm.getAttribute('method') || 'post'
  form.action = sourceForm.getAttribute('action') || ''
  form.style.display = 'none'
  sourceForm.querySelectorAll('input').forEach(input => {
    const hidden = document.createElement('input')
    hidden.type = 'hidden'
    hidden.name = input.getAttribute('name') || ''
    hidden.value = input.getAttribute('value') || ''
    form.appendChild(hidden)
  })
  document.body.appendChild(form)
  form.submit()
}

const startPay = async (payType) => {
  paying.value = true
  try {
    const result = await paymentApi.create({
      orderId: orderId.value,
      payType,
      scene: window.innerWidth >= 768 ? 'PC' : 'MOBILE'
    })
    sessionStorage.setItem(`pending_pay_${orderId.value}`, String(payType))
    if (result?.payForm) {
      submitAlipayForm(result.payForm)
    } else if (result?.payUrl) {
      window.location.href = result.payUrl
    } else {
      paying.value = false
      showToast('支付参数异常，请重试')
    }
  } catch (error) {
    paying.value = false
    console.error('创建支付失败', error)
    showToast(error.message || '创建支付失败，请重试')
  }
}

const onPay = () => {
  showPaySheet.value = true
}

const onPaySelect = (action) => {
  if (!action?.value) return
  startPay(Number(action.value))
}

const onConfirmReceived = async () => {
  if (actionLoading.value) return
  try {
    await showConfirmDialog({
      title: '确认收货',
      message: '确认已收到商品吗？'
    })
  } catch {
    return
  }
  actionLoading.value = '正在确认收货...'
  try {
    await orderApi.confirmReceived(orderId.value)
    showToast({ type: 'success', message: '已确认收货' })
    await fetchOrderDetail()
  } catch (error) {
    console.error('确认收货失败', error)
  } finally {
    actionLoading.value = ''
  }
}

const onCancel = async () => {
  if (actionLoading.value) return
  try {
    await showConfirmDialog({
      title: '确认取消',
      message: '确定要取消这个订单吗？'
    })
  } catch {
    return
  }
  actionLoading.value = '正在取消订单...'
  try {
    await orderApi.cancelOrder(orderId.value)
    showToast({ type: 'success', message: '订单已取消' })
    await fetchOrderDetail()
  } catch (error) {
    console.error('取消订单失败', error)
  } finally {
    actionLoading.value = ''
  }
}

// 打开评价弹窗
const onComment = () => {
  if (!commentItems.value.length) {
    showToast('该订单已评价')
    return
  }
  selectedProductIndex.value = 0
  commentForm.value = {
    star: 5,
    content: ''
  }
  showCommentDialog.value = true
}

// 提交评价
const submitComment = async () => {
  if (!commentForm.value.content.trim()) {
    showToast('请输入评价内容')
    return
  }

  if (commentForm.value.star < 1 || commentForm.value.star > 5) {
    showToast('请选择评分')
    return
  }

  if (actionLoading.value) return
  actionLoading.value = '正在提交评价...'
  try {
    const item = selectedProductItem.value
    await productCommentApi.add({
      productId: item.productId,
      skuValue: item.specs || '',
      star: commentForm.value.star,
      content: commentForm.value.content,
      orderId: order.value.id
    })
    showToast({ type: 'success', message: '评价成功' })
    showCommentDialog.value = false
    await fetchCommentedProductIds(order.value)
  } catch (error) {
    console.error('评价失败', error)
    showToast(error.message || '评价失败，请重试')
  } finally {
    actionLoading.value = ''
  }
}

const syncPaymentStatus = async () => {
  const pendingPayType = getPendingPayType()
  const payResult = route.query.payResult
  if (!payResult && (!pendingPayType || order.value?.status !== 0)) {
    return
  }
  try {
    const status = await paymentApi.status(orderId.value, pendingPayType || undefined)
    if (status?.paid) {
      sessionStorage.removeItem(`pending_pay_${orderId.value}`)
      if (payResult === 'success') {
        showToast({ type: 'success', message: '支付成功' })
      }
      if (order.value?.status === 0) {
        await fetchOrderDetail()
      }
    } else if (payResult === 'success') {
      showToast('支付结果确认中，请稍后刷新')
    }
  } catch (error) {
    console.warn('同步支付状态失败', error)
  } finally {
    if (payResult) {
      router.replace({ path: route.path })
    }
  }
}

const onWindowFocus = () => {
  if (order.value?.status === 0 && getPendingPayType()) {
    syncPaymentStatus()
  }
}

onMounted(async () => {
  await fetchOrderDetail()
  if (order.value && order.value.status !== 0) {
    sessionStorage.removeItem(`pending_pay_${orderId.value}`)
  }
  await syncPaymentStatus()
  window.addEventListener('focus', onWindowFocus)
})

onUnmounted(() => {
  window.removeEventListener('focus', onWindowFocus)
})
</script>

<style scoped>
.order-detail-page {
  min-height: 100vh;
  background: var(--bg);
}

.loading {
  display: flex;
  justify-content: center;
  padding: 40px;
}

.status-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 32px 16px;
  background: #fff;
  color: #1a1a1a;
}

.status-text {
  font-size: 18px;
  font-weight: bold;
  margin-top: 12px;
}

.status-tip {
  font-size: 14px;
  margin-top: 8px;
  opacity: 0.8;
}

.address-section {
  background: #fff;
  padding: 16px;
  margin-bottom: 8px;
}

.address-user {
  font-size: 16px;
  font-weight: 500;
  margin-bottom: 8px;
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

.goods-section,
.price-section,
.info-section,
.return-section {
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
  cursor: pointer;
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

.price-row {
  display: flex;
  justify-content: space-between;
  padding: 8px 0;
}

.price-row.discount {
  color: var(--brand);
}

.price-row.total {
  border-top: 1px solid #eee;
  padding-top: 16px;
  margin-top: 8px;
}

.total-price {
  font-size: 18px;
  font-weight: bold;
  color: var(--brand);
}

.info-row {
  display: flex;
  justify-content: space-between;
  padding: 8px 0;
  font-size: 14px;
}

.info-row span:first-child {
  color: #999;
}

.actions {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 12px 16px;
  background: #fff;
  border-top: 1px solid #eee;
  display: flex;
  gap: 8px;
}

/* 评价弹窗样式 */
.comment-dialog {
  width: 100%;
  max-width: 400px;
}

.comment-title {
  font-size: 18px;
  font-weight: bold;
  text-align: center;
  margin-bottom: 16px;
}

.product-select {
  margin-bottom: 16px;
}

.select-label {
  font-size: 14px;
  color: #666;
  margin-bottom: 8px;
}

.product-radio {
  padding: 8px 0;
  border-bottom: 1px solid var(--bg);
}

.radio-product {
  display: flex;
  gap: 12px;
  margin-left: 24px;
}

.radio-product img {
  width: 50px;
  height: 50px;
  object-fit: cover;
  border-radius: 4px;
}

.radio-product-info {
  flex: 1;
}

.radio-product-name {
  font-size: 14px;
  color: #1a1a1a;
  margin-bottom: 4px;
}

.radio-product-specs {
  font-size: 12px;
  color: #999;
}

.single-product {
  display: flex;
  gap: 12px;
  padding: 12px;
  background: var(--bg);
  border-radius: 8px;
  margin-bottom: 16px;
}

.single-product img {
  width: 60px;
  height: 60px;
  object-fit: cover;
  border-radius: 4px;
}

.single-product-info {
  flex: 1;
}

.single-product-name {
  font-size: 14px;
  color: #1a1a1a;
  margin-bottom: 4px;
}

.single-product-specs {
  font-size: 12px;
  color: #999;
}

.star-section {
  margin-bottom: 16px;
}

.star-label {
  font-size: 14px;
  color: #666;
  margin-bottom: 8px;
}

.content-section {
  margin-bottom: 16px;
}

.comment-actions {
  display: flex;
  gap: 12px;
}

.comment-actions .van-button {
  flex: 1;
}

/* ========== 视觉修复与现代化 ========== */
.order-detail-page { padding-bottom: 84px; }
.status-section { margin: 12px; padding: 26px 16px; border-radius: var(--radius-lg); background: linear-gradient(160deg, #fff6f0 0%, #fff 75%); box-shadow: var(--shadow-card); }
.status-text { font-weight: 700; color: var(--ink-1); }
.address-section, .goods-section, .price-section, .info-section, .return-section, .logistics-section { margin: 10px 12px; border-radius: var(--radius-md); box-shadow: var(--shadow-card); }
.return-row { display: flex; justify-content: space-between; gap: 16px; padding: 8px 0; font-size: 14px; }
.return-label { flex-shrink: 0; color: #999; }
.return-value { flex: 1; min-width: 0; color: var(--ink-1); text-align: right; word-break: break-word; }
.return-status { font-weight: 600; }
.return-status-0 { color: #ff976a; }
.return-status-1 { color: var(--brand); }
.return-status-2 { color: #07c160; }
.return-status-3 { color: #969799; }
.logistics-section { background: var(--surface); padding: 16px; }
.logistics-sn { display: inline-flex; align-items: center; gap: 8px; }
.copy-btn { padding: 1px 8px; font-size: 11px; color: var(--brand); border: 1px solid rgba(255, 77, 79, 0.35); border-radius: 10px; cursor: pointer; }
.logistics-empty { padding: 6px 0; font-size: 13px; color: var(--ink-3); }
.logistics-traces { margin-top: 12px; padding-top: 12px; border-top: 1px solid #f2f3f7; }
.logistics-trace { display: flex; gap: 10px; padding: 6px 0; }
.trace-dot { flex-shrink: 0; width: 8px; height: 8px; margin-top: 6px; border-radius: 50%; background: #d8dae3; }
.trace-dot.active { background: var(--brand); box-shadow: 0 0 0 3px rgba(255, 77, 79, 0.15); }
.trace-content { flex: 1; min-width: 0; }
.trace-text { font-size: 13px; color: var(--ink-1); line-height: 1.5; }
.trace-time { margin-top: 2px; font-size: 11px; color: var(--ink-3); }
.freight-free-tag { margin-left: 6px; padding: 1px 6px; font-size: 11px; color: #07c160; background: rgba(7, 193, 96, 0.12); border-radius: 8px; }
.freight-detail { padding: 2px 0 6px; border-bottom: 1px dashed #f0f0f0; margin-bottom: 6px; }
.freight-detail-row { display: flex; justify-content: space-between; padding: 2px 0; font-size: 12px; color: var(--ink-3); }
.freight-detail-name { flex: 1; min-width: 0; margin-right: 12px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.section-title { font-weight: 700; color: var(--ink-1); }
.goods-item img { flex-shrink: 0; width: 78px; height: 78px; border-radius: 12px; background: #f1f2f6; }
.goods-name { font-weight: 600; color: var(--ink-1); }
.goods-price { font-weight: 700; color: var(--brand); font-family: var(--font-num); }
.total-price { font-weight: 800; color: var(--brand); font-family: var(--font-num); }
.actions { padding: 10px 16px calc(10px + env(safe-area-inset-bottom)); background: rgba(255, 255, 255, 0.94); backdrop-filter: saturate(180%) blur(18px); -webkit-backdrop-filter: saturate(180%) blur(18px); border-top: none; box-shadow: 0 -6px 20px rgba(23, 24, 40, 0.08); }
.actions:empty { display: none; }
.actions :deep(.van-button) { height: 42px; border-radius: 21px; }
.pay-overlay { display: flex; align-items: center; justify-content: center; }
.pay-loading { display: flex; flex-direction: column; align-items: center; gap: 12px; padding: 24px 32px; border-radius: 16px; background: rgba(20, 22, 36, 0.82); color: #fff; font-size: 14px; }

</style>
