<template>
  <div class="cart-page">
    <NavBar title="购物车" left-arrow @click-left="appBack()">
      <template #right>
        <span v-if="checkedItems.length > 0" class="header-delete" @click="onDeleteSelected">
          删除({{ checkedItems.length }})
        </span>
      </template>
    </NavBar>

    <div v-if="!authStore.isLogin" class="login-tip">
      <p>登录后查看购物车</p>
      <van-button type="primary" size="small" @click="goLogin">立即登录</van-button>
    </div>

    <div v-else-if="cartStore.items.length === 0 && !cartStore.loading" class="empty">
      <Empty type="cart" description="购物车空空如山">
        <van-button type="primary" size="small" @click="goHome">去逛逛</van-button>
      </Empty>
    </div>

    <div v-else class="cart-content">
      <!-- 购物车列表 -->
      <van-checkbox-group v-model="checkedItems" @change="onCheckedChange">
        <div v-for="item in cartStore.items" :key="item.id" class="cart-item">
          <van-checkbox :name="item.id" class="cart-checkbox" />

          <div class="item-cover" @click="goProduct(item.productId)">
            <img :src="item.cover || defaultCover" :alt="item.productName" />
          </div>

          <div class="item-info">
            <div class="item-name" @click="goProduct(item.productId)">
              {{ item.productName }}
            </div>
            <div class="item-specs" @click.stop="onShowSpecsPopup(item)">
              {{ item.specs || '默认规格' }}
              <van-icon name="arrow-down" class="specs-arrow" />
            </div>
            <div class="item-price-row">
              <span class="item-price">¥{{ formatPrice(item.amount) }}</span>
              <van-stepper
                :model-value="item.quantity"
                :min="1"
                :max="item.skuStock?.stock || 99"
                @change="(val) => onQuantityChange(item.id, val)"
              />
            </div>
            <div class="item-freight">
              运费预估 ¥{{ formatPrice(item.freightAmount || 0) }}，结算时按收货地址计算
            </div>
          </div>

          <van-icon
            name="delete-o"
            class="item-delete"
            @click="onDelete(item.id)"
          />
        </div>
      </van-checkbox-group>

      <!-- 底部结算栏 -->
      <div class="cart-footer">
        <van-checkbox
          :model-value="isAllChecked"
          @click="onToggleSelectAll"
        >
          全选
        </van-checkbox>
        <div class="footer-info">
          <div class="total-price">
            合计: <span>¥{{ formatPrice(totalPrice) }}</span>
          </div>
          <div class="btn-checkout" @click="onCheckout">
            结算({{ checkedItems.length }})
          </div>
        </div>
      </div>
    </div>

    <!-- 规格选择弹窗 -->
    <van-popup v-model:show="showSpecsPopup" position="bottom" round :style="{ maxHeight: '70vh' }">
      <div class="specs-popup">
        <div class="specs-popup-header">
          <span class="specs-popup-title">选择规格</span>
          <van-icon name="cross" @click="showSpecsPopup = false" />
        </div>

        <div class="specs-product-info">
          <img :src="currentItem?.cover || defaultCover" class="specs-cover" />
          <div class="specs-info">
            <div class="specs-price">¥{{ formatPrice(currentItem?.amount) }}</div>
            <div class="specs-stock">库存: {{ selectedSku?.stock || '请选择规格' }}</div>
            <div v-if="selectedSpecsText" class="specs-selected">{{ selectedSpecsText }}</div>
          </div>
        </div>

        <div v-for="group in skuGroups" :key="group.key" class="specs-group">
          <div class="specs-group-title">{{ group.label }}</div>
          <div class="specs-options">
            <div
              v-for="option in group.options"
              :key="option.value"
              class="specs-option"
              :class="{ active: isSpecOptionSelected(group.key, option.value), disabled: option.disabled }"
              @click="!option.disabled && selectSpecOption(group.key, option.value)"
            >
              {{ option.label }}
            </div>
          </div>
        </div>

        <div class="specs-popup-footer">
          <van-button type="primary" block :disabled="!!actionLoading" @click="onConfirmSpecs">确认</van-button>
        </div>
      </div>
    </van-popup>

    <LoadingOverlay :show="!!actionLoading" :text="actionLoading" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showConfirmDialog, showToast } from 'vant'
import { useAuthStore, useCartStore } from '@/stores'
import { skuStockApi } from '@/api'
import NavBar from '@/components/common/NavBar.vue'
import Empty from '@/components/common/Empty.vue'
import LoadingOverlay from '@/components/common/LoadingOverlay.vue'
import { appBack } from '@/utils/navigation'

const router = useRouter()
const authStore = useAuthStore()
const cartStore = useCartStore()

const checkedItems = ref([])
const actionLoading = ref('')
const defaultCover = 'https://fastly.jsdelivr.net/npm/@vant/assets/cat.jpeg'

// 规格选择相关
const showSpecsPopup = ref(false)
const currentItem = ref(null)
const skuList = ref([])
const selectedOptions = ref({})
const selectedSku = ref(null)

const isAllChecked = computed(() => {
  return cartStore.items.length > 0 && checkedItems.value.length === cartStore.items.length
})

const totalPrice = computed(() => {
  return checkedItems.value.reduce((sum, id) => {
    const item = cartStore.items.find(i => i.id === id)
    if (item) {
      const price = item.amount || 0
      return sum + price * item.quantity
    }
    return sum
  }, 0)
})

const formatPrice = (price) => {
  return Number(price).toFixed(2)
}

const onCheckedChange = () => {
  // 同步更新store中的选中状态
  cartStore.items.forEach(item => {
    item.selected = checkedItems.value.includes(item.id)
  })
}

const onToggleSelectAll = () => {
  if (isAllChecked.value) {
    checkedItems.value = []
  } else {
    checkedItems.value = cartStore.items.map(item => item.id)
  }
  onCheckedChange()
}

const onQuantityChange = async (cartId, quantity) => {
  await cartStore.updateQuantity(cartId, quantity)
}

const onDelete = async (id) => {
  if (actionLoading.value) return
  try {
    await showConfirmDialog({
      title: '确认删除',
      message: '确定要删除这个商品吗？'
    })
  } catch {
    return
  }
  actionLoading.value = '正在删除商品...'
  try {
    await cartStore.removeById(id)
    checkedItems.value = checkedItems.value.filter(item => item !== id)
  } catch (error) {
    console.error('删除商品失败', error)
  } finally {
    actionLoading.value = ''
  }
}

// 批量删除已选商品
const onDeleteSelected = async () => {
  if (actionLoading.value) return
  if (checkedItems.value.length === 0) {
    showToast('请选择要删除的商品')
    return
  }
  try {
    await showConfirmDialog({
      title: '确认删除',
      message: `确定要删除选中的 ${checkedItems.value.length} 个商品吗？`
    })
  } catch {
    return
  }
  actionLoading.value = '正在删除商品...'
  try {
    // 使用批量删除接口
    await cartStore.removeByIds(checkedItems.value)
    checkedItems.value = []
  } catch (error) {
    console.error('删除商品失败', error)
  } finally {
    actionLoading.value = ''
  }
}

const onCheckout = () => {
  if (checkedItems.value.length === 0) {
    showToast('请选择要结算的商品')
    return
  }
  router.push({
    name: 'OrderConfirm',
    query: {
      cartIds: checkedItems.value.join(',')
    }
  })
}

const goProduct = (id) => {
  router.push(`/product/${id}`)
}

const goLogin = () => {
  router.push({ name: 'Login', query: { redirect: '/cart' } })
}

const goHome = () => {
  router.push('/')
}

// 已选规格文本
const selectedSpecsText = computed(() => {
  return Object.values(selectedOptions.value).join(' / ')
})

// SKU规格分组
const skuGroups = computed(() => {
  if (!skuList.value.length) return []

  const groups = []
  const specLabels = ['颜色', '存储', '尺寸', '版本']

  const firstSku = skuList.value[0]
  let specValues = []

  if (firstSku?.saleValue && typeof firstSku.saleValue === 'string') {
    if (firstSku.saleValue.includes(';')) {
      specValues = firstSku.saleValue.split(';').map(s => s.trim())
    } else {
      specValues = [firstSku.saleValue]
    }
  } else if (firstSku?.specs && typeof firstSku.specs === 'string') {
    if (firstSku.specs.includes(';')) {
      specValues = firstSku.specs.split(';').map(s => s.trim())
    } else {
      try {
        const obj = JSON.parse(firstSku.specs)
        if (typeof obj === 'object') {
          specValues = Object.values(obj)
        }
      } catch {
        specValues = [firstSku.specs]
      }
    }
  }

  const getSkuValues = (sku) => {
    if (sku.saleValue && typeof sku.saleValue === 'string' && sku.saleValue.includes(';')) {
      return sku.saleValue.split(';').map(s => s.trim())
    } else if (sku.specs && typeof sku.specs === 'string' && sku.specs.includes(';')) {
      return sku.specs.split(';').map(s => s.trim())
    }
    return []
  }

  const selectedValuesByIndex = {}
  Object.entries(selectedOptions.value).forEach(([key, val]) => {
    const match = key.match(/spec_(\d+)/)
    if (match) {
      selectedValuesByIndex[parseInt(match[1])] = val
    }
  })

  specValues.forEach((_, index) => {
    const allOptions = [...new Set(skuList.value.map(sku => {
      const values = getSkuValues(sku)
      return values[index] || null
    }).filter(Boolean))]

    const options = allOptions.map(val => {
      const isAvailable = skuList.value.some(sku => {
        const values = getSkuValues(sku)
        if (values[index] !== val) return false
        for (const [selIndex, selVal] of Object.entries(selectedValuesByIndex)) {
          const idx = parseInt(selIndex)
          if (idx !== index && values[idx] !== selVal) {
            return false
          }
        }
        return true
      })

      return { label: val, value: val, disabled: !isAvailable }
    })

    if (options.length > 0) {
      groups.push({
        key: `spec_${index}`,
        label: specLabels[index] || `规格${index + 1}`,
        options
      })
    }
  })

  return groups
})

// 判断规格选项是否选中
const isSpecOptionSelected = (key, value) => {
  return selectedOptions.value[key] === value
}

// 选择规格选项
const selectSpecOption = (key, value) => {
  selectedOptions.value[key] = value
  updateSelectedSku()
}

// 更新选中的SKU
const updateSelectedSku = () => {
  if (!skuList.value.length) return

  const selectedValues = Object.keys(selectedOptions.value)
    .sort((a, b) => {
      const aIndex = parseInt(a.replace('spec_', ''))
      const bIndex = parseInt(b.replace('spec_', ''))
      return aIndex - bIndex
    })
    .map(key => selectedOptions.value[key])

  const selected = skuList.value.find(sku => {
    let skuValues = []
    if (sku.saleValue && typeof sku.saleValue === 'string') {
      skuValues = sku.saleValue.split(';').map(s => s.trim())
    } else if (sku.specs && typeof sku.specs === 'string') {
      skuValues = sku.specs.split(';').map(s => s.trim())
    }

    return skuValues.length === selectedValues.length &&
      skuValues.every((val, index) => val === selectedValues[index])
  })

  selectedSku.value = selected
}

// 显示规格选择弹窗
const onShowSpecsPopup = async (item) => {
  currentItem.value = item
  selectedOptions.value = {}
  selectedSku.value = null
  skuList.value = []

  try {
    const data = await skuStockApi.listByProductId(item.productId)
    skuList.value = data || []

    // 解析当前规格并预选中
    const currentSpecs = item.specs || ''
    if (currentSpecs && currentSpecs.includes(';')) {
      const values = currentSpecs.split(';').map(s => s.trim())
      values.forEach((val, index) => {
        selectedOptions.value[`spec_${index}`] = val
      })
      updateSelectedSku()
    }
  } catch (error) {
    console.error('获取SKU列表失败', error)
    showToast('获取规格失败')
  }

  showSpecsPopup.value = true
}

// 确认规格修改
const onConfirmSpecs = async () => {
  if (actionLoading.value) return
  if (!selectedSku.value) {
    showToast('请选择规格')
    return
  }

  actionLoading.value = '正在更新规格...'
  try {
    await cartStore.updateSpecs({
      id: currentItem.value.id,
      productId: currentItem.value.productId,
      skuId: selectedSku.value.id,
      skuCode: selectedSku.value.skuCode,
      specs: selectedSku.value.saleValue || selectedSku.value.specs,
      quantity: currentItem.value.quantity
    })
    showSpecsPopup.value = false
    showToast('规格已更新')
  } catch (error) {
    console.error('更新规格失败', error)
    showToast('更新规格失败')
  } finally {
    actionLoading.value = ''
  }
}

onMounted(async () => {
  if (authStore.isLogin) {
    await cartStore.fetchCart()
  }
})
</script>

<style scoped>
.cart-page {
  min-height: 100vh;
  background: var(--bg);
}

.login-tip {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 80px 20px;
}

.login-tip p {
  color: var(--ink-3);
  margin-bottom: 16px;
}

.empty {
  padding: 60px 0;
}

.cart-content {
  padding: 12px 0 108px;
}

.cart-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px;
  background: var(--surface);
  margin: 0 12px 10px;
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-card);
}

.cart-checkbox {
  flex-shrink: 0;
}

.item-cover {
  width: 84px;
  height: 84px;
  flex-shrink: 0;
  border-radius: 12px;
  overflow: hidden;
  background: #f1f2f6;
}

.item-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.item-info {
  flex: 1;
  min-width: 0;
}

.item-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-1);
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  line-height: 1.4;
}

.item-specs {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  margin: 6px 0 2px;
  padding: 4px 9px;
  font-size: 11px;
  color: var(--ink-3);
  background: #f5f6fa;
  border-radius: 9px;
  cursor: pointer;
  transition: background 0.2s ease;
}

.item-specs:active {
  background: #eceef5;
}

.specs-arrow {
  font-size: 11px;
}

.item-price-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 8px;
  gap: 8px;
}

.item-price {
  font-size: 17px;
  font-weight: 800;
  color: var(--brand);
  font-family: var(--font-num);
  font-variant-numeric: tabular-nums;
}

.item-freight {
  margin-top: 4px;
  font-size: 11px;
  color: var(--ink-4);
  line-height: 1.4;
}

.item-delete {
  flex-shrink: 0;
  font-size: 18px;
  color: var(--ink-4);
  padding: 4px;
  transition: color 0.2s ease;
}

.item-delete:active {
  color: var(--brand);
}

/* 底部结算栏 */
.cart-footer {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  z-index: 50;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 16px calc(10px + env(safe-area-inset-bottom));
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: saturate(180%) blur(20px);
  -webkit-backdrop-filter: saturate(180%) blur(20px);
  box-shadow: 0 -6px 24px rgba(23, 24, 40, 0.08);
}

.footer-info {
  display: flex;
  align-items: center;
  gap: 14px;
}

.header-delete {
  font-size: 13px;
  color: var(--brand);
  font-weight: 500;
  cursor: pointer;
}

.total-price {
  font-size: 13px;
  color: var(--ink-2);
}

.total-price span {
  font-size: 20px;
  font-weight: 800;
  color: var(--brand);
  font-family: var(--font-num);
  font-variant-numeric: tabular-nums;
}

.btn-checkout {
  padding: 10px 24px;
  background: var(--brand-gradient);
  color: #fff;
  border-radius: 22px;
  font-size: 14px;
  font-weight: 700;
  box-shadow: 0 6px 16px rgba(255, 77, 79, 0.3);
  cursor: pointer;
  transition: transform 0.15s ease;
}

.btn-checkout:active {
  transform: scale(0.96);
}

/* 规格弹窗 */
.specs-popup {
  padding: 18px 16px 24px;
  max-height: 70vh;
  overflow-y: auto;
}

.specs-popup-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.specs-popup-title {
  font-size: 17px;
  font-weight: 700;
  color: var(--ink-1);
}

.specs-product-info {
  display: flex;
  gap: 12px;
  padding: 12px;
  background: #f6f7fb;
  border-radius: 16px;
  margin-bottom: 18px;
}

.specs-cover {
  width: 82px;
  height: 82px;
  border-radius: 12px;
  object-fit: cover;
  background: #eef0f5;
}

.specs-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.specs-price {
  font-size: 19px;
  font-weight: 800;
  color: var(--brand);
  font-family: var(--font-num);
}

.specs-stock {
  font-size: 12px;
  color: var(--ink-3);
  margin-top: 4px;
}

.specs-selected {
  font-size: 12px;
  color: var(--ink-2);
  margin-top: 4px;
}

.specs-group {
  margin-bottom: 18px;
}

.specs-group-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-2);
  margin-bottom: 10px;
}

.specs-options {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.specs-option {
  padding: 8px 16px;
  background: #f4f5f9;
  border: 1px solid transparent;
  border-radius: 12px;
  font-size: 13px;
  color: var(--ink-2);
  cursor: pointer;
  transition: all 0.2s ease;
}

.specs-option.active {
  background: var(--brand-soft);
  border-color: rgba(255, 77, 79, 0.35);
  color: var(--brand);
  font-weight: 600;
}

.specs-option.disabled {
  background: #f7f8fa;
  color: #c9ccd6;
  cursor: not-allowed;
}

.specs-popup-footer {
  margin-top: 24px;
}

.specs-popup-footer :deep(.van-button) {
  height: 46px;
  border-radius: 23px;
  font-size: 15px;
}
</style>
