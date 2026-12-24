<template>
  <div class="strategy-detail-page">
    <!-- 悬浮返回按钮 -->
    <div class="back-button" @click="appBack()">
      <van-icon name="arrow-left" size="20" />
    </div>
    <!-- 悬浮转发按钮 -->
    <div class="share-button" @click="handleShare">
      <van-icon name="share-o" size="20" />
    </div>

    <div v-if="loading" class="loading">
      <van-loading size="24px">加载中...</van-loading>
    </div>

    <div v-else-if="strategy" class="content">
      <!-- 审核状态提示（仅作者可见） -->
      <div v-if="isAuthor && strategyStatus === 2" class="audit-banner audit-pending">
        <van-loading size="16" color="#1989fa" />
        <span>审核中，审核完成后会自动更新</span>
      </div>
      <div v-else-if="isAuthor && strategyStatus === 1" class="audit-banner audit-rejected">
        <van-icon name="warning-o" size="18" />
        <span>审核未通过（{{ violationText }}），请修改后重新发布</span>
      </div>
      <div v-else-if="isAuthor && strategyStatus === 3" class="audit-banner audit-draft">
        <van-icon name="edit" size="18" />
        <span>当前攻略未发布或审核未完成，请重新编辑后发布</span>
      </div>
      <!-- 图片列表 -->
      <van-swipe v-if="strategy.pictures?.length > 1" :autoplay="0" :touchable="true" indicator-color="#fff" class="pictures-swipe">
        <van-swipe-item v-for="(pic, index) in strategy.pictures" :key="index" @click="previewImage(index)">
          <img :src="pic" />
        </van-swipe-item>
      </van-swipe>
      <div v-else-if="strategy.pictures?.length === 1" class="single-picture" @click="previewImage(0)">
        <img :src="strategy.pictures[0]" />
      </div>

      <!-- 关联商品 -->
      <div v-if="strategy.productId" class="product-card" @click="goToProduct">
        <img :src="strategy.productImage" class="product-image" />
        <div class="product-info">
          <div class="product-name">{{ strategy.productName }}</div>
          <div class="product-link">查看商品 →</div>
        </div>
      </div>

      <!-- 作者信息 -->
      <div class="author-section" @click="goToAuthor">
        <img :src="strategy.avatar || strategy.memberAvatar || defaultAvatar" class="author-avatar" />
        <div class="author-info">
          <div class="author-name">{{ strategy.memberName }}</div>
          <div class="post-time">{{ formatTime(strategy.createTime) }}</div>
        </div>
        <div v-if="!isAuthor" class="author-actions">
          <van-button
            size="small"
            icon="chat-o"
            plain
            @click.stop="handleMessage"
          >
            发消息
          </van-button>
          <van-button
            size="small"
            :type="getButtonType()"
            :class="{ 'mutual': isMutual(), 'follow-back': isFollowBack(), 'follow-new': isNewFollow() }"
            @click.stop="handleFollow"
          >
            {{ getButtonText() }}
          </van-button>
        </div>
      </div>

      <!-- 标题 -->
      <h1 class="strategy-title">{{ strategy.title }}</h1>

      <!-- 分类和话题 -->
      <div class="tags-section">
        <van-tag v-if="strategy.categoryName" type="primary" size="small">{{ strategy.categoryName }}</van-tag>
        <van-tag v-if="strategy.topicName" type="default" size="small"># {{ strategy.topicName }}</van-tag>
      </div>

      <!-- 文字内容 -->
      <div v-if="strategy.content" class="strategy-content">
        {{ strategy.content }}
      </div>

      <!-- 评论区 -->
      <div class="comment-section">
        <div class="comment-header">评论 {{ strategy.commentCount || 0 }}</div>

        <!-- 评论列表 -->
        <div class="comment-list">
          <div
            v-for="comment in commentList"
            :key="comment.id"
            :id="`comment-${comment.id}`"
            class="comment-item"
            :class="{ 'target-highlight': highlightedCommentId === comment.id }"
          >
            <img :src="comment.memberAvatar || defaultAvatar" class="comment-avatar" />
            <div class="comment-content">
              <div class="comment-user">
                {{ comment.memberName }}
                <span v-if="comment.memberId === strategy?.memberId" class="author-tag">作者</span>
              </div>
              <div class="comment-text">{{ comment.content }}</div>
              <div class="comment-meta">
                <span class="comment-time">{{ formatTime(comment.createTime) }}</span>
                <span class="comment-like" :class="{ active: comment.isLike }" @click="handleCommentLike(comment)">
                  <van-icon :name="comment.isLike ? 'good-job' : 'good-job-o'" />
                  {{ comment.likeCount || 0 }}
                </span>
                <span class="comment-reply" @click="openReply(comment)">回复</span>
              </div>

              <!-- 回复列表 -->
              <div v-if="comment.replyCount > 0" class="reply-list">
                <div v-if="!comment.showAllReplies" class="expand-replies" @click="expandReplies(comment)">
                  {{ comment.repliesLoading ? '加载中...' : `展开${comment.replyCount}条回复` }}
                </div>
                <div v-else class="replies-container">
                  <div
                    v-for="reply in comment.replies"
                    :key="reply.id"
                    :id="`reply-${reply.id}`"
                    class="reply-item"
                    :class="{ 'target-highlight': highlightedReplyId === reply.id }"
                  >
                    <img :src="reply.avatar || defaultAvatar" class="reply-avatar" />
                    <div class="reply-content-wrapper">
                      <div class="reply-user">
                        {{ reply.nickname }}
                        <span v-if="reply.memberId === strategy?.memberId" class="author-tag">作者</span>
                      </div>
                      <div class="reply-text">
                        <span v-if="reply.isToComment === false && reply.targetName" class="reply-target">@{{ reply.targetName }} </span>
                        {{ reply.content }}
                      </div>
                      <div class="reply-actions">
                        <span class="reply-time">{{ formatTime(reply.createTime) }}</span>
                        <span class="reply-btn" @click="openReply(comment, reply)">回复</span>
                        <span class="reply-like" :class="{ active: reply.isLike }" @click="handleReplyLike(reply)">
                          <van-icon :name="reply.isLike ? 'good-job' : 'good-job-o'" />
                          {{ reply.likeCount || 0 }}
                        </span>
                      </div>
                    </div>
                  </div>
                  <div v-if="comment.hasMoreReplies" class="expand-replies" @click="loadMoreReplies(comment)">
                    {{ comment.repliesLoading ? '加载中...' : '加载更多' }}
                  </div>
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
          没有更多评论了
        </div>
      </div>
    </div>

    <van-empty v-else description="攻略不存在" />

    <!-- 底部栏：互动按钮 + 评论输入框 -->
    <div v-if="strategy" class="bottom-bar">
      <div class="interaction-section">
        <div class="interaction-item" @click="handleLike">
          <van-icon :name="strategy.isLike ? 'good-job' : 'good-job-o'" :color="strategy.isLike ? '#ff5000' : ''" />
          <span>{{ strategy.likeCount || 0 }}</span>
        </div>
        <div class="interaction-item" @click="handleFavorite">
          <van-icon :name="strategy.isFavorite ? 'star' : 'star-o'" :color="strategy.isFavorite ? '#ff5000' : ''" />
          <span>{{ strategy.favoriteCount || 0 }}</span>
        </div>
      </div>
      <div class="comment-section-input">
        <van-field
          v-model="commentText"
          placeholder="写评论..."
          :border="false"
          @focus="onCommentFocus"
        />
        <van-button type="primary" size="small" :disabled="!commentText.trim()" @click="submitComment">
          发送
        </van-button>
      </div>
    </div>

    <!-- 回复弹窗 -->
    <van-popup v-model:show="showReplyDialog" position="bottom" round>
      <div class="reply-dialog">
        <div class="reply-dialog-header">
          <van-button type="default" size="small" @click="showReplyDialog = false">取消</van-button>
          <span>回复 @{{ replyingReply ? replyingReply.nickname : replyingComment?.memberName }}</span>
        </div>
        <div class="reply-dialog-content">
          <van-field
            v-model="replyText"
            type="textarea"
            placeholder="说点什么..."
            :border="false"
            rows="3"
            autosize
          />
        </div>
        <div class="reply-dialog-footer">
          <van-button type="primary" size="small" :disabled="!replyText.trim()" @click="submitReply">
            发送
          </van-button>
        </div>
      </div>
    </van-popup>


    <LoadingOverlay :show="!!actionLoading" :text="actionLoading" />
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, computed, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast, showImagePreview } from 'vant'
import { strategyApi, strategyCommentApi, strategyReplyApi, followApi, favoriteStrategyApi, likeApi, memberApi, dialogueApi } from '@/api'
import LoadingOverlay from '@/components/common/LoadingOverlay.vue'
import { appBack } from '@/utils/navigation'

const route = useRoute()
const router = useRouter()

const defaultAvatar = 'https://fastly.jsdelivr.net/npm/@vant/assets/user-inactive.png'

const strategyId = computed(() => Number(route.params.id))
const strategy = ref(null)
const loading = ref(true)
const actionLoading = ref('')

// 当前用户ID
const currentUserId = ref(null)
// 是否是作者
const isAuthor = computed(() => {
  if (strategy.value?.memberId == null || currentUserId.value == null) return false
  return String(strategy.value.memberId) === String(currentUserId.value)
})

// 审核状态
const strategyStatus = computed(() => {
  if (strategy.value?.status == null) return null
  return Number(strategy.value.status)
})
const getViolationText = (reason) => {
  const map = { 0: '标题违规', 1: '封面/图片违规', 2: '正文违规' }
  return map[Number(reason)] || '内容违规'
}
const violationText = computed(() => getViolationText(strategy.value?.violationReason))

// 审核中轮询
let auditPollTimer = null
let auditPollAttempts = 0
const AUDIT_POLL_INTERVAL = 2000
const AUDIT_POLL_MAX_ATTEMPTS = 30

const stopAuditPolling = () => {
  if (auditPollTimer) {
    clearTimeout(auditPollTimer)
    auditPollTimer = null
  }
}

const startAuditPolling = () => {
  stopAuditPolling()
  auditPollAttempts = 0
  const poll = () => {
    auditPollTimer = setTimeout(async () => {
      auditPollAttempts += 1
      try {
        const data = await strategyApi.getAuditStatus(strategyId.value)
        if (data && strategy.value) {
          strategy.value.status = data.status
          strategy.value.violationReason = data.violationReason
          const latestStatus = Number(data.status)
          if (latestStatus !== 2) {
            stopAuditPolling()
            if (latestStatus === 0) {
              showToast('审核通过')
            } else if (latestStatus === 1) {
              showToast(`审核未通过：${getViolationText(data.violationReason)}`)
            } else {
              showToast('审核未完成，请重新编辑后发布')
            }
            return
          }
        }
      } catch (error) {
        console.error('查询审核状态失败', error)
      }
      if (auditPollAttempts >= AUDIT_POLL_MAX_ATTEMPTS) {
        stopAuditPolling()
        return
      }
      poll()
    }, AUDIT_POLL_INTERVAL)
  }
  poll()
}

// 评论相关
const commentList = ref([])
const commentLoading = ref(false)
const commentFinished = ref(false)
const lastCommentId = ref(null)
// 从消息回复跳转过来时，定位到对应评论/回复
const highlightedCommentId = ref(null)
const highlightedReplyId = ref(null)
const targetCommentId = Number(route.query.commentId) || null
const targetReplyId = Number(route.query.replyId) || null

// 输入
const commentText = ref('')
const replyText = ref('')
const showReplyDialog = ref(false)
const replyingComment = ref(null)
const replyingReply = ref(null) // 正在回复的回复

// 格式化时间
const formatTime = (timeStr) => {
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

// 预览图片
const previewImage = (index) => {
  showImagePreview({
    images: strategy.value?.pictures || [],
    startPosition: index
  })
}

// 获取攻略详情
const fetchStrategyDetail = async () => {
  loading.value = true
  try {
    const data = await strategyApi.getDetail(strategyId.value)
    strategy.value = data
    if (isAuthor.value && Number(data?.status) === 2) {
      startAuditPolling()
    } else {
      stopAuditPolling()
    }
  } catch (error) {
    console.error('获取攻略详情失败', error)
    showToast('获取攻略详情失败')
  } finally {
    loading.value = false
  }
}

// 获取评论
const fetchComments = async () => {
  if (commentLoading.value || commentFinished.value) return

  commentLoading.value = true
  try {
    const data = await strategyCommentApi.rollPage({
      strategyId: strategyId.value,
      lastCommentId: lastCommentId.value,
      order: 0
    })
    if (data && data.length > 0) {
      // 只取一级评论（没有parentId的）
      const topComments = data.filter(c => !c.parentId)

      // 初始化评论属性
      topComments.forEach(comment => {
        comment.replies = []
        comment.showAllReplies = false
        comment.repliesLoaded = false
        comment.repliesLoading = false
        comment.replyCurrentPage = 0
        comment.hasMoreReplies = false
      })

      commentList.value.push(...topComments)
      lastCommentId.value = data[data.length - 1].id
      if (data.length < 10) {
        commentFinished.value = true
      }
    } else {
      commentFinished.value = true
    }
  } catch (error) {
    console.error('获取评论失败', error)
  } finally {
    commentLoading.value = false
  }
}

// 定位到消息中对应的评论/回复
const locateTargetComment = async () => {
  if (!targetCommentId) return
  let target = commentList.value.find(comment => Number(comment.id) === targetCommentId)
  let guard = 0
  // 目标评论可能不在第一页，继续分页查找
  while (!target && !commentFinished.value && guard < 30) {
    await fetchComments()
    target = commentList.value.find(comment => Number(comment.id) === targetCommentId)
    guard++
  }
  if (!target) return
  highlightedCommentId.value = target.id

  let targetReply = null
  if (targetReplyId) {
    target.showAllReplies = true
    targetReply = (target.replies || []).find(reply => Number(reply.id) === targetReplyId)
    guard = 0
    while (!targetReply && guard < 30) {
      if (!target.repliesLoaded || target.hasMoreReplies) {
        const beforeCount = (target.replies || []).length
        await loadReplies(target)
        targetReply = (target.replies || []).find(reply => Number(reply.id) === targetReplyId)
        // 没有更多数据时结束循环
        if ((target.replies || []).length === beforeCount && !target.hasMoreReplies) break
      } else {
        break
      }
      guard++
    }
    if (targetReply) {
      highlightedReplyId.value = targetReply.id
    }
  }

  const elementId = targetReply ? `reply-${targetReply.id}` : `comment-${target.id}`
  await nextTick()
  requestAnimationFrame(() => {
    requestAnimationFrame(() => {
      const el = document.getElementById(elementId)
      if (el) {
        el.scrollIntoView({ behavior: 'smooth', block: 'center' })
      }
    })
  })
}

// 加载回复
const loadReplies = async (comment) => {
  if (comment.repliesLoading) return

  comment.repliesLoading = true
  try {
    const result = await strategyReplyApi.page(comment.id, comment.replyCurrentPage + 1)
    if (result?.records?.length > 0) {
      comment.replies.push(...result.records)
      comment.replyCurrentPage = result.current || 1
      comment.hasMoreReplies = result.pages > result.current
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

// 打开回复弹窗
const openReply = (comment, reply = null) => {
  replyingComment.value = comment
  replyingReply.value = reply
  replyText.value = ''
  showReplyDialog.value = true
}

// 提交评论
const submitComment = async () => {
  if (actionLoading.value) return
  if (!commentText.value.trim() || !strategy.value?.memberId) return

  actionLoading.value = '正在发送评论...'
  try {
    await strategyCommentApi.add({
      strategyId: strategyId.value,
      content: commentText.value,
      targetId: strategy.value.memberId
    })
    showToast('评论成功')
    commentText.value = ''
    // 刷新评论列表
    commentList.value = []
    lastCommentId.value = null
    commentFinished.value = false
    fetchComments()
    // 更新评论数
    if (strategy.value) {
      strategy.value.commentCount = (strategy.value.commentCount || 0) + 1
    }
  } catch (error) {
    console.error('评论失败', error)
    showToast('评论失败，请重试')
  } finally {
    actionLoading.value = ''
  }
}

// 提交回复
const submitReply = async () => {
  if (actionLoading.value) return
  if (!replyText.value.trim() || !replyingComment.value) return

  actionLoading.value = '正在发送回复...'
  try {
    if (replyingReply.value) {
      // 回复回复
      await strategyReplyApi.add({
        strategyId: strategyId.value,
        strategyCommentId: replyingComment.value.id,
        content: replyText.value,
        targetId: replyingReply.value.memberId,
        isToComment: false
      })
    } else {
      // 回复评论
      await strategyReplyApi.add({
        strategyId: strategyId.value,
        strategyCommentId: replyingComment.value.id,
        content: replyText.value,
        targetId: replyingComment.value.memberId,
        isToComment: true
      })
    }
    showToast('回复成功')
    showReplyDialog.value = false

    // 找到对应的评论，展开回复并重新加载
    const comment = commentList.value.find(c => c.id === replyingComment.value.id)
    if (comment) {
      comment.showAllReplies = true
      comment.repliesLoaded = false
      comment.replies = []
      comment.replyCurrentPage = 0
      await loadReplies(comment)
    }

    // 更新回复数
    if (comment) {
      comment.replyCount = (comment.replyCount || 0) + 1
    }

    replyingComment.value = null
    replyingReply.value = null
    replyText.value = ''
  } catch (error) {
    console.error('回复失败', error)
    showToast('回复失败，请重试')
  } finally {
    actionLoading.value = ''
  }
}

// 评论框获得焦点
const onCommentFocus = () => {
  // 可以在这里做一些额外处理
}

// 获取按钮文字
const getButtonText = () => {
  if (!strategy.value) return '关注'
  const { isFollow, isFan } = strategy.value
  // 已互粉：我关注对方，对方也关注我
  if (isFollow && isFan) {
    return '已互粉'
  }
  // 已关注：我关注对方，对方没关注我
  if (isFollow && !isFan) {
    return '已关注'
  }
  // 回关：我没关注对方，对方关注我
  if (!isFollow && isFan) {
    return '回关'
  }
  // 关注：都没关注
  return '关注'
}

// 获取按钮类型
const getButtonType = () => {
  if (!strategy.value) return 'primary'
  const { isFollow, isFan } = strategy.value
  // 已互粉、已关注时使用默认样式
  if (isFollow || isFan) {
    return 'default'
  }
  // 关注时使用主要样式
  return 'primary'
}

// 判断是否已互粉（我关注对方且对方关注我）
const isMutual = () => {
  return strategy.value?.isFollow && strategy.value?.isFan
}

// 判断是否需要回关（我没关注对方但对方关注我）
const isFollowBack = () => {
  return !strategy.value?.isFollow && strategy.value?.isFan
}

// 判断是否为未关注状态（显示“关注”）
const isNewFollow = () => {
  return !strategy.value?.isFollow && !strategy.value?.isFan
}

// 关注/取消关注（双用接口）
const handleFollow = async () => {
  if (!strategy.value?.memberId) return
  try {
    await followApi.follow(strategy.value.memberId)
    strategy.value.isFollow = !strategy.value.isFollow
    showToast(strategy.value.isFollow ? '关注成功' : '已取消关注')
  } catch (error) {
    console.error('操作失败', error)
    showToast('操作失败')
  }
}

// 跳转到作者详情页
const goToAuthor = async () => {
  if (!strategy.value?.memberId) return
  try {
    const userInfo = await memberApi.getById(strategy.value.memberId)
    sessionStorage.setItem('userDetailInfo', JSON.stringify(userInfo))
  } catch (error) {
    console.error('获取用户信息失败', error)
  }
  router.push({ name: 'UserDetail', query: { userId: strategy.value.memberId } })
}

// 发消息
const handleMessage = async () => {
  if (!strategy.value?.memberId) return
  try {
    // 调用新建对话接口
    await dialogueApi.addDialogue(strategy.value.memberId)
    // 先获取用户信息
    const userInfo = await memberApi.getById(strategy.value.memberId)
    // 将用户信息存到 sessionStorage 供对话页面使用
    sessionStorage.setItem('chatUserInfo', JSON.stringify(userInfo))
    // 跳转到私聊对话页面
    router.push({ name: 'PrivateChat', params: { id: strategy.value.memberId } })
  } catch (error) {
    console.error('发起对话失败:', error)
    showToast('发起对话失败')
  }
}

// 点赞/取消点赞（双用接口）
const handleLike = async () => {
  if (!strategy.value?.id || !strategy.value?.memberId) return
  if (strategy.value.memberId === currentUserId.value) {
    showToast('不能给自己点赞')
    return
  }
  try {
    await likeApi.like(strategy.value.id, strategy.value.memberId, 1, strategy.value.categoryId)
    // 切换状态
    if (strategy.value.isLike) {
      strategy.value.isLike = false
      strategy.value.likeCount = (strategy.value.likeCount || 1) - 1
    } else {
      strategy.value.isLike = true
      strategy.value.likeCount = (strategy.value.likeCount || 0) + 1
    }
  } catch (error) {
    console.error('操作失败', error)
    showToast('操作失败')
  }
}

// 评论点赞/取消点赞
const handleCommentLike = async (comment) => {
  if (!comment.memberId || !strategy.value?.categoryId) return
  if (comment.memberId === currentUserId.value) {
    showToast('不能给自己点赞')
    return
  }
  try {
    await likeApi.like(comment.id, comment.memberId, 2, strategy.value.categoryId)
    // 切换状态
    if (comment.isLike) {
      comment.isLike = false
      comment.likeCount = (comment.likeCount || 1) - 1
    } else {
      comment.isLike = true
      comment.likeCount = (comment.likeCount || 0) + 1
    }
  } catch (error) {
    console.error('操作失败', error)
    showToast('操作失败')
  }
}

// 回复点赞/取消点赞
const handleReplyLike = async (reply) => {
  if (!reply.memberId || !strategy.value?.categoryId) return
  if (reply.memberId === currentUserId.value) {
    showToast('不能给自己点赞')
    return
  }
  try {
    await likeApi.like(reply.id, reply.memberId, 3, strategy.value.categoryId)
    // 切换状态
    if (reply.isLike) {
      reply.isLike = false
      reply.likeCount = (reply.likeCount || 1) - 1
    } else {
      reply.isLike = true
      reply.likeCount = (reply.likeCount || 0) + 1
    }
  } catch (error) {
    console.error('操作失败', error)
    showToast('操作失败')
  }
}

// 转发（复制URL）
const handleShare = () => {
  const url = window.location.href
  navigator.clipboard.writeText(url).then(() => {
    showToast('链接已复制')
  }).catch(() => {
    // 降级方案
    const input = document.createElement('input')
    input.value = url
    document.body.appendChild(input)
    input.select()
    document.execCommand('copy')
    document.body.removeChild(input)
    showToast('链接已复制')
  })
}

// 收藏/取消收藏（双用接口）
const handleFavorite = async () => {
  if (!strategy.value?.id) return
  try {
    await favoriteStrategyApi.favorite(strategy.value.id)
    // 切换状态
    if (strategy.value.isFavorite) {
      strategy.value.isFavorite = false
      strategy.value.favoriteCount = (strategy.value.favoriteCount || 1) - 1
    } else {
      strategy.value.isFavorite = true
      strategy.value.favoriteCount = (strategy.value.favoriteCount || 0) + 1
    }
    showToast(strategy.value.isFavorite ? '收藏成功' : '已取消收藏')
  } catch (error) {
    console.error('操作失败', error)
    showToast('操作失败')
  }
}

// 跳转到商品详情
const goToProduct = () => {
  if (strategy.value?.productId) {
    router.push({
      name: 'ProductDetail',
      params: { id: strategy.value.productId }
    })
  }
}

onMounted(async () => {
  // 获取当前用户信息
  try {
    const userInfo = await memberApi.getBasic()
    currentUserId.value = userInfo.id
  } catch (error) {
    console.error('获取用户信息失败', error)
  }

  if (strategyId.value) {
    await Promise.all([fetchStrategyDetail(), fetchComments()])
    await locateTargetComment()
  } else {
    loading.value = false
  }
})

onUnmounted(() => {
  stopAuditPolling()
})
</script>

<style scoped>
.strategy-detail-page {
  min-height: 100vh;
  background: var(--bg);
  padding-bottom: 110px;
  position: relative;
}

.audit-banner {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 12px 16px 0;
  padding: 10px 12px;
  border-radius: 8px;
  font-size: 13px;
  line-height: 1.5;
}

.audit-pending {
  background: #e8f3ff;
  color: #1989fa;
}

.audit-rejected {
  background: #fff1f0;
  color: #ee0a24;
}

.audit-draft {
  background: #fffbe8;
  color: #ed6a0c;
}

/* 悬浮返回按钮 */
.back-button {
  position: fixed;
  top: 12px;
  left: 12px;
  width: 36px;
  height: 36px;
  background: rgba(0, 0, 0, 0.5);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  cursor: pointer;
  z-index: 100;
}

/* 悬浮转发按钮 */
.share-button {
  position: fixed;
  top: 12px;
  right: 12px;
  width: 36px;
  height: 36px;
  background: rgba(0, 0, 0, 0.5);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  cursor: pointer;
  z-index: 100;
}

.loading {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 40px;
}

.content {
  background: #fff;
}

/* 标题 */
.strategy-title {
  font-size: 16px;
  font-weight: 600;
  color: #1a1a1a;
  padding: 12px 16px;
  margin: 0;
  line-height: 1.5;
}

/* 图片列表 - 使用swipe组件 */
.pictures-swipe {
  height: 55vh;
  width: 100%;
}

.pictures-swipe img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  pointer-events: none;
}

.pictures-swipe .van-swipe-item {
  cursor: pointer;
}

.single-picture {
  height: 55vh;
}

.single-picture img {
  width: 100%;
  height: 55vh;
  object-fit: cover;
  cursor: pointer;
}

.single-picture {
  height: 55vh;
}

.single-picture img {
  width: 100%;
  height: 55vh;
  object-fit: cover;
  cursor: pointer;
}

/* 商品卡片 */
.product-card {
  display: flex;
  padding: 12px 16px;
  background: #fff;
  gap: 12px;
  cursor: pointer;
  border-bottom: 1px solid var(--bg);
}

.product-image {
  width: 60px;
  height: 60px;
  border-radius: 8px;
  object-fit: cover;
}

.product-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.product-name {
  font-size: 14px;
  color: #333;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.product-link {
  font-size: 12px;
  color: var(--brand);
  margin-top: 4px;
}

/* 作者信息 */
.author-section {
  display: flex;
  align-items: center;
  padding: 12px 16px;
  gap: 12px;
  border-bottom: 1px solid var(--bg);
  cursor: pointer;
}

.author-section:active {
  background: #f9f9f9;
}

.author-avatar {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  object-fit: cover;
}

.author-info {
  flex: 1;
  min-width: 0;
}

.author-name {
  font-size: 15px;
  font-weight: 500;
  color: #333;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.post-time {
  font-size: 12px;
  color: #999;
  margin-top: 2px;
}

/* 关注按钮样式 */
.author-actions {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}

.author-actions :deep(.van-button) {
  min-width: 60px;
  height: 30px;
  padding: 0 10px;
  white-space: nowrap;
}

.author-section :deep(.van-button) {
  min-width: 60px;
  height: 30px;
  padding: 0 12px;
}

.author-section .mutual {
  background: #ff69b4 !important;
  color: #fff !important;
  border-color: #ff69b4 !important;
}

.author-section .follow-back {
  background: #32cd32 !important;
  color: #fff !important;
  border-color: #32cd32 !important;
}

.author-section .follow-new {
  background: #1989fa !important;
  color: #fff !important;
  border-color: #1989fa !important;
}

/* 文字内容 */
.strategy-content {
  padding: 16px;
  font-size: 15px;
  line-height: 1.8;
  color: #333;
  white-space: pre-wrap;
  word-wrap: break-word;
  border-bottom: 1px solid var(--bg);
}

/* 标签 */
.tags-section {
  display: flex;
  gap: 8px;
  padding: 12px 16px;
  border-bottom: 1px solid var(--bg);
}

/* 评论区 */
.comment-section {
  margin-top: 8px;
  padding: 16px;
  background: #fff;
}

.comment-header {
  font-size: 16px;
  font-weight: 500;
  margin-bottom: 16px;
}

.comment-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.comment-item {
  display: flex;
  gap: 12px;
}

.comment-item.target-highlight,
.reply-item.target-highlight {
  background: #fff4e5;
  border-radius: 12px;
  box-shadow: 0 0 0 2px rgba(255, 138, 0, 0.25);
  transition: background 0.3s ease;
}

.comment-item.target-highlight {
  padding: 8px;
  margin: -8px;
}

.comment-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
}

.comment-content {
  flex: 1;
}

.comment-user {
  font-size: 14px;
  font-weight: 600;
  color: #333;
  margin-bottom: 4px;
  display: flex;
  align-items: center;
  gap: 4px;
}

.comment-text {
  font-size: 14px;
  color: #1a1a1a;
  line-height: 1.5;
  margin-bottom: 6px;
}

.comment-meta {
  display: flex;
  align-items: center;
  gap: 16px;
  font-size: 12px;
  color: #999;
}

.comment-like {
  display: flex;
  align-items: center;
  gap: 2px;
  cursor: pointer;
}

.comment-like.active {
  color: var(--brand);
}

.comment-reply {
  cursor: pointer;
}

/* 回复列表 */
.reply-list {
  margin-top: 8px;
  padding: 8px 12px;
  background: var(--bg);
  border-radius: 8px;
}

.replies-container {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.expand-replies {
  font-size: 13px;
  color: #666;
  cursor: pointer;
}

.reply-item {
  display: flex;
  gap: 8px;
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
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.reply-user {
  font-size: 13px;
  font-weight: 600;
  color: #333;
  display: flex;
  align-items: center;
  gap: 4px;
}

.author-tag {
  font-size: 11px;
  color: var(--brand);
  border: 1px solid var(--brand);
  border-radius: 4px;
  padding: 0 4px;
  font-weight: normal;
}

.reply-text {
  font-size: 13px;
  color: #666;
  line-height: 1.4;
}

.reply-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.reply-time {
  font-size: 12px;
  color: #999;
}

.reply-btn {
  font-size: 12px;
  color: #999;
  cursor: pointer;
}

.reply-like {
  font-size: 12px;
  color: #999;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 2px;
}

.reply-like.active {
  color: var(--brand);
}

.reply-target {
  color: var(--brand);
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

/* 底部栏：互动按钮 + 评论输入框 */
.bottom-bar {
  position: fixed;
  bottom: 50px;
  left: 0;
  right: 0;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 16px;
  background: #fff;
  border-top: 1px solid var(--bg);
}

.interaction-section {
  display: flex;
  gap: 16px;
  flex-shrink: 0;
}

.interaction-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  font-size: 12px;
  color: #666;
  cursor: pointer;
}

.interaction-item span {
  min-width: 16px;
  text-align: center;
}

.comment-section-input {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 8px;
}

.comment-section-input .van-field {
  flex: 1;
  background: var(--bg);
  border-radius: 20px;
  padding: 8px 16px;
}

/* 回复弹窗 */
.reply-dialog {
  padding: 16px;
}

.reply-dialog-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.reply-dialog-content {
  margin-bottom: 16px;
}

.reply-dialog-footer {
  display: flex;
  justify-content: flex-end;
}

/* ========== 视觉修复与现代化 ========== */
.strategy-detail-page { padding-bottom: 96px; }
.back-button, .share-button { width: 38px; height: 38px; background: rgba(17, 18, 28, 0.55); backdrop-filter: blur(10px); -webkit-backdrop-filter: blur(10px); box-shadow: 0 4px 12px rgba(0, 0, 0, 0.18); }
.author-section { padding: 14px 16px; border-bottom: 1px solid var(--line); }
.author-avatar { border: 2px solid #fff; box-shadow: 0 2px 8px rgba(23, 24, 40, 0.1); }
.author-section .follow-back { background: #32cd32 !important; border-color: #32cd32 !important; color: #fff !important; }
.author-section .follow-new { background: #1989fa !important; border-color: #1989fa !important; color: #fff !important; }
.author-section .mutual { background: #ff69b4 !important; border-color: #ff69b4 !important; color: #fff !important; }
.strategy-title { font-size: 18px; font-weight: 700; color: var(--ink-1); line-height: 1.5; padding: 14px 16px 4px; }
.strategy-content { color: var(--ink-2); padding: 12px 16px 16px; border-bottom: none; }
.tags-section { padding: 0 16px 14px; border-bottom: none; }
.comment-section { margin-top: 10px; padding: 16px; background: var(--surface); border-top: 1px solid rgba(23, 24, 28, 0.14); }
.comment-header { font-weight: 700; color: var(--ink-1); }
.comment-item { display: flex; gap: 10px; }
.comment-item + .comment-item { padding-top: 14px; border-top: 1px solid rgba(23, 24, 28, 0.08); }
.comment-avatar { width: 36px; height: 36px; border-radius: 50%; object-fit: cover; flex-shrink: 0; background: #f1f2f6; }
.comment-content { flex: 1; min-width: 0; }
.comment-text { color: var(--ink-1); }
.reply-list { background: #f6f7fb; border-radius: 12px; }
.bottom-bar { bottom: 0; gap: 10px; padding-bottom: calc(10px + env(safe-area-inset-bottom)); padding: 10px 12px; background: rgba(255, 255, 255, 0.94); backdrop-filter: saturate(180%) blur(18px); -webkit-backdrop-filter: saturate(180%) blur(18px); border-top: none; box-shadow: 0 -6px 20px rgba(23, 24, 40, 0.08); z-index: 90; }
.interaction-section { gap: 14px; }
.interaction-item { font-size: 11px; color: var(--ink-3); gap: 1px; }
.interaction-item .van-icon { font-size: 20px; }
.comment-section-input .van-field { background: #f2f3f8; border-radius: 18px; padding: 7px 14px; }
.comment-section-input :deep(.van-button) { height: 32px; border-radius: 16px; padding: 0 14px; }

</style>
