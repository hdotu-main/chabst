<template>
  <div class="return-page">
    <NavBar title="申请退货" :left-arrow="true" @click-left="appBack()" />

    <div v-if="loading" class="loading">
      <van-loading size="24px">加载中...</van-loading>
    </div>

    <div v-else-if="order" class="return-content">
      <!-- 订单商品信息 -->
      <div class="goods-section">
        <div class="section-title">商品信息</div>
        <div
          v-for="item in order.orderItemList || []"
          :key="item.id"
          class="goods-item"
          :class="{ selected: selectedItemId === item.id }"
          @click="onSelectItem(item)"
        >
          <img :src="item.cover" :alt="item.productName" />
          <div class="goods-info">
            <div class="goods-name">{{ item.productName }}</div>
            <div class="goods-specs">{{ item.specs }}</div>
            <div class="goods-price">¥{{ formatPrice(item.amount) }} x{{ item.quantity }}</div>
          </div>
          <van-icon v-if="selectedItemId === item.id" name="checked" color="#ff5000" />
        </div>
      </div>

      <!-- 退货原因 -->
      <div class="form-section">
        <div class="section-title">退货原因</div>
        <van-radio-group v-model="returnForm.reason">
          <van-cell-group>
            <van-cell title="不想要了" clickable @click="returnForm.reason = '不想要了'">
              <template #right-icon>
                <van-radio name="不想要了" />
              </template>
            </van-cell>
            <van-cell title="商品质量问题" clickable @click="returnForm.reason = '商品质量问题'">
              <template #right-icon>
                <van-radio name="商品质量问题" />
              </template>
            </van-cell>
            <van-cell title="商品错发/漏发" clickable @click="returnForm.reason = '商品错发/漏发'">
              <template #right-icon>
                <van-radio name="商品错发/漏发" />
              </template>
            </van-cell>
            <van-cell title="商品破损" clickable @click="returnForm.reason = '商品破损'">
              <template #right-icon>
                <van-radio name="商品破损" />
              </template>
            </van-cell>
            <van-cell title="其他原因" clickable @click="returnForm.reason = '其他原因'">
              <template #right-icon>
                <van-radio name="其他原因" />
              </template>
            </van-cell>
          </van-cell-group>
        </van-radio-group>
      </div>

      <!-- 详细描述 -->
      <div class="form-section">
        <div class="section-title">详细描述</div>
        <van-field
          v-model="returnForm.description"
          type="textarea"
          placeholder="请详细描述退货原因"
          rows="3"
          maxlength="200"
          show-word-limit
        />
      </div>

      <!-- 上传凭证 -->
      <div class="form-section">
        <div class="section-title">上传凭证（选填）</div>
        <van-uploader
          v-model="proofPictures"
          :max-count="3"
          :after-read="onAfterRead"
          :before-delete="onBeforeDelete"
        />
      </div>

      <!-- 退货信息预览 -->
      <div class="form-section">
        <div class="section-title">退货信息</div>
        <div class="info-row">
          <span>订单编号</span>
          <span>{{ order.orderSn }}</span>
        </div>
        <div class="info-row">
          <span>退货金额</span>
          <span class="amount">¥{{ formatPrice(returnForm.returnAmount) }}</span>
        </div>
      </div>

      <!-- 提交按钮 -->
      <div class="submit-section">
        <van-button type="primary" block round :disabled="!!actionLoading" @click="onSubmit">提交退货申请</van-button>
      </div>
    </div>

    <LoadingOverlay :show="!!actionLoading" :text="actionLoading" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import { orderApi } from '@/api'
import { useAuthStore } from '@/stores'
import NavBar from '@/components/common/NavBar.vue'
import LoadingOverlay from '@/components/common/LoadingOverlay.vue'
import { appBack } from '@/utils/navigation'
import { compressImage, validateUploadSize } from '@/utils/image'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const loading = ref(false)
const actionLoading = ref('')
const order = ref(null)
const selectedItemId = ref(null)
const proofPictures = ref([])

const returnForm = ref({
  orderId: null,
  orderSn: '',
  id: null,
  originId: 0,
  memberId: null,
  memberName: '',
  returnerName: '',
  returnerPhone: '',
  returnAmount: 0,
  productId: null,
  productName: '',
  specs: '',
  productPrice: 0,
  productRealPrice: 0,
  productCount: 0,
  cover: '',
  reason: '',
  description: '',
  proofPictures: []
})

const formatPrice = (price) => {
  return Number(price).toFixed(2)
}

const fetchOrderDetail = async () => {
  loading.value = true
  try {
    const orderId = Number(route.query.orderId)
    const data = await orderApi.getById(orderId)
    order.value = data

    // 先填充基本信息
    returnForm.value.orderId = data.id
    returnForm.value.orderSn = data.orderSn
    returnForm.value.memberId = authStore.userInfo?.id
    returnForm.value.memberName = authStore.userInfo?.nickname || authStore.userInfo?.username
    returnForm.value.returnerName = data.receiverName
    returnForm.value.returnerPhone = data.receiverPhone

    // 默认选择第一个商品
    if (data?.orderItemList?.length > 0) {
      onSelectItem(data.orderItemList[0])
    }
  } catch (error) {
    console.error('获取订单详情失败', error)
    showToast('获取订单详情失败')
  } finally {
    loading.value = false
  }
}

const onSelectItem = (item) => {
  selectedItemId.value = item.id
  // 计算单价
  const unitPrice = item.quantity > 0 ? item.amount / item.quantity : item.amount
  returnForm.value.id = null  // 新建退货时不传id，由后端生成
  returnForm.value.productId = item.productId
  returnForm.value.productName = item.productName
  returnForm.value.specs = item.specs || '无规格'
  returnForm.value.productPrice = unitPrice
  returnForm.value.productRealPrice = unitPrice
  returnForm.value.productCount = item.quantity
  returnForm.value.returnAmount = item.amount  // item.amount已经是总金额
  returnForm.value.cover = item.cover || ''
}

const onAfterRead = async (file) => {
  if (Array.isArray(file)) {
    file = file[0]
  }
  const target = file
  const item = proofPictures.value.find(p => p === target) || proofPictures.value[proofPictures.value.length - 1]
  try {
    const compressed = await compressImage(file.file, {
      maxDimension: 1600,
      maxSizeMB: 2
    })
    validateUploadSize(compressed, 10)
    const url = await orderApi.uploadReturnProof(compressed)
    if (item) {
      item.url = url
    }
    updateProofPictures()
  } catch (error) {
    console.error('上传凭证失败', error)
    showToast(error?.message || '上传失败')
    // 移除上传失败的占位项
    if (item) {
      const index = proofPictures.value.indexOf(item)
      if (index !== -1) proofPictures.value.splice(index, 1)
      updateProofPictures()
    }
  }
}

const onBeforeDelete = async (file) => {
  // 如果图片已上传到服务器，调用删除接口
  if (file.url && file.url.startsWith('http')) {
    try {
      await orderApi.removeReturnProof(file.url)
    } catch (error) {
      console.error('删除图片失败', error)
    }
  }
  updateProofPictures()
  return true
}

const updateProofPictures = () => {
  returnForm.value.proofPictures = proofPictures.value
    .filter(p => p.url)
    .map(p => p.url)
}

const onSubmit = async () => {
  if (actionLoading.value) return
  if (!selectedItemId.value) {
    showToast('请选择要退货的商品')
    return
  }

  if (!returnForm.value.reason) {
    showToast('请选择退货原因')
    return
  }

  actionLoading.value = '正在提交退货申请...'
  try {
    // 过滤空字符串，转换为 null 或删除该字段
    const submitData = { ...returnForm.value }
    if (!submitData.description || submitData.description.trim() === '') {
      delete submitData.description
    }

    await orderApi.returnItem(submitData)
    showToast({ type: 'success', message: '退货申请已提交' })
    setTimeout(() => {
      appBack('/order/list')
    }, 1500)
  } catch (error) {
    console.error('提交退货申请失败', error)
    showToast(error.message || '提交失败，请重试')
  } finally {
    actionLoading.value = ''
  }
}

onMounted(() => {
  fetchOrderDetail()
})
</script>

<style scoped>
.return-page {
  min-height: 100vh;
  background: var(--bg);
}

.loading {
  display: flex;
  justify-content: center;
  padding: 40px;
}

.return-content {
  padding-bottom: 80px;
}

.section-title {
  font-size: 16px;
  font-weight: 500;
  padding: 16px;
  background: #fff;
  border-bottom: 1px solid var(--bg);
}

.goods-section,
.form-section {
  background: #fff;
  margin-bottom: 8px;
}

.goods-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  border-bottom: 1px solid var(--bg);
  cursor: pointer;
}

.goods-item:last-child {
  border-bottom: none;
}

.goods-item.selected {
  background: #fff0e6;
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

.goods-price {
  font-size: 14px;
  color: var(--brand);
}

.info-row {
  display: flex;
  justify-content: space-between;
  padding: 12px 16px;
  font-size: 14px;
}

.info-row span:first-child {
  color: #666;
}

.info-row .amount {
  color: var(--brand);
  font-weight: bold;
}

.submit-section {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 12px 16px;
  background: #fff;
  border-top: 1px solid #eee;
}

:deep(.van-uploader) {
  padding: 16px;
}

/* ========== 底部提交栏优化 ========== */
.return-page { padding-bottom: 24px; }
.content { padding-bottom: 92px; }
.submit-section { padding: 10px 16px calc(10px + env(safe-area-inset-bottom)); background: rgba(255, 255, 255, 0.94); backdrop-filter: saturate(180%) blur(18px); -webkit-backdrop-filter: saturate(180%) blur(18px); border-top: none; box-shadow: 0 -6px 20px rgba(23, 24, 40, 0.08); }
.submit-section :deep(.van-button) { height: 44px; border-radius: 22px; }

</style>
