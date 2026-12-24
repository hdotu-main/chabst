<template>
  <div class="order-list-page">
    <NavBar title="我的订单" :left-arrow="true" @click-left="appBack()" />

    <!-- 订单状态Tab -->
    <van-tabs v-model:active="activeStatus" @change="onTabChange">
      <van-tab title="全部" :name="-1" />
      <van-tab title="待付款" :name="0" />
      <van-tab title="待发货" :name="1" />
      <van-tab title="已发货" :name="2" />
      <van-tab title="已完成" :name="3" />
      <van-tab title="已关闭" :name="4" />
    </van-tabs>

    <!-- 订单列表 -->
    <div class="order-list">
      <div v-if="loading" class="loading">
        <van-loading size="24px">加载中...</van-loading>
      </div>

      <div v-else-if="orderList.length === 0" class="empty">
        <Empty description="暂无订单" />
      </div>

      <div v-else class="order-cards">
        <div
          v-for="order in orderList"
          :key="order.id"
          class="order-item"
          @click="goOrderDetail(order.id)"
        >
          <div class="order-header">
            <span class="order-sn">订单号: {{ order.orderSn }}</span>
            <span class="order-status" :class="`status-${order.status}`">
              {{ getStatusText(order.status) }}
            </span>
          </div>

          <div
            v-for="item in order.orderItemList || []"
            :key="item.id"
            class="order-product"
          >
            <img :src="item.cover" :alt="item.productName" />
            <div class="product-info">
              <div class="product-name">{{ item.productName }}</div>
              <div class="product-specs">{{ item.specs }}</div>
              <div class="product-price-row">
                <span class="product-price">¥{{ formatPrice(item.amount) }}</span>
                <span class="product-quantity">x{{ item.quantity }}</span>
              </div>
            </div>
          </div>

          <div
            v-if="order.status === 2 || order.status === 3"
            class="order-logistics"
            @click.stop="goOrderDetail(order.id)"
          >
            <van-icon name="logistics" />
            <span v-if="order.deliverySn" class="order-logistics-text">
              {{ order.deliveryCompany || '物流单号' }} {{ order.deliverySn }}
            </span>
            <span v-else class="order-logistics-empty">暂无物流信息</span>
            <span class="order-logistics-link">查看物流 ›</span>
          </div>

          <div class="order-footer">
            <span class="order-total">
              共{{ getTotalQuantity(order) }}件 实付:
              <span>¥{{ formatPrice(order.payAmount || order.totalAmount) }}</span>
            </span>
          </div>

          <div class="order-actions">
            <van-button
              v-if="order.status === 0"
              size="small"
              @click.stop="onCancel(order.id)"
            >
              取消订单
            </van-button>
            <van-button
              v-if="order.status === 0"
              size="small"
              type="danger"
              @click.stop="onPay(order.id)"
            >
              立即支付
            </van-button>
            <van-button
              v-if="order.status === 2"
              size="small"
              type="primary"
              @click.stop="onConfirmReceived(order.id)"
            >
              确认收货
            </van-button>
            <van-button
              v-if="order.status === 3"
              size="small"
              :type="isOrderCommented(order) ? 'default' : 'warning'"
              :disabled="isOrderCommented(order)"
              @click.stop="onComment(order)"
            >
              {{ isOrderCommented(order) ? '已评价' : '去评价' }}
            </van-button>
            <van-button
              v-if="order.status === 1 || order.status === 2 || order.status === 3"
              size="small"
              @click.stop="onReturn(order)"
            >
              申请退货
            </van-button>
            <van-button
              v-if="order.status === 4"
              size="small"
              @click.stop="onDelete(order.id)"
            >
              删除订单
            </van-button>
          </div>
        </div>
      </div>
    </div>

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
import { ref, onMounted, computed, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { showConfirmDialog, showToast } from 'vant'
import { orderApi, productCommentApi } from '@/api'
import NavBar from '@/components/common/NavBar.vue'
import Empty from '@/components/common/Empty.vue'
import LoadingOverlay from '@/components/common/LoadingOverlay.vue'
import { appBack } from '@/utils/navigation'

const router = useRouter()
const route = useRoute()

// 从路由参数读取状态，如果没有则默认为-1（全部）
const parseStatusQuery = () => {
  const raw = route.query.status
  if (raw === undefined || raw === null || raw === '') return -1
  const num = Number(raw)
  return Number.isNaN(num) ? -1 : num
}
const activeStatus = ref(parseStatusQuery())
const orderList = ref([])
const loading = ref(false)
const actionLoading = ref('')
const currentPage = ref(1)

// 评价相关状态
const showCommentDialog = ref(false)
const currentOrder = ref(null)
const selectedProductIndex = ref(0)
const commentForm = ref({
  productId: null,
  skuValue: '',
  star: 5,
  content: ''
})

// 各订单已评价的商品id映射：{ [orderId]: productId[] }
const commentedMap = ref({})

const getCommentedIds = (orderId) => commentedMap.value[orderId] || []

const isProductCommented = (orderId, productId) => {
  return getCommentedIds(orderId).some(id => Number(id) === Number(productId))
}

// 订单内所有商品都已评价
const isOrderCommented = (order) => {
  const items = order?.orderItemList || []
  if (!items.length) return false
  return items.every(item => isProductCommented(order.id, item.productId))
}

// 当前订单中尚未评价的商品项
const commentItems = computed(() => {
  if (!currentOrder.value) return []
  return (currentOrder.value.orderItemList || []).filter(
    item => !isProductCommented(currentOrder.value.id, item.productId)
  )
})

// 当前选中的商品项
const selectedProductItem = computed(() => {
  return commentItems.value[selectedProductIndex.value] || null
})

const fetchCommentedStatuses = async (orders) => {
  const targets = (orders || []).filter(order => order.status === 3)
  const entries = await Promise.all(
    targets.map(async (order) => {
      try {
        const ids = await productCommentApi.getCommentedProductIds(order.id)
        return [order.id, Array.isArray(ids) ? ids : []]
      } catch (error) {
        console.warn('获取评价状态失败', error)
        return [order.id, []]
      }
    })
  )
  commentedMap.value = Object.fromEntries(entries)
}

const statusMap = {
  0: '待付款',
  1: '待发货',
  2: '已发货',
  3: '已完成',
  4: '已关闭'
}

const getStatusText = (status) => {
  return statusMap[status] || '未知'
}

const formatPrice = (price) => {
  return Number(price).toFixed(2)
}

const getTotalQuantity = (order) => {
  return (order.orderItemList || []).reduce((sum, item) => sum + (item.quantity || 0), 0)
}

const fetchOrders = async () => {
  loading.value = true
  try {
    const params = {
      current: currentPage.value
    }
    if (activeStatus.value !== -1) {
      params.status = activeStatus.value
    }
    const data = await orderApi.pageByStatus(params)
    orderList.value = data || []
    commentedMap.value = {}
    fetchCommentedStatuses(orderList.value)
  } catch (error) {
    console.error('获取订单列表失败', error)
  } finally {
    loading.value = false
  }
}

const onTabChange = (name) => {
  const status = typeof name === 'number' ? name : activeStatus.value
  activeStatus.value = status
  // 将当前 tab 写入路由 query，进入详情返回后仍能恢复该 tab
  const targetStatus = status === -1 ? undefined : String(status)
  if (route.query.status !== targetStatus) {
    const nextQuery = { ...route.query }
    if (targetStatus === undefined) {
      delete nextQuery.status
    } else {
      nextQuery.status = targetStatus
    }
    router.replace({ path: route.path, query: nextQuery })
  }
  currentPage.value = 1
  orderList.value = []
  fetchOrders()
}

// 路由 query 的 status 变化时（如浏览器前进/后退）同步切换 tab
watch(() => route.query.status, () => {
  const next = parseStatusQuery()
  if (next !== activeStatus.value) {
    activeStatus.value = next
    currentPage.value = 1
    orderList.value = []
    fetchOrders()
  }
})

const goOrderDetail = (id) => {
  router.push(`/order/detail/${id}`)
}

const onCancel = async (id) => {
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
    await orderApi.cancelOrder(id)
    showToast({ type: 'success', message: '订单已取消' })
    await fetchOrders()
  } catch (error) {
    console.error('取消订单失败', error)
  } finally {
    actionLoading.value = ''
  }
}

const onPay = async (id) => {
  router.push(`/order/detail/${id}`)
}

const onConfirmReceived = async (id) => {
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
    await orderApi.confirmReceived(id)
    showToast({ type: 'success', message: '已确认收货' })
    await fetchOrders()
  } catch (error) {
    console.error('确认收货失败', error)
  } finally {
    actionLoading.value = ''
  }
}

const onDelete = async (id) => {
  if (actionLoading.value) return
  try {
    await showConfirmDialog({
      title: '确认删除',
      message: '确定要删除这个订单吗？'
    })
  } catch {
    return
  }
  actionLoading.value = '正在删除订单...'
  try {
    await orderApi.removeById(id)
    showToast({ type: 'success', message: '订单已删除' })
    await fetchOrders()
  } catch (error) {
    console.error('删除订单失败', error)
  } finally {
    actionLoading.value = ''
  }
}

const onReturn = (order) => {
  router.push({
    name: 'ReturnApply',
    query: { orderId: order.id }
  })
}

// 打开评价弹窗
const onComment = (order) => {
  const uncommented = (order.orderItemList || []).filter(
    item => !isProductCommented(order.id, item.productId)
  )
  if (!uncommented.length) {
    showToast('该订单已评价')
    return
  }
  currentOrder.value = order
  selectedProductIndex.value = 0
  commentForm.value = {
    productId: uncommented[0].productId,
    skuValue: uncommented[0].specs || '',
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
      orderId: currentOrder.value.id
    })
    showToast({ type: 'success', message: '评价成功' })
    showCommentDialog.value = false
    await fetchOrders()
  } catch (error) {
    console.error('评价失败', error)
    showToast(error.message || '评价失败，请重试')
  } finally {
    actionLoading.value = ''
  }
}

onMounted(() => {
  if (route.query.payResult === 'pending') {
    showToast('支付结果确认中，请稍后查看订单状态')
    router.replace({ path: route.path, query: route.query.status !== undefined ? { status: route.query.status } : {} })
  }
  fetchOrders()
})
</script>

<style scoped>
.order-list-page {
  min-height: 100vh;
  background: #eceef5;
  padding-bottom: 24px;
}

.loading {
  display: flex;
  justify-content: center;
  padding: 40px;
}

.empty {
  padding: 40px 0;
}

.order-list {
  padding: 16px;
}

.order-cards {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.order-item {
  background: var(--surface);
  border-radius: 18px;
  padding: 0;
  overflow: hidden;
  border: 1px solid rgba(23, 24, 40, 0.09);
  box-shadow: 0 10px 28px rgba(23, 24, 40, 0.12), 0 1px 3px rgba(23, 24, 40, 0.07);
}

.order-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 11px 14px;
  background: #f7f8fc;
  border-bottom: 1px solid var(--line);
}

.order-sn {
  font-size: 12px;
  color: var(--ink-3);
  letter-spacing: 0.2px;
}

.order-status {
  font-size: 12px;
  font-weight: 700;
  padding: 3px 10px;
  border-radius: 999px;
  line-height: 1.4;
}

.order-status.status-0 { color: #ff8a2a; background: #fff2e2; }
.order-status.status-1 { color: #3b82f6; background: #e8f1ff; }
.order-status.status-2 { color: #16a34a; background: #e6f8ee; }
.order-status.status-3 { color: #16a34a; background: #e6f8ee; }
.order-status.status-4 { color: #8c919e; background: #eef0f5; }

.order-logistics {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 9px 14px;
  font-size: 12px;
  color: var(--ink-2);
  background: #fafbfe;
  border-bottom: 1px solid var(--line);
}

.order-logistics .van-icon {
  color: var(--brand);
  font-size: 15px;
}

.order-logistics-text {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.order-logistics-empty {
  flex: 1;
  color: var(--ink-3);
}

.order-logistics-link {
  flex-shrink: 0;
  color: var(--brand);
}

.order-product {
  display: flex;
  gap: 12px;
  padding: 12px 14px;
  border-bottom: 1px solid var(--line);
}

.order-product img {
  width: 82px;
  height: 82px;
  object-fit: cover;
  border-radius: 12px;
  background: #f1f2f6;
  flex-shrink: 0;
}

.product-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.product-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-1);
  margin-bottom: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.product-specs {
  font-size: 12px;
  color: var(--ink-3);
  margin-bottom: 8px;
}

.product-price-row {
  display: flex;
  justify-content: space-between;
  margin-top: auto;
}

.product-price {
  font-size: 15px;
  font-weight: 800;
  color: var(--brand);
  font-family: var(--font-num);
}

.product-quantity {
  font-size: 12px;
  color: var(--ink-3);
}

.order-footer {
  padding: 12px 14px;
  text-align: right;
  background: #fafbfd;
}

.order-total {
  font-size: 13px;
  color: var(--ink-2);
}

.order-total span {
  font-size: 18px;
  font-weight: 800;
  color: var(--brand);
  font-family: var(--font-num);
}

.order-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding: 12px 14px;
  border-top: 1px solid var(--line);
}

.order-actions:empty {
  display: none;
}

.order-actions :deep(.van-button) {
  border-radius: 18px;
  padding: 0 14px;
}

/* 评价弹窗样式 */
.comment-dialog {
  width: 100%;
  max-width: 400px;
}

.comment-title {
  font-size: 18px;
  font-weight: 800;
  text-align: center;
  margin-bottom: 16px;
  color: var(--ink-1);
}

.product-select {
  margin-bottom: 16px;
}

.select-label {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-2);
  margin-bottom: 8px;
}

.product-radio {
  padding: 10px 0;
  border-bottom: 1px solid var(--line);
}

.radio-product {
  display: flex;
  gap: 12px;
  margin-left: 24px;
}

.radio-product img {
  width: 52px;
  height: 52px;
  object-fit: cover;
  border-radius: 10px;
}

.radio-product-info {
  flex: 1;
}

.radio-product-name {
  font-size: 14px;
  font-weight: 500;
  color: var(--ink-1);
  margin-bottom: 4px;
}

.radio-product-specs {
  font-size: 12px;
  color: var(--ink-3);
}

.single-product {
  display: flex;
  gap: 12px;
  padding: 12px;
  background: #f6f7fb;
  border-radius: 14px;
  margin-bottom: 16px;
}

.single-product img {
  width: 60px;
  height: 60px;
  object-fit: cover;
  border-radius: 10px;
}

.single-product-info {
  flex: 1;
}

.single-product-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-1);
  margin-bottom: 4px;
}

.single-product-specs {
  font-size: 12px;
  color: var(--ink-3);
}

.star-section {
  margin-bottom: 16px;
}

.star-label {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-2);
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

/* 窄屏下 6 个状态页签等分显示，避免“已关闭”被裁切 */
.order-list-page :deep(.van-tabs__nav) { padding-left: 6px; padding-right: 6px; }
.order-list-page :deep(.van-tab) { flex: 1 1 0; min-width: 0; padding: 0 4px !important; font-size: 13px; }

</style>
