<template>
  <div class="product-detail-page">
    <van-sticky>
      <NavBar :left-arrow="true" @click-left="appBack()">
        <template #right>
          <van-icon name="ellipsis" size="18" />
        </template>
      </NavBar>
    </van-sticky>

    <div v-if="loading" class="loading">
      <van-loading size="24px">加载中...</van-loading>
    </div>

    <div v-else-if="product">
      <!-- 商品图片轮播 -->
      <van-swipe :autoplay="3000" :touchable="true" indicator-color="#fff" class="product-swipe">
        <van-swipe-item v-for="(img, index) in showImages" :key="index" @click="previewImage(index)">
          <img :src="img" />
        </van-swipe-item>
      </van-swipe>

      <!-- 促销标签 -->
      <div v-if="promotionTags.length" class="promotion-tags">
        <van-tag v-for="tag in promotionTags" :key="tag.type" :type="tag.color" size="medium">
          {{ tag.text }}
        </van-tag>
      </div>

      <!-- 商品信息 -->
      <div class="product-info">
        <div class="product-price-row">
          <span class="product-price">¥{{ formatPrice(product.price || productSkuPrice) }}</span>
          <span v-if="product.originalPrice" class="product-original">
            ¥{{ formatPrice(product.originalPrice) }}
          </span>
          <span v-if="product.promotionPrice && product.promotionPrice < product.price" class="product-promotion-price">
            活动价: ¥{{ formatPrice(product.promotionPrice) }}
          </span>
        </div>
        <div class="product-tags-row">
          <van-tag v-if="product.newStatus === 1" type="danger" size="small">新品</van-tag>
          <van-tag v-if="product.recommendStatus === 1" type="warning" size="small">推荐</van-tag>
          <van-tag v-if="product.previewStatus === 1" type="primary" size="small">预告</van-tag>
        </div>
        <h1 class="product-name">{{ product.name }}</h1>
        <p v-if="product.subTitle" class="product-subtitle">{{ product.subTitle }}</p>
        <div class="product-meta">
          <span class="sale-count">月销 {{ product.saleCount || 0 }}+</span>
          <span class="product-unit">单位: {{ product.unit }}</span>
        </div>
      </div>

      <!-- 服务保障 -->
      <div v-if="product.serviceValue" class="service-top-section">
        <div class="service-top-list">
          <span v-for="(service, index) in serviceList" :key="index" class="service-top-item">
            ✓ {{ service }}
          </span>
        </div>
      </div>

      <!-- 运费说明 -->
      <div v-if="freightInfo" class="freight-info-section">
        <span class="freight-info-label">运费</span>
        <span class="freight-info-text">{{ freightText }}</span>
      </div>

      <!-- 规格参数横向展示栏 -->
      <div v-if="attributes.length" class="attributes-bar" @click="showAttributesPopup = true">
        <div class="attributes-scroll">
          <div v-for="attr in attributes" :key="attr.attributeId" class="attribute-item">
            <span class="attr-name">{{ attr.attributeName }}</span>
            <span class="attr-value">{{ attr.value }}</span>
          </div>
        </div>
        <van-icon name="arrow-down" class="attr-arrow" />
      </div>

      <!-- 促销信息 -->
      <div v-if="hasPromotion" class="promotion-section">
        <van-cell-group inset>
          <van-cell v-if="product.promotionType === 4 && product.promotionStartTime && product.promotionEndTime" title="限时促销">
            <template #value>
              <span class="promotion-time">{{ formatPromotionTime(product.promotionStartTime) }} - {{ formatPromotionTime(product.promotionEndTime) }}</span>
            </template>
          </van-cell>
          <van-cell v-if="product.promotionLimit && product.promotionLimit > 0" title="限购">
            <template #value>
              <span class="limit-text">每人限购 {{ product.promotionLimit }} 件</span>
            </template>
          </van-cell>
          <van-cell v-if="product.giftPoint && product.giftPoint > 0" title="赠送积分">
            <template #value>
              <span class="gift-point">{{ product.giftPoint }} 积分</span>
            </template>
          </van-cell>
        </van-cell-group>
      </div>

      <!-- 攻略封面展示区 -->
      <div v-if="strategyCovers.length" class="strategy-section">
        <div class="strategy-header">
          <span class="strategy-title">商品开箱</span>
          <span class="strategy-more" @click="goToStrategyList">
            查看全部 <van-icon name="arrow" />
          </span>
        </div>
        <div class="strategy-covers">
          <div v-for="(cover, index) in strategyCovers" :key="index" class="strategy-cover" @click="goToStrategyDetail(cover)">
            <img :src="cover" :alt="'开箱' + (index + 1)" />
          </div>
        </div>
      </div>

      <!-- 商品评价区 -->
      <div class="product-comment-section">
        <div class="comment-header">
          <span class="comment-title">商品评价</span>
        </div>

        <!-- 评分数据 -->
        <div class="rating-summary">
          <div class="rating-left">
            <div class="rating-score">{{ displayRating }}</div>
            <van-rate :model-value="displayRating" readonly size="12" allow-half />
            <div class="rating-count-text">{{ commentRating?.rateCount || commentRating?.totalCount || 0 }}条评价</div>
          </div>
          <div class="rating-bars">
            <div class="rating-bar-item">
              <span class="star-label">5星</span>
              <div class="bar-track">
                <div class="bar-fill" :style="{ width: getStarPercent(5) + '%' }"></div>
              </div>
              <span class="star-count">{{ commentRating?.fiveStarCount || 0 }}</span>
            </div>
            <div class="rating-bar-item">
              <span class="star-label">4星</span>
              <div class="bar-track">
                <div class="bar-fill" :style="{ width: getStarPercent(4) + '%' }"></div>
              </div>
              <span class="star-count">{{ commentRating?.fourStarCount || 0 }}</span>
            </div>
            <div class="rating-bar-item">
              <span class="star-label">3星</span>
              <div class="bar-track">
                <div class="bar-fill" :style="{ width: getStarPercent(3) + '%' }"></div>
              </div>
              <span class="star-count">{{ commentRating?.threeStarCount || 0 }}</span>
            </div>
            <div class="rating-bar-item">
              <span class="star-label">2星</span>
              <div class="bar-track">
                <div class="bar-fill" :style="{ width: getStarPercent(2) + '%' }"></div>
              </div>
              <span class="star-count">{{ commentRating?.twoStarCount || 0 }}</span>
            </div>
            <div class="rating-bar-item">
              <span class="star-label">1星</span>
              <div class="bar-track">
                <div class="bar-fill" :style="{ width: getStarPercent(1) + '%' }"></div>
              </div>
              <span class="star-count">{{ commentRating?.oneStarCount || 0 }}</span>
            </div>
          </div>
        </div>

        <!-- 筛选排序栏 -->
        <div class="comment-filter-bar">
          <!-- 评分筛选 -->
          <div class="filter-row">
            <div class="filter-scroll">
              <div
                v-for="option in starFilterOptions"
                :key="'star-' + (option.value ?? 'all')"
                class="filter-chip"
                :class="{ active: commentFilterStar === option.value }"
                @click="setFilterStar(option.value)"
              >
                {{ option.text }}
              </div>
            </div>
          </div>
          <!-- 排序选项 -->
          <div class="filter-row">
            <div class="filter-scroll">
              <div
                v-for="option in sortOptions"
                :key="'sort-' + option.value"
                class="filter-chip"
                :class="{ active: commentSortField === option.value }"
                @click="setSortField(option.value)"
              >
                {{ option.label }}
              </div>
              <div class="filter-divider"></div>
              <div class="filter-chip sort-toggle" @click="toggleSortDirection">
                {{ commentSortAsc ? '↑ 正序' : '↓ 倒序' }}
              </div>
            </div>
          </div>
        </div>

        <!-- 评价列表 -->
        <div class="comment-list">
          <div v-for="comment in commentList" :key="comment.id" class="comment-item">
            <div class="comment-user-info">
              <img :src="comment.memberAvatar || defaultAvatar" class="comment-avatar" />
              <div class="comment-user-detail">
                <div class="comment-user-name">{{ comment.memberName }}</div>
                <van-rate v-model="comment.star" readonly size="10" />
              </div>
              <div class="comment-time">{{ formatCommentTime(comment.createTime) }}</div>
            </div>
            <div v-if="comment.content" class="comment-content-text">{{ comment.content }}</div>

            <!-- 评价图片 -->
            <div v-if="comment.pictures && comment.pictures.length" class="comment-pictures">
              <img v-for="(pic, idx) in comment.pictures.slice(0, 3)" :key="idx" :src="pic" @click="previewCommentPictures(comment.pictures, idx)" />
            </div>

            <!-- 评价回复 -->
            <div v-if="comment.replyCount > 0" class="reply-list">
              <div v-if="!comment.showAllReplies" class="expand-replies" @click="expandReplies(comment)">
                {{ comment.repliesLoading ? '加载中...' : `展开${comment.replyCount}条回复` }}
              </div>
              <div v-else class="replies-container">
                <div v-for="reply in comment.replies" :key="reply.id" class="reply-item">
                  <div class="reply-header">
                    <span class="reply-user">{{ reply.memberName }}</span>
                    <span class="reply-time">{{ formatCommentTime(reply.createTime) }}</span>
                  </div>
                  <div class="reply-content">{{ reply.content }}</div>
                </div>
                <div v-if="comment.hasMoreReplies" class="expand-replies" @click="loadMoreReplies(comment)">
                  {{ comment.repliesLoading ? '加载中...' : '加载更多' }}
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 加载更多 -->
        <div v-if="commentLoading" class="load-more">
          <van-loading size="20px">加载中...</van-loading>
        </div>
        <div v-else-if="commentFinished && commentList.length > 0" class="load-more finished">
          没有更多评价了
        </div>
        <van-empty v-if="!commentLoading && commentList.length === 0" description="暂无评价" />
      </div>

      <!-- 商品讨论区 -->
      <div class="discussion-section">
        <div class="discussion-header">
          <span class="discussion-title">商品讨论</span>
        </div>

        <!-- 讨论列表 -->
        <div class="discussion-list">
          <div v-for="discussion in discussionList" :key="discussion.id" class="discussion-item">
            <div class="discussion-main">
              <img :src="discussion.memberAvatar || defaultAvatar" class="discussion-avatar" />
              <div class="discussion-content-wrapper">
                <div class="discussion-user-row">
                  <span class="discussion-user-name">{{ discussion.memberName }}</span>
                  <span class="discussion-time">{{ formatCommentTime(discussion.createTime) }}</span>
                </div>
                <div class="discussion-content">{{ discussion.content }}</div>
                <div class="discussion-actions">
                  <span class="discussion-action" @click="likeDiscussion(discussion)">
                    <van-icon :name="discussion.likeStatus ? 'good-job' : 'good-job-o'" :color="discussion.likeStatus ? '#ff6a00' : '#999'" />
                    {{ discussion.likeCount || 0 }}
                  </span>
                  <span class="discussion-action" @click="showReplyInput(discussion)">
                    <van-icon name="chat-o" />
                    回复
                  </span>
                  <span v-if="discussion.replyCount > 0 && !discussion.showReplies" class="discussion-action-expand" @click="expandDiscussionReplies(discussion)">
                    展开{{ discussion.replyCount }}条回复
                  </span>
                </div>
              </div>
            </div>

            <!-- 讨论回复列表 -->
            <div v-if="discussion.showReplies && discussion.replies.length > 0" class="discussion-replies">
              <div v-for="reply in discussion.replies" :key="reply.id" class="discussion-reply-item">
                <img :src="reply.memberAvatar || defaultAvatar" class="reply-avatar" />
                <div class="reply-content-wrapper">
                  <div class="reply-user-row">
                    <span class="reply-user-name">{{ reply.memberName }}</span>
                    <span class="reply-time">{{ formatCommentTime(reply.createTime) }}</span>
                  </div>
                  <div class="reply-content-text">{{ reply.content }}</div>
                  <div class="reply-actions">
                    <span class="reply-action" @click="likeDiscussionReply(reply)">
                      <van-icon :name="reply.likeStatus ? 'good-job' : 'good-job-o'" :color="reply.likeStatus ? '#ff6a00' : '#999'" />
                      {{ reply.likeCount || 0 }}
                    </span>
                  </div>
                </div>
              </div>
              <div v-if="discussion.hasMoreReplies" class="load-more-replies" @click="loadMoreDiscussionReplies(discussion)">
                {{ discussion.repliesLoading ? '加载中...' : '加载更多回复' }}
              </div>
            </div>
          </div>
        </div>

        <!-- 加载更多 -->
        <div v-if="discussionLoading" class="load-more">
          <van-loading size="20px">加载中...</van-loading>
        </div>
        <div v-else-if="discussionFinished && discussionList.length > 0" class="load-more finished">
          没有更多讨论了
        </div>
        <van-empty v-if="!discussionLoading && discussionList.length === 0" description="暂无讨论，来发表第一条吧" />
      </div>

      <!-- 发布讨论输入框 -->
      <div v-show="replyingTo" ref="discussionInputRef" class="discussion-input-bar">
        <van-field
          v-model="discussionContent"
          :placeholder="`回复 ${replyingTo?.memberName || ''}`"
          :maxlength="500"
          rows="1"
          autosize
          type="textarea"
        />
        <van-button type="default" size="small" @click="cancelReply">
          取消
        </van-button>
        <van-button type="primary" size="small" @click="submitDiscussion" :disabled="!discussionContent.trim()">
          回复
        </van-button>
      </div>

      <!-- 品牌信息 -->
      <div v-if="product.brandName" class="brand-section">
        <van-cell-group inset>
          <van-cell title="品牌" :value="product.brandName" is-link />
        </van-cell-group>
      </div>


      <!-- 商品详情 -->
      <div class="product-detail">
        <van-tabs v-model:active="activeTab" sticky offset-top="46">
          <van-tab title="">
            <div class="detail-images">
              <img v-for="(img, index) in detailImages" :key="index" :src="img" />
            </div>
          </van-tab>
        </van-tabs>
      </div>
    </div>

    <!-- 规格参数弹窗 -->
    <van-popup v-model:show="showAttributesPopup" position="bottom" round :style="{ maxHeight: '60vh' }">
      <div class="attributes-popup">
        <div class="attributes-popup-header">
          <span class="attributes-popup-title">规格参数</span>
          <van-icon name="cross" @click="showAttributesPopup = false" />
        </div>
        <div class="attributes-popup-content">
          <van-cell-group inset>
            <van-cell
              v-for="attr in attributes"
              :key="attr.attributeId"
              :title="attr.attributeName"
              :value="attr.value"
            />
          </van-cell-group>
        </div>
      </div>
    </van-popup>

    <!-- 底部操作栏 -->
    <van-action-sheet v-model:show="showSkuPopup" title="选择规格">
      <div class="sku-popup">
        <div class="selected-info">
          <img :src="selectedSku?.picture || product?.cover" class="sku-cover" />
          <div class="sku-info">
            <div class="sku-price">¥{{ formatPrice(productSkuPrice || product?.price) }}</div>
            <div class="sku-stock">库存: {{ selectedSku?.stock ?? '请选择规格' }}</div>
            <div v-if="selectedSpecs" class="sku-specs">{{ selectedSpecs }}</div>
          </div>
        </div>

        <div v-for="group in skuGroups" :key="group.key" class="sku-group">
          <div class="sku-group-title">{{ group.label }}</div>
          <div class="sku-options">
            <div
              v-for="option in group.options"
              :key="option.value"
              class="sku-option"
              :class="{ active: isOptionSelected(group.key, option.value), disabled: option.disabled }"
              @click="!option.disabled && selectOption(group.key, option.value)"
            >
              {{ option.label }}
            </div>
          </div>
        </div>

        <div class="quantity-row">
          <span>数量</span>
          <van-stepper v-model="quantity" :min="1" :max="selectedSku?.stock || 99" />
        </div>

        <div class="sku-actions">
          <van-button type="primary" block @click="onAddToCart">加入购物车</van-button>
          <van-button type="danger" block @click="onBuyNow">立即购买</van-button>
        </div>
      </div>
    </van-action-sheet>

    <!-- 底部导航 -->
    <van-tabbar>
      <van-tabbar-item icon="chat-o" @click="goChat">客服</van-tabbar-item>
      <van-tabbar-item icon="cart-o" :badge="cartCount" @click="goCart">购物车</van-tabbar-item>
      <van-tabbar-item @click="toggleFavorite">
        <template #icon>
          <van-icon :name="isFavorited ? 'star' : 'star-o'" :color="isFavorited ? '#ff6a00' : ''" />
        </template>
        <span :style="{ color: isFavorited ? '#ff6a00' : '' }">{{ isFavorited ? '已收藏' : '收藏' }}</span>
      </van-tabbar-item>
      <van-tabbar-item>
        <template #default>
          <div class="buy-buttons">
            <van-button type="warning" @click="showSkuPopup = true">加入购物车</van-button>
            <van-button type="danger" @click="showSkuPopup = true">立即购买</van-button>
          </div>
        </template>
      </van-tabbar-item>
    </van-tabbar>

    <LoadingOverlay :show="!!actionLoading" :text="actionLoading" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast, showImagePreview } from 'vant'
import { productApi, productCommentApi, productReplyApi, discussionApi, likeApi, favoriteProductApi, freightApi } from '@/api'
import { useCartStore, useAuthStore } from '@/stores'
import NavBar from '@/components/common/NavBar.vue'
import LoadingOverlay from '@/components/common/LoadingOverlay.vue'
import { appBack } from '@/utils/navigation'

const route = useRoute()
const router = useRouter()
const cartStore = useCartStore()
const authStore = useAuthStore()

const discussionInputRef = ref(null)

const productId = computed(() => Number(route.params.id))
const product = ref(null)
const freightInfo = ref(null)
const skuList = ref([])
const loading = ref(true)
const activeTab = ref(0)
const actionLoading = ref('')
const showSkuPopup = ref(false)
const showAttributesPopup = ref(false)
const quantity = ref(1)

const selectedOptions = ref({})
const selectedSku = ref(null)

// 收藏状态
const isFavorited = ref(false)

// 评论相关
const commentList = ref([])
const commentRating = ref(null)
const commentLoading = ref(false)
const commentFinished = ref(false)
const lastCommentId = ref(null)
const lastCommentValue = ref(null) // 用于排序游标的最后排序值
const defaultAvatar = 'https://fastly.jsdelivr.net/npm/@vant/assets/user-inactive.png'

// 讨论相关
const discussionList = ref([])
const discussionLoading = ref(false)
const discussionFinished = ref(false)
const lastDiscussionCurrent = ref(null)
const discussionContent = ref('')
const replyingTo = ref(null) // 正在回复的讨论对象

// 评论筛选和排序
const commentFilterStar = ref(null) // 当前筛选的评分，null表示全部
const commentSortField = ref('id') // 排序字段: id, reply_count, create_time
const commentSortAsc = ref(false) // 排序方向: false=倒序, true=正序

// 排序选项
const sortOptions = [
  { label: '默认', value: 'id' },
  { label: '回复数', value: 'reply_count' },
  { label: '最新', value: 'create_time' }
]

// 评分筛选选项
const starFilterOptions = [
  { text: '全部评分', value: null },
  { text: '5星', value: 5 },
  { text: '4星', value: 4 },
  { text: '3星', value: 3 },
  { text: '2星', value: 2 },
  { text: '1星', value: 1 }
]

// 排序方向标题
const sortDirectionTitle = computed(() => {
  return commentSortAsc.value ? '正序' : '倒序'
})

// 切换排序方向
const toggleSortDirection = () => {
  commentSortAsc.value = !commentSortAsc.value
  resetComments()
}

// 重置评论列表
const resetComments = () => {
  commentList.value = []
  lastCommentId.value = null
  lastCommentValue.value = null
  commentFinished.value = false
  fetchComments()
}

// 设置评分筛选
const setFilterStar = (value) => {
  commentFilterStar.value = value
  resetComments()
}

// 设置排序字段
const setSortField = (value) => {
  commentSortField.value = value
  resetComments()
}

const showImages = computed(() => {
  return product.value?.showImages || product.value?.showPhotoList || [product.value?.cover].filter(Boolean) || []
})

const detailImages = computed(() => {
  return product.value?.detailImages || product.value?.detailPhotoList || []
})

const attributes = computed(() => {
  const list = product.value?.attributeValueDTOList || []
  // 将后端的attributeValue映射为value以便显示
  return list.map(attr => ({
    ...attr,
    value: attr.attributeValue
  }))
})

const cartCount = computed(() => cartStore.count)

const productSkuPrice = computed(() => {
  return selectedSku.value?.price || product.value?.price
})

// 促销标签
const promotionTags = computed(() => {
  const tags = []
  if (product.value?.newStatus === 1) {
    tags.push({ type: 'new', text: '新品', color: 'danger' })
  }
  if (product.value?.recommendStatus === 1) {
    tags.push({ type: 'recommend', text: '推荐', color: 'warning' })
  }
  if (product.value?.previewStatus === 1) {
    tags.push({ type: 'preview', text: '预告', color: 'primary' })
  }
  const promotionType = product.value?.promotionType
  if (promotionType === 1) {
    tags.push({ type: 'promotion', text: '促销中', color: 'danger' })
  } else if (promotionType === 2) {
    tags.push({ type: 'ladder', text: '阶梯价', color: 'success' })
  } else if (promotionType === 3) {
    tags.push({ type: 'full', text: '满减', color: 'success' })
  } else if (promotionType === 4) {
    tags.push({ type: 'flash', text: '限时特惠', color: 'danger' })
  }
  return tags
})

// 是否有促销活动
const hasPromotion = computed(() => {
  return product.value?.promotionType &&
         product.value?.promotionType > 0 &&
         product.value?.promotionType !== 1
})

// 运费说明文案
const freightText = computed(() => {
  const freight = freightInfo.value
  if (!freight) return ''
  const isPiece = freight.chargeType === 1
  const unit = isPiece ? '件' : 'kg'
  const firstLabel = isPiece ? '首件' : '首重'
  const continueLabel = isPiece ? '续件' : '续重'
  const baseFee = Number(freight.firstFee || 0)
  const continueFee = Number(freight.continueFee || 0)
  const parts = []
  if (baseFee === 0 && continueFee === 0) {
    parts.push('包邮')
  } else {
    parts.push(`${firstLabel}${Number(freight.firstWeight || 0)}${unit} ¥${Number(freight.firstFee || 0).toFixed(2)}`)
    parts.push(`${continueLabel}${Number(freight.continueWeight || 0)}${unit} ¥${Number(freight.continueFee || 0).toFixed(2)}`)
  }
  if (freight.freeThreshold) {
    parts.push(`满¥${Number(freight.freeThreshold).toFixed(2)}包邮`)
  }
  if (freight.freeQuantity) {
    parts.push(`满${freight.freeQuantity}件包邮`)
  }
  const regionRules = (freight.regions || []).filter(rule => rule.deliverable === 0)
  if (regionRules.length) {
    parts.push(`部分地区暂不支持配送`)
  }
  return parts.join('，')
})

// 服务保障列表
const serviceList = computed(() => {
  if (!product.value?.serviceValue) return []
  const serviceMap = {
    '1': '7天无理由',
    '2': '急速退款',
    '3': '包邮'
  }
  const items = product.value.serviceValue.split(';').filter(Boolean)
  // 先尝试映射，如果映射不到就直接使用原始值
  return items.map(key => {
    const trimmed = key.trim()
    return serviceMap[trimmed] || trimmed
  }).filter(Boolean)
})

// 攻略封面列表
const strategyCovers = computed(() => {
  return product.value?.strategyCoverList || []
})

// 显示评分
const displayRating = computed(() => {
  return commentRating.value?.rating ?? commentRating.value?.averageScore ?? 0
})

// 获取星级百分比
const getStarPercent = (star) => {
  const totalCount = commentRating.value?.rateCount || commentRating.value?.totalCount || 0
  if (totalCount === 0) return 0
  const starCount = commentRating.value?.[`${star}StarCount`] || 0
  return Math.round((starCount / totalCount) * 100)
}

const selectedSpecs = computed(() => {
  return Object.values(selectedOptions.value).join(' / ')
})

const skuGroups = computed(() => {
  if (!skuList.value.length) return []

  // 后端saleValue格式: "原色钛金属;256GB" 用分号分隔规格值
  const groups = []
  const specLabels = ['颜色', '存储', '尺寸', '版本'] // 可推断的规格标签

  // 获取规格维度数量（按第一个SKU的分号数）
  const firstSku = skuList.value[0]
  let specValues = []

  // 尝试解析saleValue（分号分隔格式）
  if (firstSku?.saleValue && typeof firstSku.saleValue === 'string') {
    if (firstSku.saleValue.includes(';')) {
      specValues = firstSku.saleValue.split(';').map(s => s.trim())
    } else {
      specValues = [firstSku.saleValue]
    }
  }
  // 兼容specs字段
  else if (firstSku?.specs && typeof firstSku.specs === 'string') {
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

  // 解析SKU规格值的辅助函数
  const getSkuValues = (sku) => {
    if (sku.saleValue && typeof sku.saleValue === 'string' && sku.saleValue.includes(';')) {
      return sku.saleValue.split(';').map(s => s.trim())
    } else if (sku.specs && typeof sku.specs === 'string' && sku.specs.includes(';')) {
      return sku.specs.split(';').map(s => s.trim())
    }
    return []
  }

  // 获取当前已选中的规格（按维度索引）
  const selectedIndex = Object.keys(selectedOptions.value).map(key => {
    const match = key.match(/spec_(\d+)/)
    return match ? parseInt(match[1]) : -1
  })

  const selectedValuesByIndex = {}
  Object.entries(selectedOptions.value).forEach(([key, val]) => {
    const match = key.match(/spec_(\d+)/)
    if (match) {
      selectedValuesByIndex[parseInt(match[1])] = val
    }
  })

  // 为每个维度创建规格组
  specValues.forEach((_, index) => {
    // 收集该维度所有唯一值
    const allOptions = [...new Set(skuList.value.map(sku => {
      const values = getSkuValues(sku)
      return values[index] || null
    }).filter(Boolean))]

    // 计算每个选项是否可用（与当前已选的其他规格组合是否存在）
    const options = allOptions.map(val => {
      // 检查是否存在包含当前选项和已选其他规格的SKU
      const isAvailable = skuList.value.some(sku => {
        const values = getSkuValues(sku)
        // 必须包含当前选项
        if (values[index] !== val) return false
        // 其他已选维度也要匹配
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

const formatPrice = (price) => {
  if (!price) return '0.00'
  return Number(price).toFixed(2)
}

// 格式化促销时间
const formatPromotionTime = (timeStr) => {
  if (!timeStr) return ''
  try {
    const date = new Date(timeStr)
    return `${date.getMonth() + 1}/${date.getDate()}`
  } catch {
    return timeStr
  }
}

const isOptionSelected = (key, value) => {
  return selectedOptions.value[key] === value
}

const selectOption = (key, value) => {
  selectedOptions.value[key] = value
  updateSelectedSku()
}

const updateSelectedSku = () => {
  if (!skuList.value.length) return

  // 获取选中的规格值（按顺序）
  const selectedValues = Object.keys(selectedOptions.value)
    .sort((a, b) => {
      const aIndex = parseInt(a.replace('spec_', ''))
      const bIndex = parseInt(b.replace('spec_', ''))
      return aIndex - bIndex
    })
    .map(key => selectedOptions.value[key])

  const selected = skuList.value.find(sku => {
    // 解析SKU的saleValue（分号分隔格式）
    let skuValues = []
    if (sku.saleValue && typeof sku.saleValue === 'string') {
      skuValues = sku.saleValue.split(';').map(s => s.trim())
    } else if (sku.specs && typeof sku.specs === 'string') {
      skuValues = sku.specs.split(';').map(s => s.trim())
    }

    // 检查是否匹配所有选中的规格
    return skuValues.length === selectedValues.length &&
      skuValues.every((val, index) => val === selectedValues[index])
  })

  selectedSku.value = selected
}

const previewImage = (index) => {
  showImagePreview({
    images: showImages.value,
    startPosition: index
  })
}

const onAddToCart = async () => {
  if (actionLoading.value) return
  if (!authStore.isLogin) {
    router.push({ name: 'Login', query: { redirect: route.fullPath } })
    return
  }

  if (!selectedSku.value) {
    showToast('请选择规格')
    return
  }

  actionLoading.value = '正在加入购物车...'
  try {
    await cartStore.add({
      productId: productId.value,
      skuId: selectedSku.value.id,
      skuCode: selectedSku.value.skuCode || '',
      // 优先使用saleValue，兼容specs
      specs: selectedSku.value.saleValue || selectedSku.value.specs,
      quantity: quantity.value
    })
    showSkuPopup.value = false
    // 显示商品名称和规格
    const specs = selectedSpecs.value
    showToast({
      type: 'success',
      message: `已加入购物车：${product.value?.name || ''}${specs ? ' - ' + specs : ''}`,
      duration: 2000
    })
  } catch (error) {
    console.error('加入购物车失败', error)
    showToast('加入购物车失败')
  } finally {
    actionLoading.value = ''
  }
}

const onBuyNow = () => {
  if (!authStore.isLogin) {
    router.push({ name: 'Login', query: { redirect: route.fullPath } })
    return
  }

  if (!selectedSku.value) {
    showToast('请选择规格')
    return
  }

  // 单独购买：传递CartDTO所需的所有字段
  router.push({
    name: 'OrderConfirm',
    query: {
      // CartDTO 字段
      productId: productId.value,
      skuId: selectedSku.value.id,
      skuCode: selectedSku.value.skuCode || '',
      specs: selectedSku.value.saleValue || selectedSku.value.specs || '',
      quantity: quantity.value,
      // 标记为单独购买
      type: 'direct'
    }
  })
}

const goShop = () => {
  showToast('店铺功能开发中')
}

const goChat = () => {
  router.push({
    name: 'CustomerService',
    query: { productId: productId.value }
  })
}

const goCart = () => {
  router.push('/cart')
}

// 跳转到攻略列表页
const goToStrategyList = () => {
  router.push({
    name: 'StrategyList',
    query: { productId: productId.value }
  })
}

// 跳转到攻略详情（需要根据实际情况实现）
const goToStrategyDetail = (coverUrl) => {
  // 这里可以根据实际需求跳转到对应的攻略详情页
  // 目前暂时只显示提示
  showToast('查看攻略详情')
}

const fetchProductDetail = async () => {
  loading.value = true
  try {
    const data = await productApi.getDetailById(productId.value)
    product.value = data
    skuList.value = data?.skuStockDTOList || []
    // 设置收藏状态（注意后端字段名是 favouriteStatus，类型为 Boolean）
    isFavorited.value = data?.favouriteStatus === true
    // 运费模板信息（失败不影响商品详情展示）
    if (data?.freightId) {
      try {
        freightInfo.value = await freightApi.getById(data.freightId)
      } catch (error) {
        console.warn('获取运费信息失败', error)
      }
    }
  } catch (error) {
    console.error('获取商品详情失败', error)
    showToast('获取商品详情失败')
  } finally {
    loading.value = false
  }
}

// 切换收藏状态
const toggleFavorite = async () => {
  if (!authStore.isLogin) {
    router.push({ name: 'Login', query: { redirect: route.fullPath } })
    return
  }

  try {
    await favoriteProductApi.toggle(productId.value)
    isFavorited.value = !isFavorited.value
    showToast({
      type: 'success',
      message: isFavorited.value ? '已收藏' : '已取消收藏'
    })
  } catch (error) {
    console.error('收藏操作失败', error)
    showToast('操作失败，请重试')
  }
}

// 格式化评论时间
const formatCommentTime = (timeStr) => {
  if (!timeStr) return ''
  const date = new Date(timeStr)
  const now = new Date()
  const diff = now - date
  const days = Math.floor(diff / (1000 * 60 * 60 * 24))
  if (days === 0) return '今天'
  if (days === 1) return '昨天'
  if (days < 7) return `${days}天前`
  return `${date.getMonth() + 1}月${date.getDate()}日`
}

// 获取商品评价评分
const fetchCommentRating = async () => {
  try {
    const data = await productCommentApi.getCommentRating(productId.value)
    commentRating.value = data
  } catch (error) {
    console.error('获取评价评分失败', error)
  }
}

// 获取商品评价
const fetchComments = async () => {
  if (commentLoading.value || commentFinished.value) return

  commentLoading.value = true
  try {
    const params = {
      productId: productId.value,
      size: 10
    }

    // 添加评分筛选
    if (commentFilterStar.value !== null) {
      params.star = commentFilterStar.value
    }

    // 添加排序字段
    if (commentSortField.value) {
      params.order = commentSortField.value
    }

    // 添加排序方向
    if (commentSortAsc.value !== null) {
      params.ascStatus = commentSortAsc.value
    }

    // 添加游标参数（用于滚动分页）
    if (lastCommentId.value) {
      params.lastId = lastCommentId.value
    }
    if (lastCommentValue.value) {
      params.lastValue = lastCommentValue.value
    }

    const data = await productCommentApi.rollPageByProductId(params)
    if (data && data.length > 0) {
      // 初始化评论属性
      data.forEach(comment => {
        comment.replies = []
        comment.showAllReplies = false
        comment.repliesLoaded = false
        comment.repliesLoading = false
        comment.lastReplyId = null
        comment.hasMoreReplies = false
        // 解析图片
        if (comment.pictures) {
          try {
            comment.pictures = typeof comment.pictures === 'string'
              ? JSON.parse(comment.pictures)
              : comment.pictures
          } catch {
            comment.pictures = []
          }
        } else {
          comment.pictures = []
        }
      })

      commentList.value.push(...data)
      lastCommentId.value = data[data.length - 1].id
      // 更新游标值（用于排序字段的值）
      if (commentSortField.value === 'reply_count') {
        lastCommentValue.value = data[data.length - 1].replyCount
      } else if (commentSortField.value === 'create_time') {
        lastCommentValue.value = data[data.length - 1].createTime
      } else {
        lastCommentValue.value = null
      }
      if (data.length < 10) {
        commentFinished.value = true
      }
    } else {
      commentFinished.value = true
    }
  } catch (error) {
    console.error('获取评价失败', error)
  } finally {
    commentLoading.value = false
  }
}

// 加载回复
const loadReplies = async (comment) => {
  if (comment.repliesLoading) return

  comment.repliesLoading = true
  try {
    const result = await productReplyApi.rollPage({
      lastId: comment.lastReplyId
    }, comment.id)
    if (result && result.length > 0) {
      comment.replies.push(...result)
      comment.lastReplyId = result[result.length - 1].id
      comment.hasMoreReplies = result.length >= 10
    } else {
      comment.hasMoreReplies = false
    }
  } catch (error) {
    console.error('获取回复失败', error)
    showToast('获取回复失败')
  } finally {
    comment.repliesLoading = false
    comment.repliesLoaded = true
  }
}

// 展开回复
const expandReplies = (comment) => {
  comment.showAllReplies = true
  if (!comment.repliesLoaded) {
    loadReplies(comment)
  }
}

// 加载更多回复
const loadMoreReplies = (comment) => {
  loadReplies(comment)
}

// 预览评价图片
const previewCommentPictures = (pictures, index) => {
  showImagePreview({
    images: pictures,
    startPosition: index
  })
}

// 获取商品讨论
const fetchDiscussions = async () => {
  if (discussionLoading.value || discussionFinished.value) return

  discussionLoading.value = true
  try {
    const current = lastDiscussionCurrent.value || 1
    const data = await discussionApi.page({
      current,
      productId: productId.value
    })
    if (data && data.length > 0) {
      // 初始化讨论属性
      data.forEach(discussion => {
        discussion.replies = []
        discussion.showReplies = false
        discussion.repliesLoaded = false
        discussion.repliesLoading = false
        discussion.lastReplyCurrent = null
        discussion.hasMoreReplies = false
      })
      discussionList.value.push(...data)
      lastDiscussionCurrent.value = current + 1
      if (data.length < 10) {
        discussionFinished.value = true
      }
    } else {
      discussionFinished.value = true
    }
  } catch (error) {
    console.error('获取讨论失败', error)
  } finally {
    discussionLoading.value = false
  }
}

// 展开讨论回复
const expandDiscussionReplies = async (discussion) => {
  discussion.showReplies = true
  if (!discussion.repliesLoaded) {
    discussion.repliesLoading = true
    try {
      const current = discussion.lastReplyCurrent || 1
      const data = await discussionApi.pageReply({
        current,
        ownerId: discussion.id
      })
      if (data && data.length > 0) {
        // 初始化回复点赞属性
        data.forEach(reply => {
          reply.likeStatus = reply.likeStatus || false
          reply.likeCount = reply.likeCount || 0
        })
        discussion.replies = data
        discussion.lastReplyCurrent = current + 1
        discussion.hasMoreReplies = data.length >= 10
      }
    } catch (error) {
      console.error('获取讨论回复失败', error)
      showToast('获取回复失败')
    } finally {
      discussion.repliesLoading = false
      discussion.repliesLoaded = true
    }
  }
}

// 加载更多讨论回复
const loadMoreDiscussionReplies = async (discussion) => {
  if (discussion.repliesLoading) return
  discussion.repliesLoading = true
  try {
    const data = await discussionApi.pageReply({
      current: discussion.lastReplyCurrent,
      ownerId: discussion.id
    })
    if (data && data.length > 0) {
      // 初始化回复点赞属性
      data.forEach(reply => {
        reply.likeStatus = reply.likeStatus || false
        reply.likeCount = reply.likeCount || 0
      })
      discussion.replies.push(...data)
      discussion.lastReplyCurrent++
      discussion.hasMoreReplies = data.length >= 10
    } else {
      discussion.hasMoreReplies = false
    }
  } catch (error) {
    console.error('获取讨论回复失败', error)
  } finally {
    discussion.repliesLoading = false
  }
}

// 显示回复输入框
const showReplyInput = (discussion) => {
  replyingTo.value = discussion
  discussionContent.value = ''
  // 滚动到输入框
  nextTick(() => {
    discussionInputRef.value?.scrollIntoView({ behavior: 'smooth', block: 'end' })
  })
}

// 点赞讨论
const likeDiscussion = async (discussion) => {
  if (!authStore.isLogin) {
    router.push({ name: 'Login', query: { redirect: route.fullPath } })
    return
  }
  if (discussion.memberId === authStore.userId) {
    showToast('不能给自己点赞')
    return
  }

  try {
    await likeApi.like(
      discussion.id,      // 讨论ID
      discussion.memberId, // 作者ID
      4,                   // LikeEnum.DISCUSSION
      0                    // categoryId（讨论不需要，但后端要求必填，传0）
    )

    // 切换点赞状态
    discussion.likeStatus = !discussion.likeStatus
    // 更新点赞数
    if (discussion.likeStatus) {
      discussion.likeCount = (discussion.likeCount || 0) + 1
    } else {
      discussion.likeCount = Math.max(0, (discussion.likeCount || 0) - 1)
    }
  } catch (error) {
    console.error('点赞失败', error)
    showToast('操作失败')
  }
}

// 点赞讨论回复
const likeDiscussionReply = async (reply) => {
  if (!authStore.isLogin) {
    router.push({ name: 'Login', query: { redirect: route.fullPath } })
    return
  }
  if (reply.memberId === authStore.userId) {
    showToast('不能给自己点赞')
    return
  }

  try {
    await likeApi.like(
      reply.id,             // 回复ID
      reply.memberId,       // 作者ID
      5,                    // LikeEnum.DISCUSSION_REPLY
      0                     // categoryId（回复不需要，但后端要求必填，传0）
    )

    // 切换点赞状态
    reply.likeStatus = !reply.likeStatus
    // 更新点赞数
    if (reply.likeStatus) {
      reply.likeCount = (reply.likeCount || 0) + 1
    } else {
      reply.likeCount = Math.max(0, (reply.likeCount || 0) - 1)
    }
  } catch (error) {
    console.error('点赞失败', error)
    showToast('操作失败')
  }
}

// 发布讨论
const submitDiscussion = async () => {
  if (actionLoading.value) return
  if (!authStore.isLogin) {
    router.push({ name: 'Login', query: { redirect: route.fullPath } })
    return
  }

  const content = discussionContent.value.trim()
  if (!content) {
    showToast('请输入讨论内容')
    return
  }

  actionLoading.value = replyingTo.value ? '正在回复...' : '正在发布...'
  try {
    // 判断是回复还是发布新讨论
    if (replyingTo.value) {
      // 回复讨论
      await discussionApi.add({
        productId: productId.value,
        content,
        level: 1,
        ownerId: replyingTo.value.id
      })
      showToast('回复成功')
      // 刷新该讨论的回复列表
      replyingTo.value.repliesLoaded = false
      replyingTo.value.lastReplyCurrent = null
      replyingTo.value.replies = []
      if (replyingTo.value.showReplies) {
        expandDiscussionReplies(replyingTo.value)
      }
      // 更新回复数
      replyingTo.value.replyCount = (replyingTo.value.replyCount || 0) + 1
    } else {
      // 发布新讨论
      await discussionApi.add({
        productId: productId.value,
        content,
        level: 0
      })
      showToast('发布成功')
      // 重新加载讨论列表
      discussionList.value = []
      lastDiscussionCurrent.value = null
      discussionFinished.value = false
      fetchDiscussions()
    }
    discussionContent.value = ''
    replyingTo.value = null
  } catch (error) {
    console.error('操作失败', error)
    showToast(replyingTo.value ? '回复失败' : '发布失败')
  } finally {
    actionLoading.value = ''
  }
}

// 取消回复
const cancelReply = () => {
  replyingTo.value = null
  discussionContent.value = ''
}

onMounted(() => {
  fetchProductDetail()
  fetchCommentRating()
  fetchComments()
  fetchDiscussions()
})
</script>

<style scoped>
.product-detail-page {
  min-height: 100vh;
  background: var(--bg);
  padding-bottom: 50px;
}

.loading {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 40px;
}

.product-swipe {
  height: 375px;
}

.product-swipe .van-swipe-item {
  cursor: pointer;
}

.product-swipe img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  pointer-events: none;
}

.product-info {
  background: #fff;
  padding: 16px;
  margin-bottom: 8px;
}

.promotion-tags {
  background: #fff;
  padding: 8px 16px;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.product-price-row {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.product-promotion-price {
  font-size: 14px;
  color: var(--brand);
  font-weight: 500;
}

.product-tags-row {
  display: flex;
  gap: 8px;
  margin-top: 8px;
  flex-wrap: wrap;
}

.product-meta {
  display: flex;
  gap: 16px;
  margin-top: 8px;
  font-size: 12px;
  color: #999;
}

.sale-count {
  color: var(--brand);
}

.product-unit {
  color: #999;
}

/* 服务保障顶部展示区 */
.service-top-section {
  background: #fff8f0;
  padding: 10px 16px;
  margin-bottom: 8px;
}

.service-top-list {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
}

.service-top-item {
  font-size: 12px;
  color: var(--brand);
}

.freight-info-section {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  margin: 10px 12px;
  padding: 12px 14px;
  background: var(--surface);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-card);
  font-size: 12px;
  line-height: 1.5;
}

.freight-info-label {
  flex-shrink: 0;
  color: var(--ink-3);
}

.freight-info-text {
  color: var(--ink-1);
}

/* 规格参数横向展示栏 */
.attributes-bar {
  background: #fff;
  padding: 12px;
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  min-height: 40px;
}

.attributes-scroll {
  flex: 1;
  display: flex;
  gap: 16px;
  overflow-x: auto;
  scrollbar-width: none;
}

.attributes-scroll::-webkit-scrollbar {
  display: none;
}

.attribute-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  white-space: nowrap;
  flex-shrink: 0;
}

.attr-name {
  font-size: 13px;
  color: #999;
}

.attr-value {
  font-size: 13px;
  color: #333;
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
}

.attr-arrow {
  color: #999;
  flex-shrink: 0;
}

/* 规格参数弹窗 */
.attributes-popup {
  padding: 16px;
}

.attributes-popup-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.attributes-popup-title {
  font-size: 16px;
  font-weight: 500;
}

.attributes-popup-content {
  max-height: 40vh;
  overflow-y: auto;
}

/* 攻略展示区 */
.strategy-section {
  background: #fff;
  padding: 16px;
  margin-bottom: 8px;
}

.strategy-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.strategy-title {
  font-size: 15px;
  font-weight: 500;
  color: #333;
}

.strategy-more {
  font-size: 13px;
  color: #999;
  display: flex;
  align-items: center;
  gap: 2px;
  cursor: pointer;
}

.strategy-covers {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
}

.strategy-cover {
  aspect-ratio: 1;
  border-radius: 8px;
  overflow: hidden;
  cursor: pointer;
}

.strategy-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.promotion-section {
  margin-bottom: 8px;
}

.promotion-time {
  font-size: 13px;
  color: var(--brand);
}

.limit-text {
  font-size: 13px;
  color: #666;
}

.gift-point {
  font-size: 13px;
  color: var(--brand);
}

.brand-section {
  margin-bottom: 8px;
}

.product-price {
  font-size: 24px;
  font-weight: bold;
  color: var(--brand);
}

.product-original {
  font-size: 14px;
  color: #999;
  text-decoration: line-through;
}

.product-name {
  font-size: 16px;
  font-weight: 500;
  color: #1a1a1a;
  margin: 12px 0 8px;
}

.product-subtitle {
  font-size: 14px;
  color: #666;
}

.product-detail {
  background: #fff;
  margin-top: 8px;
}

.detail-images img {
  display: block;
  width: 100%;
}

.sku-popup {
  padding: 16px;
  max-height: 70vh;
  overflow-y: auto;
}

.selected-info {
  display: flex;
  gap: 12px;
  padding-bottom: 16px;
  border-bottom: 1px solid #eee;
}

.sku-cover {
  width: 80px;
  height: 80px;
  border-radius: 8px;
  object-fit: cover;
}

.sku-info {
  flex: 1;
}

.sku-price {
  font-size: 18px;
  font-weight: bold;
  color: var(--brand);
}

.sku-stock {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
}

.sku-specs {
  font-size: 12px;
  color: #666;
  margin-top: 4px;
}

.sku-group {
  margin-top: 16px;
}

.sku-group-title {
  font-size: 14px;
  color: #666;
  margin-bottom: 8px;
}

.sku-options {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.sku-option {
  padding: 8px 16px;
  background: var(--bg);
  border-radius: 4px;
  font-size: 14px;
  cursor: pointer;
}

.sku-option.active {
  background: var(--brand);
  color: #fff;
}

.sku-option.disabled {
  background: #f0f0f0;
  color: #ccc;
  cursor: not-allowed;
}

.quantity-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 16px;
}

.sku-actions {
  display: flex;
  gap: 8px;
  margin-top: 24px;
}

.buy-buttons {
  display: flex;
  gap: 8px;
  width: 100%;
  padding: 0 4px;
}

.buy-buttons .van-button {
  flex: 1;
  padding: 0 12px;
  font-size: 14px;
  white-space: nowrap;
}

.buy-buttons .van-button__content {
  display: inline;
}

/* 商品评价区 */
.product-comment-section {
  background: #fff;
  margin-top: 8px;
  padding: 16px;
}

.comment-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.comment-title {
  font-size: 16px;
  font-weight: 500;
  color: #1a1a1a;
}

.comment-header .van-dropdown-menu {
  flex-shrink: 0;
  flex: 1;
  margin-left: 12px;
}

.comment-header .van-dropdown-menu__bar {
  height: 32px;
  box-shadow: none;
  background: transparent;
}

.comment-header .van-dropdown-menu__title {
  padding: 0 8px;
  font-size: 13px;
  color: #666;
}

.comment-header .van-dropdown-menu__title::after {
  border-color: #999;
}

.sort-direction-option {
  padding: 12px 16px;
  font-size: 14px;
  text-align: center;
  cursor: pointer;
}

/* 下拉菜单弹窗样式 */
:deep(.van-dropdown-item__content) {
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  border-radius: 8px;
}

:deep(.van-popup--top) {
  border-radius: 0 0 8px 8px;
}

/* 筛选排序栏 */
.comment-filter-bar {
  margin-bottom: 12px;
  overflow: hidden;
}

.filter-row {
  margin-bottom: 8px;
}

.filter-row:last-child {
  margin-bottom: 0;
}

.filter-scroll {
  display: flex;
  align-items: center;
  gap: 8px;
  overflow-x: auto;
  scrollbar-width: none;
  padding-bottom: 4px;
}

.filter-scroll::-webkit-scrollbar {
  display: none;
}

.filter-chip {
  flex-shrink: 0;
  padding: 6px 12px;
  font-size: 13px;
  color: #666;
  background: var(--bg);
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.2s;
  white-space: nowrap;
}

.filter-chip.active {
  color: var(--brand);
  background: #fff8f0;
  font-weight: 500;
}

.filter-chip.sort-toggle {
  min-width: 60px;
  text-align: center;
  font-size: 13px;
}

.filter-divider {
  width: 1px;
  height: 12px;
  background: #e5e5e5;
  flex-shrink: 0;
}

/* 评分数据展示区 */
.rating-summary {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 16px;
  background: linear-gradient(135deg, #fff8f0 0%, #fff 100%);
  border-radius: 8px;
  margin-bottom: 16px;
}

.rating-left {
  display: flex;
  flex-direction: column;
  align-items: center;
  flex-shrink: 0;
}

.rating-score {
  font-weight: 600;
  color: var(--brand);
  font-size: 28px;
  line-height: 1;
}

.rating-count-text {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
}

.rating-bars {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.rating-bar-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.star-label {
  font-size: 11px;
  color: #666;
  width: 24px;
  flex-shrink: 0;
}

.bar-track {
  flex: 1;
  height: 6px;
  background: #f0f0f0;
  border-radius: 3px;
  overflow: hidden;
}

.bar-fill {
  height: 100%;
  background: linear-gradient(90deg, #ff9500 0%, var(--brand) 100%);
  border-radius: 3px;
  transition: width 0.3s;
}

.star-count {
  font-size: 11px;
  color: #999;
  width: 24px;
  text-align: right;
  flex-shrink: 0;
}

.comment-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.comment-item {
  padding: 12px;
  background: #fafafa;
  border-radius: 8px;
}

.comment-user-info {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
}

.comment-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
}

.comment-user-detail {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.comment-user-name {
  font-size: 14px;
  font-weight: 500;
  color: #333;
}

.comment-time {
  font-size: 12px;
  color: #999;
}

.comment-content-text {
  font-size: 14px;
  color: #1a1a1a;
  line-height: 1.6;
  margin-bottom: 8px;
}

.comment-pictures {
  display: flex;
  gap: 8px;
  margin-bottom: 8px;
}

.comment-pictures img {
  width: 80px;
  height: 80px;
  border-radius: 4px;
  object-fit: cover;
  cursor: pointer;
}

/* 回复列表 */
.reply-list {
  margin-top: 8px;
  padding: 8px 12px;
  background: #fff;
  border-radius: 6px;
}

.expand-replies {
  font-size: 13px;
  color: var(--brand);
  cursor: pointer;
  text-align: center;
  padding: 4px 0;
}

.replies-container {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.reply-item {
  padding: 8px 0;
  border-bottom: 1px solid var(--bg);
}

.reply-item:last-child {
  border-bottom: none;
  padding-bottom: 0;
}

.reply-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;
}

.reply-user {
  font-size: 13px;
  font-weight: 500;
  color: #333;
}

.reply-time {
  font-size: 11px;
  color: #999;
}

.reply-content {
  font-size: 13px;
  color: #666;
  line-height: 1.5;
}

.load-more {
  display: flex;
  justify-content: center;
  padding: 16px;
  color: #999;
  font-size: 14px;
}

.load-more.finished {
  color: #ccc;
}

/* 商品讨论区 */
.discussion-section {
  background: #fff;
  margin-top: 8px;
  padding: 16px;
}

.discussion-header {
  margin-bottom: 12px;
}

.discussion-title {
  font-size: 16px;
  font-weight: 500;
  color: #1a1a1a;
}

.discussion-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.discussion-item {
  padding-bottom: 12px;
  border-bottom: 1px solid var(--bg);
}

.discussion-item:last-child {
  border-bottom: none;
}

.discussion-main {
  display: flex;
  gap: 10px;
}

.discussion-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
}

.discussion-content-wrapper {
  flex: 1;
}

.discussion-user-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.discussion-user-name {
  font-size: 14px;
  font-weight: 500;
  color: #333;
}

.discussion-time {
  font-size: 12px;
  color: #999;
}

.discussion-content {
  font-size: 14px;
  color: #1a1a1a;
  line-height: 1.6;
  margin-bottom: 8px;
}

.discussion-actions {
  display: flex;
  gap: 16px;
}

.discussion-action {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #999;
  cursor: pointer;
}

.discussion-action-expand {
  font-size: 12px;
  color: var(--brand);
  cursor: pointer;
}

/* 讨论回复列表 */
.discussion-replies {
  margin-top: 12px;
  padding: 12px;
  background: #fafafa;
  border-radius: 8px;
}

.discussion-reply-item {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
}

.discussion-reply-item:last-child {
  margin-bottom: 0;
}

.reply-avatar {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
}

.reply-content-wrapper {
  flex: 1;
}

.reply-user-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;
}

.reply-user-name {
  font-size: 13px;
  font-weight: 500;
  color: #333;
}

.reply-content-text {
  font-size: 13px;
  color: #666;
  line-height: 1.5;
}

.reply-actions {
  display: flex;
  gap: 16px;
  margin-top: 8px;
}

.reply-action {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #999;
  cursor: pointer;
}

.load-more-replies {
  font-size: 13px;
  color: var(--brand);
  text-align: center;
  padding: 8px 0;
  cursor: pointer;
}

/* 讨论输入框 */
.discussion-input-bar {
  position: fixed;
  bottom: 50px;
  left: 0;
  right: 0;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  background: #fff;
  border-top: 1px solid #eee;
  z-index: 10;
}

.discussion-input-bar .van-field {
  flex: 1;
  padding: 8px 12px;
  background: var(--bg);
  border-radius: 20px;
}

.discussion-input-bar .van-button {
  flex-shrink: 0;
}

/* ========== 现代化视觉覆盖 ========== */
.product-detail-page {
  background: var(--bg);
  padding-bottom: 84px;
}

.product-swipe {
  background: #f1f2f6;
}

.product-info,
.attributes-bar,
.strategy-section,
.product-comment-section,
.discussion-section {
  margin: 10px 12px !important;
  padding: 16px !important;
  background: var(--surface) !important;
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
}

.product-price {
  font-size: 27px;
  font-weight: 800;
  color: var(--brand);
  font-family: var(--font-num);
  font-variant-numeric: tabular-nums;
}

.product-original {
  color: var(--ink-4);
  font-size: 13px;
}

.product-promotion-price {
  padding: 2px 8px;
  font-size: 11px;
  font-weight: 600;
  color: var(--brand);
  background: var(--brand-soft);
  border-radius: 8px;
}

.product-name {
  font-size: 18px;
  font-weight: 700;
  color: var(--ink-1);
  line-height: 1.45;
}

.product-subtitle {
  color: var(--ink-3);
  font-size: 13px;
}

.product-meta {
  color: var(--ink-3);
}

.sale-count {
  padding: 2px 8px;
  color: var(--brand);
  background: var(--brand-soft);
  border-radius: 8px;
  font-weight: 600;
}

.service-top-section {
  margin: 10px 12px !important;
  border-radius: var(--radius-md);
  background: linear-gradient(135deg, #fff5ef 0%, #fff0f4 100%);
}

.service-top-item {
  color: #e8503a;
  font-weight: 500;
}

.promotion-section,
.brand-section {
  margin: 10px 12px !important;
}

.promotion-section :deep(.van-cell-group--inset),
.brand-section :deep(.van-cell-group--inset) {
  margin: 0 !important;
  box-shadow: var(--shadow-card);
}

.attribute-item {
  padding: 6px 12px;
  background: #f6f7fb;
  border-radius: 10px;
}

.rating-summary {
  background: linear-gradient(135deg, #fff6f0 0%, #fff 100%) !important;
  border-radius: 16px !important;
}

.rating-score {
  font-family: var(--font-num);
  font-weight: 800;
}

.filter-chip {
  padding: 6px 14px !important;
  border-radius: 16px !important;
  font-size: 12px;
  transition: all 0.2s ease;
}

.filter-chip.active {
  background: var(--brand-soft) !important;
  color: var(--brand) !important;
  font-weight: 600;
}

.comment-item {
  background: #f7f8fc !important;
  border-radius: 14px !important;
  padding: 14px !important;
}

.comment-pictures img {
  border-radius: 10px !important;
  width: 84px !important;
  height: 84px !important;
}

.comment-user-name {
  font-weight: 600;
  color: var(--ink-1);
}

.reply-list {
  background: #fff !important;
  border-radius: 12px !important;
  padding: 10px 12px !important;
}

.expand-replies,
.discussion-action-expand,
.load-more-replies {
  color: var(--brand) !important;
  font-weight: 500;
}

.discussion-replies {
  background: #f7f8fc !important;
  border-radius: 12px !important;
}

.discussion-title,
.comment-title,
.strategy-title {
  font-weight: 700;
  color: var(--ink-1);
}

.discussion-item {
  border-bottom-color: var(--line) !important;
}

.strategy-cover {
  border-radius: 12px !important;
  overflow: hidden;
}

.sku-popup {
  padding: 18px 16px 24px;
}

.sku-cover {
  border-radius: 12px;
}

.sku-price {
  font-family: var(--font-num);
  font-weight: 800;
  color: var(--brand);
}

.sku-option {
  background: #f4f5f9 !important;
  border: 1px solid transparent;
  border-radius: 12px !important;
  transition: all 0.2s ease;
}

.sku-option.active {
  background: var(--brand-soft) !important;
  border-color: rgba(255, 77, 79, 0.35);
  color: var(--brand) !important;
  font-weight: 600;
}

.sku-option.disabled {
  background: #f7f8fa !important;
  color: #c9ccd6 !important;
}

.sku-actions :deep(.van-button) {
  height: 44px;
  margin-top: 8px;
  border-radius: 22px;
}

.buy-buttons .van-button {
  height: 36px;
  border-radius: 18px;
  font-weight: 700;
}

.buy-buttons .van-button--warning {
  background: linear-gradient(135deg, #ffb347 0%, #ff8a2a 100%) !important;
  border: none !important;
  color: #fff !important;
}

.discussion-input-bar {
  bottom: 64px !important;
  padding: 10px 12px !important;
  background: rgba(255, 255, 255, 0.94) !important;
  backdrop-filter: blur(16px);
  border-top: none !important;
  box-shadow: 0 -6px 20px rgba(23, 24, 40, 0.06);
}

.discussion-input-bar .van-field {
  background: #f4f5f9 !important;
  border-radius: 18px !important;
}

.brand-bar,
.bottom-bar {
  background: rgba(255, 255, 255, 0.94) !important;
  backdrop-filter: blur(18px);
}
</style>
