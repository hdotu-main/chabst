<template>
  <div class="return-list-page">
    <NavBar title="退货退款" :left-arrow="true" @click-left="appBack()" />

    <!-- 状态Tab -->
    <van-tabs v-model:active="activeStatus" @change="onTabChange">
      <van-tab title="全部" :name="-1" />
      <van-tab title="待处理" :name="0" />
      <van-tab title="退货中" :name="1" />
      <van-tab title="已完成" :name="2" />
      <van-tab title="已拒绝" :name="3" />
    </van-tabs>

    <!-- 退货列表 -->
    <div class="return-list">
      <div v-if="loading" class="loading">
        <van-loading size="24px">加载中...</van-loading>
      </div>

      <div v-else-if="returnList.length === 0" class="empty">
        <Empty description="暂无退货记录" />
      </div>

      <div v-else>
        <div
          v-for="item in returnList"
          :key="item.id"
          class="return-item"
          @click="goOrderDetail(item.orderId)"
        >
          <div class="return-header">
            <span class="order-sn">订单号: {{ item.orderSn }}</span>
            <span class="return-status" :class="`status-${item.status}`">
              {{ getStatusText(item.status) }}
            </span>
          </div>

          <div class="product-info">
            <img :src="item.cover" :alt="item.productName" />
            <div class="product-detail">
              <div class="product-name">{{ item.productName }}</div>
              <div class="product-specs">{{ item.specs }}</div>
              <div class="product-price-row">
                <span class="product-price">¥{{ formatPrice(item.returnAmount) }}</span>
                <span class="product-count">x{{ item.productCount }}</span>
              </div>
            </div>
          </div>

          <div class="return-reason">
            <span class="reason-label">退货原因：</span>
            <span>{{ item.reason }}</span>
          </div>

          <div v-if="item.description" class="return-desc">
            <span class="desc-label">详细描述：</span>
            <span>{{ item.description }}</span>
          </div>

          <div class="return-footer">
            <span class="return-time">{{ formatTime(item.createTime) }}</span>
            <span class="return-footer-right">
              <span v-if="item.handleNote" class="handle-note">{{ item.handleNote }}</span>
              <span class="order-link">查看订单 ›</span>
            </span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { orderApi } from '@/api'
import NavBar from '@/components/common/NavBar.vue'
import Empty from '@/components/common/Empty.vue'
import { appBack } from '@/utils/navigation'

const router = useRouter()
const route = useRoute()

const parseStatusQuery = () => {
  const raw = route.query.status
  if (raw === undefined || raw === null || raw === '') return -1
  const num = Number(raw)
  return Number.isNaN(num) ? -1 : num
}

// 从路由参数读取状态，如果没有则默认为-1（全部）
const activeStatus = ref(parseStatusQuery())
const returnList = ref([])
const loading = ref(false)
const currentPage = ref(1)

const statusMap = {
  0: '待处理',
  1: '退货中',
  2: '已完成',
  3: '已拒绝'
}

const getStatusText = (status) => {
  return statusMap[status] || '未知'
}

const formatPrice = (price) => {
  return Number(price).toFixed(2)
}

const formatTime = (time) => {
  if (!time) return ''
  return new Date(time).toLocaleString('zh-CN')
}

const fetchReturnList = async () => {
  loading.value = true
  try {
    const params = {
      current: currentPage.value
    }
    if (activeStatus.value !== -1) {
      params.status = activeStatus.value
    }
    const data = await orderApi.getReturnList(params)
    returnList.value = data || []
  } catch (error) {
    console.error('获取退货列表失败', error)
  } finally {
    loading.value = false
  }
}

const onTabChange = (name) => {
  const status = typeof name === 'number' ? name : activeStatus.value
  activeStatus.value = status
  // 将当前 tab 写入路由 query，进入订单详情返回后仍能恢复该 tab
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
  returnList.value = []
  fetchReturnList()
}

// 路由 query 的 status 变化时（如浏览器前进/后退）同步切换 tab
watch(() => route.query.status, () => {
  const next = parseStatusQuery()
  if (next !== activeStatus.value) {
    activeStatus.value = next
    currentPage.value = 1
    returnList.value = []
    fetchReturnList()
  }
})

const goOrderDetail = (orderId) => {
  if (!orderId) return
  router.push(`/order/detail/${orderId}`)
}

onMounted(() => {
  fetchReturnList()
})
</script>

<style scoped>
.return-list-page {
  min-height: 100vh;
  background: var(--bg);
}

.loading {
  display: flex;
  justify-content: center;
  padding: 40px;
}

.empty {
  padding: 40px 0;
}

.return-list {
  padding: 8px;
}

.return-item {
  background: #fff;
  border-radius: 8px;
  padding: 12px;
  margin-bottom: 8px;
  cursor: pointer;
}

.return-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--bg);
}

.order-sn {
  font-size: 12px;
  color: #999;
}

.return-status {
  font-size: 14px;
  font-weight: 500;
}

.return-status.status-0 {
  color: #ff976a;
}

.return-status.status-1 {
  color: var(--brand);
}

.return-status.status-2 {
  color: #07c160;
}

.return-status.status-3 {
  color: #969799;
}

.product-info {
  display: flex;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px solid var(--bg);
}

.product-info img {
  width: 80px;
  height: 80px;
  object-fit: cover;
  border-radius: 4px;
}

.product-detail {
  flex: 1;
}

.product-name {
  font-size: 14px;
  color: #1a1a1a;
  margin-bottom: 4px;
}

.product-specs {
  font-size: 12px;
  color: #999;
  margin-bottom: 8px;
}

.product-price-row {
  display: flex;
  justify-content: space-between;
}

.product-price {
  font-size: 16px;
  font-weight: bold;
  color: var(--brand);
}

.product-count {
  font-size: 14px;
  color: #999;
}

.return-reason,
.return-desc {
  padding: 8px 0;
  font-size: 14px;
  color: #666;
  border-bottom: 1px solid var(--bg);
}

.reason-label,
.desc-label {
  color: #999;
}

.return-footer {
  padding-top: 8px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 12px;
}

.return-time {
  color: #999;
}

.return-footer-right {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.handle-note {
  color: var(--brand);
}

.order-link {
  color: var(--ink-3);
}

/* ========== 现代化卡片 ========== */
.return-list-page { padding-bottom: 24px; }
.return-list { padding: 12px; }
.return-item { border-radius: var(--radius-md); box-shadow: var(--shadow-card); padding: 14px; margin-bottom: 12px; }
.product-info { align-items: center; border-bottom: 1px solid var(--line); }
.product-info img { flex-shrink: 0; width: 78px; height: 78px; border-radius: 12px; background: #f1f2f6; }
.product-name { font-weight: 600; color: var(--ink-1); }
.product-price { font-weight: 700; color: var(--brand); font-family: var(--font-num); }
.return-header { border-bottom: 1px solid var(--line); }
.return-reason, .return-desc { border-bottom: 1px solid var(--line); }

</style>
