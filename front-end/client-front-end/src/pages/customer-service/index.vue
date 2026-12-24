<template>
  <div class="customer-service-page">
    <NavBar
      title="智能客服"
      :left-arrow="true"
      @click-left="goBack"
      @click-right="newSession"
    >
      <template #right>
        <span class="new-session-btn">新会话</span>
      </template>
    </NavBar>

    <!-- 商品咨询上下文 -->
    <div v-if="productContext" class="product-context">
      <van-icon name="goods-collect-o" color="#1989fa" />
      <span class="product-context-label">正在咨询：</span>
      <span class="product-context-name">{{ productContext.name }}</span>
    </div>

    <!-- 消息列表 -->
    <div ref="messageListRef" class="message-list">
      <div
        v-for="msg in messages"
        :key="msg.id"
        class="message-row"
        :class="msg.role"
      >
        <div v-if="msg.role === 'assistant'" class="avatar assistant-avatar">
          <van-icon name="service-o" size="22" />
        </div>
        <div class="message-main">
          <div
            class="message-bubble"
            :class="{ 'is-error': msg.error }"
          >
            <span v-if="!msg.content && msg.streaming" class="typing">
              <i></i><i></i><i></i>
            </span>
            <span v-else>{{ msg.content }}</span>
          </div>
          <div v-if="!msg.streaming || msg.content" class="message-time">
            {{ formatTime(msg.time) }}
          </div>
        </div>
        <div v-if="msg.role === 'user'" class="avatar user-avatar">
          <img
            v-if="userAvatar"
            :src="userAvatar"
            alt="用户头像"
            @error="userAvatar = ''"
          />
          <van-icon v-else name="user-o" size="22" />
        </div>
      </div>
    </div>

    <!-- 快捷问题 -->
    <div v-if="showQuickQuestions" class="quick-questions">
      <div
        v-for="question in quickQuestions"
        :key="question"
        class="quick-question"
        @click="askQuestion(question)"
      >
        {{ question }}
      </div>
    </div>

    <!-- 输入栏 -->
    <div class="input-bar">
      <van-field
        v-model="inputText"
        class="input-field"
        placeholder="请输入您的问题..."
        :border="false"
        :disabled="sending"
        @keyup.enter="onEnter"
      />
      <van-button
        v-if="sending"
        class="send-btn"
        type="default"
        size="small"
        @click="stopGenerating"
      >
        停止
      </van-button>
      <van-button
        v-else
        class="send-btn"
        type="primary"
        size="small"
        :disabled="!inputText.trim()"
        @click="sendMessage"
      >
        发送
      </van-button>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import { aiCustomerServiceApi, productApi } from '@/api'
import { memberApi } from '@/api/user'
import NavBar from '@/components/common/NavBar.vue'
import { appBack } from '@/utils/navigation'

const route = useRoute()
const router = useRouter()
const userAvatar = ref('')

const WELCOME_MESSAGE = '您好，我是 Chabst 智能客服助手，可以为您解答商品咨询、订单查询、退换货政策等问题。请问有什么可以帮您？'

const defaultQuestions = [
  '如何申请退货退款？',
  '我的订单什么时候发货？',
  '我的快递到哪了？',
  '有哪些优惠活动？',
  '配送运费怎么计算？'
]

const productQuestions = [
  '这件商品的价格和规格是什么？',
  '这件商品什么时候发货？',
  '如何申请退换货？'
]

const messageListRef = ref(null)
const messages = ref([])
const inputText = ref('')
const sending = ref(false)
const productContext = ref(null)
let abortController = null
let messageSeq = 0

const productId = computed(() => {
  const id = Number(route.query.productId)
  return Number.isFinite(id) && id > 0 ? id : null
})

const quickQuestions = computed(() => {
  return productContext.value ? productQuestions : defaultQuestions
})

const showQuickQuestions = computed(() => {
  return !sending.value && messages.value.filter(m => m.role === 'user').length === 0
})

const uid = () => localStorage.getItem('userId') || 'guest'
const sessionStorageKey = () => `cs_session_${uid()}`
const messagesStorageKey = () => `cs_messages_${uid()}`

const createMessage = (role, content, extra = {}) => ({
  id: `m_${Date.now()}_${++messageSeq}`,
  role,
  content,
  time: Date.now(),
  ...extra
})

const createSessionId = () => {
  return `cs-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`
}

const loadSessionId = () => {
  let sessionId = localStorage.getItem(sessionStorageKey())
  if (!sessionId) {
    sessionId = createSessionId()
    localStorage.setItem(sessionStorageKey(), sessionId)
  }
  return sessionId
}

const saveMessages = () => {
  try {
    // 只持久化已完成的消息，避免刷新后残留“正在输入”
    const data = messages.value
      .filter(m => !m.streaming)
      .slice(-100)
      .map(m => ({ role: m.role, content: m.content, time: m.time, error: m.error }))
    localStorage.setItem(messagesStorageKey(), JSON.stringify(data))
  } catch (error) {
    console.warn('保存客服聊天记录失败', error)
  }
}

const restoreMessages = () => {
  try {
    const raw = localStorage.getItem(messagesStorageKey())
    if (!raw) return false
    const saved = JSON.parse(raw)
    if (!Array.isArray(saved) || saved.length === 0) return false
    messages.value = saved.map(item => createMessage(item.role, item.content, {
      time: item.time || Date.now(),
      error: item.error
    }))
    return true
  } catch (error) {
    console.warn('恢复客服聊天记录失败', error)
    return false
  }
}

const resetMessages = () => {
  messages.value = [createMessage('assistant', WELCOME_MESSAGE)]
}

const formatTime = (time) => {
  if (!time) return ''
  const date = new Date(time)
  const now = new Date()
  const diff = now - date
  if (diff < 60000) return '刚刚'
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  return `${hours}:${minutes}`
}

const scrollToBottom = () => {
  nextTick(() => {
    if (messageListRef.value) {
      messageListRef.value.scrollTop = messageListRef.value.scrollHeight
    }
  })
}

const goBack = () => {
  appBack('/user')
}

const newSession = () => {
  if (sending.value) {
    stopGenerating()
  }
  localStorage.setItem(sessionStorageKey(), createSessionId())
  resetMessages()
  localStorage.removeItem(messagesStorageKey())
  inputText.value = ''
  showToast('已开启新会话')
}

const stopGenerating = () => {
  if (abortController) {
    abortController.abort()
  }
}

const sendMessage = async (presetText) => {
  if (sending.value) return

  const content = (typeof presetText === 'string' ? presetText : inputText.value).trim()
  if (!content) {
    showToast('请输入您的问题')
    return
  }
  inputText.value = ''

  // 首次咨询商品时附带商品上下文，便于 AI 调用商品查询工具
  const hasUserMessage = messages.value.some(m => m.role === 'user')
  let apiMessage = content
  if (productContext.value && !hasUserMessage) {
    apiMessage = `[咨询商品] 商品ID：${productContext.value.id}，商品名称：${productContext.value.name}。用户问题：${content}`
  }

  messages.value.push(createMessage('user', content))
  messages.value.push(createMessage('assistant', '', { streaming: true }))
  // 取响应式代理对象，确保流式更新能触发视图刷新
  const assistantMsg = messages.value[messages.value.length - 1]
  sending.value = true
  abortController = new AbortController()
  scrollToBottom()

  try {
    const fullContent = await aiCustomerServiceApi.chat({
      message: apiMessage,
      sessionId: loadSessionId(),
      signal: abortController.signal,
      onToken: (token, full) => {
        assistantMsg.content = full
        scrollToBottom()
      }
    })
    assistantMsg.content = fullContent || assistantMsg.content
    if (!assistantMsg.content) {
      assistantMsg.content = '抱歉，我暂时没有获取到回复，请稍后再试。'
      assistantMsg.error = true
    }
  } catch (error) {
    if (error?.name === 'AbortError') {
      if (assistantMsg.content) {
        assistantMsg.content += '\n（已停止生成）'
      } else {
        const index = messages.value.findIndex(m => m.id === assistantMsg.id)
        if (index !== -1) {
          messages.value.splice(index, 1)
        }
      }
    } else {
      console.error('智能客服对话失败:', error)
      const rawMessage = error?.message || ''
      const errorMessage = (!rawMessage || rawMessage === 'Failed to fetch' || rawMessage.includes('NetworkError'))
        ? '网络异常，无法连接客服服务，请稍后再试'
        : rawMessage
      if (!assistantMsg.content) {
        assistantMsg.content = errorMessage
        assistantMsg.error = true
      }
      showToast(errorMessage)
    }
  } finally {
    assistantMsg.streaming = false
    sending.value = false
    abortController = null
    saveMessages()
    scrollToBottom()
  }
}

const onEnter = (event) => {
  // 输入法组合输入时按回车不发送
  if (event?.isComposing) return
  sendMessage()
}

const askQuestion = (question) => {
  sendMessage(question)
}

const initProductContext = async () => {
  if (!productId.value) return
  try {
    const product = await productApi.getById(productId.value)
    if (product) {
      productContext.value = {
        id: product.id || productId.value,
        name: product.name || `商品 ${productId.value}`
      }
    }
  } catch (error) {
    console.warn('获取咨询商品信息失败:', error)
  }
}

const initUserAvatar = async () => {
  if (!localStorage.getItem('token')) return
  try {
    const user = await memberApi.getBasic()
    userAvatar.value = user?.avatar || ''
  } catch (error) {
    console.warn('获取用户头像失败:', error)
  }
}

onMounted(async () => {
  loadSessionId()
  if (!restoreMessages()) {
    resetMessages()
  }
  scrollToBottom()
  await Promise.all([initProductContext(), initUserAvatar()])
})

onUnmounted(() => {
  if (abortController) {
    abortController.abort()
  }
})
</script>

<style scoped>
.customer-service-page {
  height: 100vh;
  height: 100dvh;
  display: flex;
  flex-direction: column;
  background:
    radial-gradient(circle at 100% 0%, #ffe9e2 0%, transparent 32%),
    var(--bg);
}

.new-session-btn {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 5px 10px;
  color: var(--brand);
  font-size: 12px;
  font-weight: 600;
  background: var(--brand-soft);
  border-radius: 12px;
}

.product-context {
  display: flex;
  align-items: center;
  gap: 5px;
  margin: 8px 12px 0;
  padding: 8px 12px;
  background: var(--brand-soft);
  color: var(--brand);
  font-size: 12px;
  border-radius: 12px;
  flex-shrink: 0;
}

.product-context-label {
  color: var(--ink-3);
}

.product-context-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex: 1;
}

.message-list {
  flex: 1;
  overflow-y: auto;
  padding: 16px 14px;
}

.message-row {
  display: flex;
  gap: 9px;
  margin-bottom: 16px;
  align-items: flex-start;
}

.message-row.user {
  justify-content: flex-end;
}

.avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 17px;
}

.assistant-avatar {
  background: var(--brand-gradient);
  color: #fff;
  box-shadow: 0 4px 12px rgba(255, 77, 79, 0.24);
}

.user-avatar {
  background: var(--surface);
  color: var(--ink-2);
  border: 1px solid var(--line);
  box-shadow: 0 2px 8px rgba(23, 24, 40, 0.06);
  overflow: hidden;
}

.user-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 50%;
  display: block;
}

.message-main {
  max-width: 74%;
  display: flex;
  flex-direction: column;
}

.message-row.user .message-main {
  align-items: flex-end;
}

.message-bubble {
  padding: 11px 14px;
  border-radius: 4px 18px 18px 18px;
  background: var(--surface);
  color: var(--ink-1);
  font-size: 14px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
  box-shadow: 0 4px 14px rgba(23, 24, 40, 0.06);
}

.message-row.user .message-bubble {
  background: var(--brand-gradient);
  color: #fff;
  border-radius: 18px 4px 18px 18px;
  box-shadow: 0 6px 16px rgba(255, 77, 79, 0.22);
}

.message-bubble.is-error {
  background: #fff1f0;
  color: #e5484d;
  box-shadow: none;
}

.message-time {
  margin-top: 4px;
  padding: 0 2px;
  font-size: 11px;
  color: var(--ink-4);
}

.typing {
  display: inline-flex;
  gap: 4px;
  padding: 3px 0;
}

.typing i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--brand);
  opacity: 0.4;
  animation: typing-bounce 1.2s infinite ease-in-out;
}

.typing i:nth-child(2) {
  animation-delay: 0.2s;
}

.typing i:nth-child(3) {
  animation-delay: 0.4s;
}

@keyframes typing-bounce {
  0%, 60%, 100% {
    transform: translateY(0);
    opacity: 0.4;
  }
  30% {
    transform: translateY(-4px);
    opacity: 1;
  }
}

.quick-questions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 4px 14px 10px;
  flex-shrink: 0;
}

.quick-question {
  padding: 7px 13px;
  background: var(--surface);
  border: 1px solid rgba(255, 77, 79, 0.15);
  border-radius: 16px;
  color: var(--ink-2);
  font-size: 12px;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(23, 24, 40, 0.04);
  transition: all 0.18s ease;
}

.quick-question:active {
  background: var(--brand-soft);
  color: var(--brand);
  border-color: rgba(255, 77, 79, 0.3);
}

.input-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  padding-bottom: calc(10px + env(safe-area-inset-bottom));
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: saturate(180%) blur(18px);
  -webkit-backdrop-filter: saturate(180%) blur(18px);
  box-shadow: 0 -6px 20px rgba(23, 24, 40, 0.06);
  flex-shrink: 0;
}

.input-field {
  flex: 1;
  padding: 9px 14px;
  background: #f2f3f8;
  border-radius: 20px;
}

.input-bar :deep(.van-button) {
  height: 38px;
  border-radius: 19px;
}

.send-btn {
  flex-shrink: 0;
  min-width: 56px;
}
</style>
