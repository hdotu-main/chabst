<template>
  <div class="strategy-create-page">
    <!-- 顶部导航栏 -->
    <div class="header">
      <van-icon name="cross" class="close-icon" @click="handleClose" />
      <span class="header-title">发布攻略</span>
      <van-button
        type="primary"
        size="small"
        round
        :disabled="!canPublish"
        :loading="publishing"
        @click="handlePublish"
      >
        发布
      </van-button>
    </div>

    <!-- 内容区域 -->
    <div class="content">
      <!-- 图片区域：左上角缩略图 + 右边添加按钮 -->
      <div class="image-section">
        <!-- 已上传的图片缩略图列表（支持拖拽排序） -->
        <div class="thumbnail-list">
          <div
            v-for="(img, index) in uploadedImages"
            :key="img.id"
            class="thumbnail-item"
            :class="{ dragging: draggingIndex === index, dragged: draggedIndex === index }"
            @touchstart="handleTouchStart(index, $event)"
            @touchmove="handleTouchMove($event)"
            @touchend="handleTouchEnd"
          >
            <img :src="img.url" />
            <van-icon name="cross" class="thumb-delete" @click.stop="handleDeleteImage(index)" />
            <van-icon name="bars" class="drag-handle" />
          </div>
          <!-- 添加按钮 -->
          <div class="add-button" @click="handleSelectImage">
            <van-icon name="plus" size="24" />
            <span>添加图片</span>
          </div>
        </div>
        <input
          ref="fileInputRef"
          type="file"
          accept="image/*"
          multiple
          style="display: none"
          @change="handleFileChange"
        />
      </div>

      <!-- 已选商品区域 -->
      <div v-if="selectedProduct" class="selected-product-section">
        <div class="section-header">
          <van-icon name="shop-o" />
          <span>关联商品</span>
          <van-icon name="cross" class="remove-product" @click="removeProduct" />
        </div>
        <div class="selected-product" @click="openProductSelector">
          <img :src="selectedProduct.cover || selectedProduct.productPicture" />
          <div class="product-info">
            <div class="product-name">{{ selectedProduct.name || selectedProduct.productName }}</div>
            <div class="product-specs" v-if="selectedProduct.specs">{{ selectedProduct.specs }}</div>
          </div>
          <van-icon name="arrow" class="arrow-icon" />
        </div>
      </div>

      <!-- 选择商品按钮（未选择时显示） -->
      <div v-else class="product-selector-btn" @click="openProductSelector">
        <van-icon name="shop-o" />
        <span>添加关联商品（可选）</span>
      </div>

      <!-- 标题输入区域 -->
      <div class="title-section">
        <input
          v-model="title"
          class="title-input"
          placeholder="填写标题会有更多人看到哦~"
          maxlength="50"
        />
        <div class="char-count">{{ title.length }}/50</div>
      </div>

      <!-- 文字输入区域 -->
      <div class="text-section">
        <textarea
          v-model="content"
          class="content-input"
          placeholder="添加正文，让攻略更丰富..."
          rows="8"
          maxlength="2000"
        />
        <div class="char-count">{{ content.length }}/2000</div>
      </div>

      <!-- 分类选择区域 -->
      <div v-if="categoryList.length > 0" class="category-section">
        <div class="section-header">
          <van-icon name="apps-o" />
          <span>选择分类</span>
        </div>
        <div class="category-list">
          <div
            v-for="category in categoryList"
            :key="category.id"
            class="category-item"
            :class="{ active: selectedCategory?.id === category.id }"
            @click="selectCategory(category)"
          >
            {{ category.name }}
          </div>
        </div>
      </div>

      <!-- 话题选择区域（第一次上传后显示） -->
      <div v-if="topicList.length > 0" class="topic-section">
        <div class="section-header">
          <van-icon name="label-o" />
          <span>选择话题</span>
        </div>
        <div class="topic-list">
          <van-tag
            v-for="topic in topicList"
            :key="topic.id"
            :type="selectedTopic?.id === topic.id ? 'primary' : 'default'"
            size="large"
            round
            @click="selectTopic(topic)"
          >
            {{ topic.name }}
          </van-tag>
        </div>
      </div>
    </div>

    <!-- 上传中提示弹窗 -->
    <van-dialog v-model:show="showUploadDialog" title="上传中" :show-confirm-button="false">
      <div class="upload-loading">
        <van-loading size="40px" />
        <p>图片上传中，请稍候...</p>
      </div>
    </van-dialog>

    <!-- 商品选择弹窗 -->
    <van-popup v-model:show="showProductSelector" position="bottom" round :style="{ height: '70%' }">
      <div class="product-selector-popup">
        <div class="popup-header">
          <van-button type="default" size="small" @click="showProductSelector = false">取消</van-button>
          <span class="popup-title">选择关联商品</span>
          <van-button type="primary" size="small" @click="confirmProduct">确定</van-button>
        </div>

        <van-tabs v-model:active="productTabActive" @change="onProductTabChange">
          <van-tab title="我的商品" name="owned">
            <div class="product-list">
              <van-loading v-if="loadingOwned" size="24px">加载中...</van-loading>
              <div v-else-if="ownedProducts.length === 0" class="empty-tip">
                暂无已购买的商品
              </div>
              <div
                v-for="product in ownedProducts"
                :key="product.skuId"
                class="product-item"
                :class="{ selected: tempSelectedProduct?.productId === product.productId }"
                @click="tempSelectedProduct = product"
              >
                <img :src="product.productPicture" />
                <div class="product-item-info">
                  <div class="product-item-name">{{ product.productName }}</div>
                  <div class="product-item-specs">{{ product.specs }}</div>
                </div>
                <van-icon v-if="tempSelectedProduct?.productId === product.productId" name="success" color="#1989fa" />
              </div>
            </div>
          </van-tab>
          <van-tab title="收藏商品" name="favorite">
            <div class="product-list">
              <van-loading v-if="loadingFavorite" size="24px">加载中...</van-loading>
              <div v-else-if="favoriteProducts.length === 0" class="empty-tip">
                暂无收藏的商品
              </div>
              <div
                v-for="product in favoriteProducts"
                :key="product.id"
                class="product-item"
                :class="{ selected: tempSelectedProduct?.productId === product.id }"
                @click="tempSelectedProduct = { ...product, productId: product.id }"
              >
                <img :src="product.cover" />
                <div class="product-item-info">
                  <div class="product-item-name">{{ product.name }}</div>
                  <div class="product-item-price">¥{{ Number(product.price).toFixed(2) }}</div>
                </div>
                <van-icon v-if="tempSelectedProduct?.productId === product.id" name="success" color="#1989fa" />
              </div>
            </div>
          </van-tab>
        </van-tabs>
      </div>
    </van-popup>

    <!-- 右下角删除按钮 -->
    <van-icon
      v-if="currentStrategyId"
      name="delete-o"
      class="float-delete-btn"
      @click="handleDeleteStrategy"
    />

    <LoadingOverlay :show="!!actionLoading" :text="actionLoading" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showConfirmDialog } from 'vant'
import { strategyApi } from '@/api'
import { orderApi } from '@/api/order'
import { productApi, categoryApi } from '@/api/product'
import { appBack } from '@/utils/navigation'
import { compressImage, validateUploadSize, runWithConcurrency } from '@/utils/image'
import LoadingOverlay from '@/components/common/LoadingOverlay.vue'

const router = useRouter()

// 本地存储 key
const STORAGE_KEY = 'strategy_create_draft'

// 状态
const currentStrategyId = ref(null)
const title = ref('') // 攻略标题
const uploadedImages = ref([]) // 支持多张图片
const content = ref('')
const topicList = ref([])
const selectedTopic = ref(null)
const selectedProduct = ref(null) // 已选择的商品
const fileInputRef = ref(null)
const showUploadDialog = ref(false)
const uploading = ref(false)
const publishing = ref(false)
const actionLoading = ref('')
const isFirstUpload = ref(true) // 是否是第一次上传

// 分类相关状态
const categoryList = ref([]) // 一级分类列表
const selectedCategory = ref(null) // 选中的分类

// 拖拽相关状态
const draggingIndex = ref(null)
const draggedIndex = ref(null)
const touchStartX = ref(0)
const touchStartY = ref(0)
const isDragging = ref(false)
const dragThreshold = 10 // 移动超过10px才算拖拽

// 商品选择相关状态
const showProductSelector = ref(false)
const productTabActive = ref('owned')
const ownedProducts = ref([])
const favoriteProducts = ref([])
const tempSelectedProduct = ref(null)
const loadingOwned = ref(false)
const loadingFavorite = ref(false)

// 保存草稿到本地存储
const saveDraft = () => {
  const draft = {
    currentStrategyId: currentStrategyId.value,
    title: title.value,
    uploadedImages: uploadedImages.value,
    content: content.value,
    topicList: topicList.value,
    selectedTopic: selectedTopic.value,
    selectedProduct: selectedProduct.value,
    selectedCategory: selectedCategory.value,
    isFirstUpload: isFirstUpload.value,
    timestamp: Date.now()
  }
  localStorage.setItem(STORAGE_KEY, JSON.stringify(draft))
}

// 从本地存储恢复草稿
const restoreDraft = () => {
  const saved = localStorage.getItem(STORAGE_KEY)
  if (saved) {
    try {
      const draft = JSON.parse(saved)
      // 检查草稿是否在7天内
      const sevenDays = 7 * 24 * 60 * 60 * 1000
      if (Date.now() - draft.timestamp < sevenDays) {
        currentStrategyId.value = draft.currentStrategyId
        title.value = draft.title || ''
        uploadedImages.value = draft.uploadedImages || []
        content.value = draft.content || ''
        topicList.value = draft.topicList || []
        selectedTopic.value = draft.selectedTopic || null
        selectedProduct.value = draft.selectedProduct || null
        selectedCategory.value = draft.selectedCategory || null
        isFirstUpload.value = draft.isFirstUpload ?? true
        return true
      } else {
        // 草稿过期，清除
        clearDraft()
      }
    } catch (e) {
      console.error('恢复草稿失败', e)
      clearDraft()
    }
  }
  return false
}

// 清除草稿
const clearDraft = () => {
  localStorage.removeItem(STORAGE_KEY)
}

// 监听状态变化，自动保存
watch([currentStrategyId, title, uploadedImages, content, topicList, selectedTopic, selectedProduct, selectedCategory, isFirstUpload], () => {
  saveDraft()
}, { deep: true })

// 初始化：创建攻略草稿
onMounted(async () => {
  // 加载一级分类列表
  try {
    categoryList.value = await categoryApi.listLevelOne()
  } catch (error) {
    console.error('加载分类失败', error)
  }

  // 尝试恢复草稿
  const restored = restoreDraft()
  if (restored && currentStrategyId.value) {
    // 草稿恢复成功
    return
  }

  // 没有草稿，创建新的攻略草稿
  try {
    const res = await strategyApi.add()
    currentStrategyId.value = res
  } catch (error) {
    console.error('创建攻略草稿失败', error)
    showToast('创建攻略失败，请重试')
  }
})

// 组件卸载时清理（可选：如果希望保留草稿则不调用）
onUnmounted(() => {
  // 如果需要发布成功后才清除，这里不需要操作
  // 只在发布成功时清除
})

// 是否可以发布
const canPublish = computed(() => {
  return currentStrategyId.value && uploadedImages.value.length > 0
})

// 触摸开始
const handleTouchStart = (index, event) => {
  const touch = event.touches[0]
  touchStartX.value = touch.clientX
  touchStartY.value = touch.clientY
  draggingIndex.value = index
  isDragging.value = false
}

// 触摸移动
const handleTouchMove = (event) => {
  if (draggingIndex.value === null) return

  const touch = event.touches[0]
  const deltaX = touch.clientX - touchStartX.value
  const deltaY = touch.clientY - touchStartY.value

  // 检查是否超过拖拽阈值
  if (!isDragging.value && (Math.abs(deltaX) > dragThreshold || Math.abs(deltaY) > dragThreshold)) {
    isDragging.value = true
    draggedIndex.value = draggingIndex.value
  }

  if (isDragging.value) {
    // 阻止页面滚动
    event.preventDefault()

    // 获取当前触摸位置下的元素
    const element = document.elementFromPoint(touch.clientX, touch.clientY)
    const targetItem = element?.closest('.thumbnail-item')

    if (targetItem) {
      // 找到目标项的索引
      const allItems = Array.from(document.querySelectorAll('.thumbnail-item'))
      const targetIndex = allItems.indexOf(targetItem)

      if (targetIndex !== -1 && targetIndex !== draggingIndex.value) {
        // 交换位置
        const items = [...uploadedImages.value]
        const [draggedItem] = items.splice(draggingIndex.value, 1)
        items.splice(targetIndex, 0, draggedItem)
        uploadedImages.value = items
        draggingIndex.value = targetIndex
      }
    }
  }
}

// 触摸结束
const handleTouchEnd = () => {
  draggingIndex.value = null
  draggedIndex.value = null
  isDragging.value = false
}

// 选择图片
const handleSelectImage = () => {
  fileInputRef.value?.click()
}

// 文件改变
const handleFileChange = async (event) => {
  const input = event.target
  const files = Array.from(input.files || [])
  if (!files.length || !currentStrategyId.value || uploading.value) {
    input.value = ''
    return
  }

  const firstUpload = isFirstUpload.value
  uploading.value = true

  // 第一次上传显示上传中提示
  if (firstUpload) {
    showUploadDialog.value = true
  }

  try {
    // 上传前压缩图片，并限制最多 3 个并发上传
    const results = await runWithConcurrency(files, 3, async (file, index) => {
      try {
        if (!file.type || !file.type.startsWith('image/')) {
          return { index, error: '请选择图片文件' }
        }
        const compressed = await compressImage(file, {
          maxDimension: 1920,
          maxSizeMB: 2
        })
        validateUploadSize(compressed, 10)
        const res = await strategyApi.uploadPicture(compressed, currentStrategyId.value)
        if (!res?.url) {
          return { index, error: '上传结果异常' }
        }
        return { index, res }
      } catch (error) {
        console.error('上传图片失败', file?.name, error)
        return { index, error: error?.message || '上传失败' }
      }
    })

    const successList = results
      .filter(item => item?.res)
      .sort((a, b) => a.index - b.index)
    const failedList = results.filter(item => item?.error)

    successList.forEach(({ res }) => {
      uploadedImages.value.push({
        url: res.url,
        id: res.pictureId
      })
    })

    if (successList.length > 0) {
      if (firstUpload) {
        isFirstUpload.value = false
        // 话题推荐包含大模型识别，改为后台异步获取，不阻塞图片上传完成
        const firstPictureId = successList[0].res.pictureId
        if (firstPictureId) {
          strategyApi.getPictureTopics(firstPictureId)
            .then(list => {
              if (Array.isArray(list) && list.length > 0) {
                topicList.value = list
              }
            })
            .catch(error => {
              console.warn('获取话题推荐失败', error)
            })
        }
        showToast(failedList.length
          ? `已上传 ${successList.length} 张，${failedList.length} 张失败`
          : '图片上传成功')
      } else if (failedList.length > 0) {
        showToast(`${failedList.length} 张图片上传失败，请重试`)
      }
    } else {
      showToast(failedList[0]?.error || '上传图片失败，请重试')
    }
  } finally {
    uploading.value = false
    showUploadDialog.value = false
    // 清空input
    input.value = ''
  }
}

// 删除图片
const handleDeleteImage = async (index) => {
  const img = uploadedImages.value[index]
  if (!img || !currentStrategyId.value) return

  try {
    await strategyApi.deletePicture(img.url, currentStrategyId.value)
    uploadedImages.value.splice(index, 1)

    // 如果删除了所有图片，重置话题选择
    if (uploadedImages.value.length === 0) {
      topicList.value = []
      selectedTopic.value = null
      isFirstUpload.value = true
    }
  } catch (error) {
    console.error('删除图片失败', error)
    showToast('删除图片失败')
  }
}

// 选择分类
const selectCategory = (category) => {
  if (selectedCategory.value?.id === category.id) {
    selectedCategory.value = null
  } else {
    selectedCategory.value = category
  }
}

// 选择话题
const selectTopic = (topic) => {
  if (selectedTopic.value?.id === topic.id) {
    selectedTopic.value = null
  } else {
    selectedTopic.value = topic
  }
}

// 打开商品选择器
const openProductSelector = async () => {
  showProductSelector.value = true
  // 初始化时选中已选择的商品
  tempSelectedProduct.value = selectedProduct.value
  await loadOwnedProducts()
  await loadFavoriteProducts()
}

// 商品 Tab 切换
const onProductTabChange = async (name) => {
  if (name === 'owned' && ownedProducts.value.length === 0) {
    await loadOwnedProducts()
  } else if (name === 'favorite' && favoriteProducts.value.length === 0) {
    await loadFavoriteProducts()
  }
}

// 加载我的商品
const loadOwnedProducts = async () => {
  loadingOwned.value = true
  try {
    const res = await orderApi.getMyOwnedSkus()
    ownedProducts.value = res || []
  } catch (error) {
    console.error('加载我的商品失败', error)
  } finally {
    loadingOwned.value = false
  }
}

// 加载收藏商品
const loadFavoriteProducts = async () => {
  loadingFavorite.value = true
  try {
    const res = await productApi.pageFavorite(1)
    favoriteProducts.value = res || []
  } catch (error) {
    console.error('加载收藏商品失败', error)
  } finally {
    loadingFavorite.value = false
  }
}

// 确认选择商品
const confirmProduct = () => {
  selectedProduct.value = tempSelectedProduct.value
  showProductSelector.value = false
}

// 移除已选商品
const removeProduct = () => {
  selectedProduct.value = null
  tempSelectedProduct.value = null
}

// 发布攻略
const handlePublish = async () => {
  if (!currentStrategyId.value || uploadedImages.value.length === 0) return

  // 标题是必填的
  if (!title.value.trim()) {
    showToast('请填写标题')
    return
  }

  publishing.value = true
  try {
    // 构建图片序列字符串（按顺序用逗号分隔图片ID）
    const picSequence = uploadedImages.value.map(img => img.id).join(',')

    // 调用更新接口
    const updateData = {
      id: currentStrategyId.value,
      title: title.value.trim(),
      picSequence
    }

    // 如果选择了分类，添加分类ID
    if (selectedCategory.value) {
      updateData.categoryId = selectedCategory.value.id
    }

    // 如果选择了话题，添加话题ID和话题名称
    if (selectedTopic.value) {
      updateData.topicId = selectedTopic.value.id
      updateData.topicName = selectedTopic.value.name
    }

    // 如果选择了商品，添加商品ID
    if (selectedProduct.value) {
      updateData.productId = selectedProduct.value.productId
    }

    // 如果有内容，添加内容
    if (content.value.trim()) {
      updateData.content = content.value.trim()
    }

    await strategyApi.update(updateData)

    // 调用发布接口
    await strategyApi.publish(currentStrategyId.value)
    showToast('已提交审核')

    // 清除草稿
    clearDraft()

    // 跳转到攻略详情页
    setTimeout(() => {
      router.replace(`/strategy/${currentStrategyId.value}`)
    }, 500)
  } catch (error) {
    console.error('发布失败', error)
    // 显示具体错误信息
    const errorMsg = error?.response?.data?.message || error?.response?.data?.msg || error?.message || '发布失败，请重试'
    showToast(errorMsg)
  } finally {
    publishing.value = false
  }
}

// 关闭页面
const handleClose = async () => {
  // 如果有内容，提示用户
  if (uploadedImages.value.length > 0 || content.value.trim()) {
    try {
      await showConfirmDialog({
        title: '确认退出？',
        message: '您编辑的内容将保存为草稿，下次可继续编辑'
      })
      // 保存草稿后退出
      saveDraft()
      appBack('/explore')
    } catch {
      // 用户取消
    }
  } else {
    // 没有内容，清除草稿后退出
    clearDraft()
    appBack('/explore')
  }
}

// 删除攻略
const handleDeleteStrategy = async () => {
  if (actionLoading.value) return
  if (!currentStrategyId.value) return

  try {
    await showConfirmDialog({
      title: '确认删除？',
      message: '删除后无法恢复，确认要删除这篇攻略吗？'
    })
  } catch {
    return
  }

  actionLoading.value = '正在删除攻略...'
  try {
    await strategyApi.removeById(currentStrategyId.value)
    showToast('删除成功')

    // 清除草稿
    clearDraft()

    // 返回上一页
    appBack('/explore')
  } catch (error) {
    console.error('删除失败', error)
    const errorMsg = error?.response?.data?.msg || error?.message || '删除失败，请重试'
    showToast(errorMsg)
  } finally {
    actionLoading.value = ''
  }
}
</script>

<style scoped>
.strategy-create-page {
  min-height: 100vh;
  background: #fff;
  display: flex;
  flex-direction: column;
}

/* 顶部导航栏 */
.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  border-bottom: 1px solid var(--bg);
  position: sticky;
  top: 0;
  background: #fff;
  z-index: 100;
}

.close-icon {
  font-size: 20px;
  color: #333;
  cursor: pointer;
}

.header-title {
  font-size: 16px;
  font-weight: 500;
}

/* 内容区域 */
.content {
  flex: 1;
  padding: 16px;
  overflow-y: auto;
}

/* 图片区域 */
.image-section {
  margin-bottom: 20px;
}

.thumbnail-list {
  display: flex;
  gap: 8px;
  overflow-x: auto;
  padding: 4px 0;
  scrollbar-width: none;
  -ms-overflow-style: none;
}

.thumbnail-list::-webkit-scrollbar {
  display: none;
}

.thumbnail-item {
  position: relative;
  width: 80px;
  height: 80px;
  flex-shrink: 0;
  border-radius: 8px;
  overflow: hidden;
  cursor: move;
  transition: transform 0.2s, box-shadow 0.2s;
}

.thumbnail-item:hover {
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
}

.thumbnail-item.dragging,
.thumbnail-item.dragged {
  opacity: 0.5;
  transform: scale(1.05);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.3);
  z-index: 100;
}

.thumbnail-item img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  pointer-events: auto;
}

.thumb-delete {
  position: absolute;
  top: 4px;
  right: 4px;
  background: rgba(0, 0, 0, 0.5);
  color: #fff;
  border-radius: 50%;
  width: 18px;
  height: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  cursor: pointer;
  z-index: 10;
}

.drag-handle {
  position: absolute;
  bottom: 4px;
  left: 4px;
  background: rgba(0, 0, 0, 0.5);
  color: #fff;
  border-radius: 4px;
  width: 20px;
  height: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  pointer-events: none;
}

.add-button {
  width: 80px;
  height: 80px;
  flex-shrink: 0;
  border: 1px dashed #ccc;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  color: #999;
  cursor: pointer;
  background: #f9f9f9;
}

.add-button span {
  font-size: 12px;
}

/* 标题输入区域 */
.title-section {
  margin-bottom: 16px;
}

.title-input {
  width: 100%;
  border: none;
  font-size: 18px;
  font-weight: 500;
  color: #333;
  outline: none;
  font-family: inherit;
}

.title-input::placeholder {
  color: #ccc;
}

/* 已选商品区域 */
.selected-product-section {
  margin-bottom: 16px;
  padding: 12px;
  background: #f8f8f8;
  border-radius: 8px;
}

.section-header {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  font-weight: 500;
  color: #333;
  margin-bottom: 12px;
}

.remove-product {
  margin-left: auto;
  color: #999;
  cursor: pointer;
}

.selected-product {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px;
  background: #fff;
  border-radius: 8px;
  cursor: pointer;
}

.selected-product img {
  width: 50px;
  height: 50px;
  object-fit: cover;
  border-radius: 4px;
}

.product-info {
  flex: 1;
  min-width: 0;
}

.product-name {
  font-size: 14px;
  color: #333;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.product-specs {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
}

.arrow-icon {
  color: #ccc;
}

/* 商品选择按钮 */
.product-selector-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 12px;
  margin-bottom: 16px;
  border: 1px dashed #ddd;
  border-radius: 8px;
  color: #666;
  font-size: 14px;
  cursor: pointer;
}

.product-selector-btn:hover {
  background: #f8f8f8;
}

/* 文字输入区域 */
.text-section {
  margin-bottom: 20px;
  position: relative;
}

.content-input {
  width: 100%;
  border: none;
  resize: none;
  font-size: 16px;
  line-height: 1.6;
  color: #333;
  outline: none;
  font-family: inherit;
}

.content-input::placeholder {
  color: #ccc;
}

.char-count {
  text-align: right;
  font-size: 12px;
  color: #ccc;
  margin-top: 8px;
}

/* 分类区域 */
.category-section {
  margin-top: 20px;
  padding-top: 20px;
  border-top: 1px solid var(--bg);
}

.category-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.category-item {
  padding: 8px 16px;
  background: var(--bg);
  border-radius: 4px;
  font-size: 14px;
  color: #666;
  cursor: pointer;
  transition: all 0.2s;
}

.category-item.active {
  background: var(--brand);
  color: #fff;
}

/* 话题区域 */
.topic-section {
  margin-top: 20px;
  padding-top: 20px;
  border-top: 1px solid var(--bg);
}

.topic-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.topic-list .van-tag {
  cursor: pointer;
}

/* 上传中弹窗 */
.upload-loading {
  padding: 30px 20px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
}

.upload-loading p {
  margin: 0;
  font-size: 14px;
  color: #666;
}

/* 商品选择弹窗 */
.product-selector-popup {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.popup-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px;
  border-bottom: 1px solid var(--bg);
}

.popup-title {
  font-size: 16px;
  font-weight: 500;
}

.product-list {
  flex: 1;
  overflow-y: auto;
  padding: 8px 0;
}

.product-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  border-bottom: 1px solid var(--bg);
  cursor: pointer;
}

.product-item.selected {
  background: #f0f7ff;
}

.product-item img {
  width: 50px;
  height: 50px;
  object-fit: cover;
  border-radius: 4px;
}

.product-item-info {
  flex: 1;
  min-width: 0;
}

.product-item-name {
  font-size: 14px;
  color: #333;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.product-item-specs,
.product-item-price {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
}

.empty-tip {
  text-align: center;
  padding: 40px 20px;
  color: #999;
  font-size: 14px;
}

/* 右下角浮动删除按钮 */
.float-delete-btn {
  position: fixed;
  bottom: 24px;
  right: 16px;
  width: 48px;
  height: 48px;
  background: #ee0a24;
  color: #fff;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  box-shadow: 0 4px 12px rgba(238, 10, 36, 0.4);
  z-index: 99;
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
}

.float-delete-btn:active {
  transform: scale(0.95);
}
</style>
