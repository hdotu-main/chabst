<template>
  <div class="dialogue-page">
    <!-- 导航栏 -->
    <div class="nav-bar">
      <van-icon name="arrow-left" @click="appBack()" />
      <div class="nav-center">
        <img
          :src="dialogueInfo?.avatar || defaultAvatar"
          class="nav-avatar"
          @click.stop="goToUserDetail"
        />
        <span class="nav-title" @click.stop>{{ dialogueInfo?.nickname || '对话' }}</span>
      </div>
      <van-icon name="ellipsis" />
    </div>

    <!-- 消息列表 -->
    <div ref="messageListRef" class="message-list">
      <div
        v-for="(msg, index) in messageList"
        :key="msg.id"
        class="message-item"
        :class="{ 'is-me': msg.isMe }"
      >
        <img v-if="!msg.isMe" :src="dialogueInfo?.avatar || defaultAvatar" class="avatar" @click="goToUserDetail" />
        <div class="message-content">
          <div
            class="message-bubble"
            @longpress="handleLongPress(msg, index)"
            @touchstart="handleTouchStart(msg, index)"
            @touchend="handleTouchEnd"
          >{{ msg.content }}</div>
          <div class="message-time">{{ formatTime(msg.createTime) }}</div>
        </div>
        <img v-if="msg.isMe" :src="myAvatar" class="avatar" />
      </div>
      <div v-if="loading" class="loading-tip">
        <van-loading size="16px">加载中...</van-loading>
      </div>
    </div>

    <!-- 输入框 -->
    <div class="input-bar">
      <van-field
        v-model="inputText"
        placeholder="输入消息..."
        :border="false"
        @keyup.enter="sendMessage"
      />
      <van-button type="primary" size="small" :disabled="sending" @click="sendMessage">发送</van-button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute, useRouter, onBeforeRouteLeave } from 'vue-router'
import { showToast, showDialog } from 'vant'
import { chatApi, dialogueApi } from '@/api'
import { memberApi } from '@/api/user'
import { useAppStore } from '@/stores'
import wsClient from '@/utils/websocket'
import { appBack } from '@/utils/navigation'

const route = useRoute()
const router = useRouter()
const appStore = useAppStore()

// 从对话页退出返回消息页时，标记刷新聊天 Tab
onBeforeRouteLeave((to) => {
  if (to.name === 'Message') {
    appStore.requestChatTabRefresh()
  }
})

const targetId = Number(route.params.id)
const defaultAvatar = 'https://fastly.jsdelivr.net/npm/@vant/assets/user-active.png'

const dialogueInfo = ref(null)
const messageList = ref([])
const inputText = ref('')
const loading = ref(false)
const sending = ref(false)
const messageListRef = ref(null)

// 长按相关
let longPressTimer = null
let currentMessage = null
let currentIndex = null

// 长按开始
const handleTouchStart = (msg, index) => {
  // 只能撤回自己发送的消息
  if (!msg.isMe) return

  currentMessage = msg
  currentIndex = index

  longPressTimer = setTimeout(() => {
    showWithdrawAction()
  }, 500) // 500ms 触发长按
}

// 长按结束
const handleTouchEnd = () => {
  if (longPressTimer) {
    clearTimeout(longPressTimer)
    longPressTimer = null
  }
}

// 处理长按事件（PC端兼容）
const handleLongPress = (msg, index) => {
  if (!msg.isMe) return
  currentMessage = msg
  currentIndex = index
  showWithdrawAction()
}

// 显示撤回操作菜单
const showWithdrawAction = () => {
  const number = messageList.value.length - currentIndex
  // 使用 Vant 的 Dialog 确认
  showDialog({
    title: '撤回消息',
    message: '确定要撤回这条消息吗？',
    showCancelButton: true,
    confirmButtonText: '撤回',
    cancelButtonText: '取消'
  }).then(() => {
    withdrawMessage(number)
  }).catch(() => {
    // 用户取消
  })
}

// 撤回消息
const withdrawMessage = async (number) => {
  try {
    await chatApi.withdraw(targetId, number)
    showToast('撤回成功')
    // 刷新消息列表
    await refreshMessages(true)
  } catch (error) {
    console.error('撤回消息失败', error)
    showToast('撤回失败，请重试')
  }
}

// 当前用户信息
const currentUser = ref(null)
const myAvatar = ref(defaultAvatar)

// 跳转到用户详情页
const goToUserDetail = async () => {
  try {
    const userInfo = await memberApi.getById(targetId)
    sessionStorage.setItem('userDetailInfo', JSON.stringify(userInfo))
  } catch (error) {
    console.error('获取用户信息失败', error)
  }
  router.push({ name: 'UserDetail', query: { userId: targetId } })
}

// 格式化时间
const formatTime = (timeStr) => {
  if (!timeStr) return ''
  const date = new Date(timeStr)
  const now = new Date()
  const diff = now - date

  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`

  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  return `${hours}:${minutes}`
}

// 滚动到底部
const scrollToBottom = () => {
  nextTick(() => {
    if (messageListRef.value) {
      messageListRef.value.scrollTop = messageListRef.value.scrollHeight
    }
  })
}

// 获取当前用户信息
const getCurrentUser = async () => {
  try {
    const user = await memberApi.getBasic()
    currentUser.value = user
    myAvatar.value = user.avatar || defaultAvatar
  } catch (error) {
    console.error('获取用户信息失败', error)
  }
}

// 获取对话对象信息
const getDialogueInfo = async () => {
  try {
    // 先尝试从 sessionStorage 获取（从聊天列表点击过来时保存的）
    const cachedUserInfo = sessionStorage.getItem('chatUserInfo')
    if (cachedUserInfo) {
      const userInfo = JSON.parse(cachedUserInfo)
      // 检查是否是当前对话的用户
      if (userInfo.id === targetId) {
        dialogueInfo.value = {
          nickname: userInfo.nickname,
          avatar: userInfo.avatar
        }
        // 清除缓存
        sessionStorage.removeItem('chatUserInfo')
        return
      }
    }

    // 如果没有缓存，从 API 获取
    const userInfo = await memberApi.getById(targetId)
    dialogueInfo.value = {
      nickname: userInfo.nickname,
      avatar: userInfo.avatar
    }
  } catch (error) {
    console.error('获取对话信息失败', error)
  }
}

// 加载历史消息
const loadHistory = async () => {
  if (loading.value) return
  loading.value = true
  try {
    const lastId = messageList.value.length > 0 ? messageList.value[messageList.value.length - 1].id : null
    const data = await chatApi.rollPageHistory(targetId, lastId)
    if (data && data.length > 0) {
      const newMessages = data.map(msg => ({
        ...msg,
        isMe: msg.memberId === currentUser.value?.id
      }))
      // 按时间升序排序，旧消息在前，新消息在后
      newMessages.sort((a, b) => new Date(a.createTime) - new Date(b.createTime))
      if (lastId) {
        // 加载更多，追加到后面
        messageList.value = [...messageList.value, ...newMessages]
      } else {
        // 首次加载
        messageList.value = newMessages
      }
    }
    // 标记已读
    await chatApi.confirm(targetId)
  } catch (error) {
    console.error('加载历史消息失败', error)
  } finally {
    loading.value = false
  }
}

// 刷新消息列表
const refreshMessages = async (fromStart = false) => {
  try {
    const lastId = fromStart ? null : (messageList.value.length > 0 ? messageList.value[messageList.value.length - 1].id : null)
    const data = await chatApi.rollPageHistory(targetId, lastId)
    if (data && data.length > 0) {
      const newMessages = data.map(msg => ({
        ...msg,
        isMe: msg.memberId === currentUser.value?.id
      }))
      // 按时间升序排序
      newMessages.sort((a, b) => new Date(a.createTime) - new Date(b.createTime))
      if (fromStart) {
        // 从头加载时，直接替换整个列表
        messageList.value = newMessages
      } else {
        // 去重并追加新消息
        const existingIds = new Set(messageList.value.map(m => m.id))
        const filtered = newMessages.filter(m => !existingIds.has(m.id))
        messageList.value.push(...filtered)
      }
      scrollToBottom()
    }
  } catch (error) {
    console.error('刷新消息失败', error)
  }
}

// 发送消息
const sendMessage = async () => {
  if (!inputText.value.trim()) {
    showToast('请输入消息内容')
    return
  }

  const content = inputText.value.trim()
  inputText.value = ''
  sending.value = true

  // 乐观追加：发送后立即在会话中实时显示
  const tempId = `temp-${Date.now()}-${Math.random().toString(36).slice(2)}`
  messageList.value.push({
    id: tempId,
    memberId: currentUser.value?.id,
    content,
    createTime: new Date().toISOString(),
    isMe: true,
    pending: true
  })
  scrollToBottom()

  try {
    await chatApi.send({
      targetId,
      content
    })

    // 发送成功后刷新消息列表（以服务端数据为准，替换临时消息）
    await refreshMessages(true)
  } catch (error) {
    // 发送失败移除临时消息
    messageList.value = messageList.value.filter(msg => msg.id !== tempId)
    console.error('发送消息失败', error)
    showToast('发送失败，请重试')
    inputText.value = content
  } finally {
    sending.value = false
  }
}

// 标记当前会话已读并同步未读数
const markConversationRead = async () => {
  try {
    await chatApi.confirm(targetId)
    appStore.refreshUnreadCount()
  } catch (error) {
    console.error('标记已读失败', error)
  }
}

// 处理WebSocket消息
const handleChatMessage = (event) => {
  const detail = event.detail || {}
  const senderId = Number(detail.memberId)
  // 只处理当前对话的消息
  if (senderId === targetId || detail.isMe) {
    refreshMessages(true).then(() => markConversationRead())
  }
}

onMounted(async () => {
  await getCurrentUser()
  await getDialogueInfo()
  await loadHistory()
  scrollToBottom()

  // 连接WebSocket
  wsClient.connect()

  // 监听聊天消息事件
  window.addEventListener('new-chat-message', handleChatMessage)
})

onUnmounted(() => {
  // 移除事件监听
  window.removeEventListener('new-chat-message', handleChatMessage)
  // 标记消息已读
  chatApi.confirm(targetId).catch(err => console.error('标记已读失败', err))
})
</script>

<style scoped>
.dialogue-page {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background:
    radial-gradient(circle at 100% 0%, #ffe9e2 0%, transparent 32%),
    var(--bg);
}

.nav-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: saturate(180%) blur(18px);
  -webkit-backdrop-filter: saturate(180%) blur(18px);
  box-shadow: 0 4px 16px rgba(23, 24, 40, 0.04);
}

.nav-center {
  display: flex;
  align-items: center;
  gap: 9px;
}

.nav-avatar {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  object-fit: cover;
  cursor: pointer;
  border: 2px solid #fff;
  box-shadow: 0 2px 8px rgba(23, 24, 40, 0.12);
}

.nav-title {
  font-size: 16px;
  font-weight: 700;
  color: var(--ink-1);
}

.message-list {
  flex: 1;
  padding: 16px 14px;
  overflow-y: auto;
}

.message-item {
  display: flex;
  gap: 9px;
  margin-bottom: 16px;
  align-items: flex-start;
}

.message-item.is-me {
  justify-content: flex-end;
}

.avatar {
  width: 38px;
  height: 38px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
  border: 2px solid #fff;
  box-shadow: 0 2px 8px rgba(23, 24, 40, 0.1);
}

.message-content {
  max-width: 72%;
  display: flex;
  flex-direction: column;
}

.is-me .message-content {
  align-items: flex-end;
}

.message-bubble {
  padding: 10px 14px;
  background: var(--surface);
  border-radius: 4px 18px 18px 18px;
  font-size: 14px;
  line-height: 1.55;
  color: var(--ink-1);
  word-break: break-word;
  user-select: none;
  -webkit-tap-highlight-color: transparent;
  box-shadow: 0 4px 14px rgba(23, 24, 40, 0.06);
}

.is-me .message-bubble {
  background: var(--brand-gradient);
  color: #fff;
  border-radius: 18px 4px 18px 18px;
  box-shadow: 0 6px 16px rgba(255, 77, 79, 0.22);
  cursor: pointer;
}

.message-time {
  font-size: 11px;
  color: var(--ink-4);
  margin-top: 4px;
  padding: 0 2px;
}

.is-me .message-time {
  text-align: right;
}

.loading-tip {
  text-align: center;
  padding: 8px;
  color: var(--ink-4);
  font-size: 12px;
}

.input-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px calc(10px + env(safe-area-inset-bottom));
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: saturate(180%) blur(18px);
  -webkit-backdrop-filter: saturate(180%) blur(18px);
  box-shadow: 0 -6px 20px rgba(23, 24, 40, 0.06);
}

.input-bar .van-field {
  flex: 1;
  padding: 9px 14px;
  background: #f2f3f8;
  border-radius: 20px;
}

.input-bar :deep(.van-button) {
  height: 38px;
  border-radius: 19px;
  padding: 0 18px;
}
</style>
