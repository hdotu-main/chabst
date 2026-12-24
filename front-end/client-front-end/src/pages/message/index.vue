<template>
  <div class="message-page">
    <div class="page-header">
      <div class="header-title">消息</div>
    </div>

    <div v-if="!authStore.isLogin" class="login-tip">
      <van-empty image="search" description="登录后查看消息">
        <van-button type="primary" size="small" @click="goLogin">立即登录</van-button>
      </van-empty>
    </div>

    <div v-else class="content">
      <!-- Tab 导航 -->
      <van-tabs ref="tabsRef" v-model:active="activeTab" @change="onTabChange">
        <!-- 通知 -->
        <van-tab>
          <template #title>
            <span class="tab-title-wrap">
              通知
              <span v-if="unreadNotice > 0" class="tab-badge">{{ unreadNotice > 99 ? '99+' : unreadNotice }}</span>
            </span>
          </template>
          <van-pull-refresh v-model="refreshing" @refresh="onRefresh" class="tab-refresh">
          <div class="tab-content">
            <div v-if="noticeLoading && !refreshing" class="tab-loading">
              <van-loading size="24px">加载中...</van-loading>
            </div>
            <van-empty v-else-if="!refreshing && noticeList.length === 0" description="暂无通知" />
            <div v-else class="message-list">
              <div
                v-for="item in noticeList"
                :key="item.id"
                class="message-item"
                @click="goTarget(item)"
              >
                <img :src="item.memberAvatar || item.avatar || defaultAvatar" class="msg-avatar" @click.stop="goToUserDetail(item.memberId)" />
                <div class="msg-content">
                  <div class="msg-header">
                    <span class="msg-name" @click.stop="goToUserDetail(item.memberId)">{{ item.memberName || item.nickname }}</span>
                    <span class="msg-time">{{ formatTime(item.createTime) }}</span>
                  </div>
                  <div class="msg-text">
                    {{ getContentPrefix(item) }}<span v-if="getTargetContent(item)" class="msg-target" @click.stop="goTarget(item)">{{ getTargetContent(item) }}</span>
                  </div>
                  <div v-if="item.strategyId" class="msg-preview" @click.stop="goTarget(item)">
                    <img v-if="item.cover" :src="item.cover" class="preview-img" />
                    <span v-if="item.title" class="preview-text">{{ item.title }}</span>
                  </div>
                </div>
              </div>
            </div>
          </div>
          </van-pull-refresh>
        </van-tab>

        <!-- 聊天 -->
        <van-tab>
          <template #title>
            <span class="tab-title-wrap">
              聊天
              <span v-if="unreadChat > 0" class="tab-badge">{{ unreadChat > 99 ? '99+' : unreadChat }}</span>
            </span>
          </template>
          <van-pull-refresh v-model="refreshing" @refresh="onRefresh" class="tab-refresh">
          <div class="tab-content">
            <div v-if="chatLoading && !refreshing" class="tab-loading">
              <van-loading size="24px">加载中...</van-loading>
            </div>
            <van-empty v-else-if="!refreshing && chatList.length === 0" description="暂无聊天" />
            <div v-else class="chat-list">
              <div
                v-for="item in chatList"
                :key="item.id"
                class="chat-item"
                @click="goChat(item)"
              >
                <div class="chat-avatar-wrap">
                  <img :src="item.avatar || defaultAvatar" class="chat-avatar" />
                  <van-badge v-if="item.unreadCount > 0" :content="item.unreadCount > 99 ? '99+' : item.unreadCount" />
                </div>
                <div class="chat-info">
                  <div class="chat-header">
                    <span class="chat-name">{{ item.nickname }}</span>
                    <span class="chat-time">{{ formatTime(item.createTime || item.updateTime) }}</span>
                  </div>
                  <div class="chat-last">{{ item.content || '暂无消息' }}</div>
                </div>
              </div>
            </div>
          </div>
          </van-pull-refresh>
        </van-tab>

        <!-- 回复 -->
        <van-tab>
          <template #title>
            <span class="tab-title-wrap">
              回复
              <span v-if="unreadReply > 0" class="tab-badge">{{ unreadReply > 99 ? '99+' : unreadReply }}</span>
            </span>
          </template>
          <van-pull-refresh v-model="refreshing" @refresh="onRefresh" class="tab-refresh">
          <div class="tab-content">
            <div v-if="replyLoading && !refreshing" class="tab-loading">
              <van-loading size="24px">加载中...</van-loading>
            </div>
            <van-empty v-else-if="!refreshing && replyList.length === 0" description="暂无回复" />
            <div v-else class="message-list">
              <div
                v-for="item in replyList"
                :key="item.id"
                class="message-item"
                @click="goTarget(item)"
              >
                <img :src="item.memberAvatar || item.avatar || defaultAvatar" class="msg-avatar" @click.stop="goToUserDetail(item.memberId)" />
                <div class="msg-content">
                  <div class="msg-header">
                    <span class="msg-name" @click.stop="goToUserDetail(item.memberId)">{{ item.memberName || item.nickname }}</span>
                    <span class="msg-time">{{ formatTime(item.createTime) }}</span>
                  </div>
                  <div class="msg-text">
                    {{ getContentPrefix(item) }}<span v-if="getTargetContent(item)" class="msg-target" @click.stop="goTarget(item)">{{ getTargetContent(item) }}</span>
                  </div>
                  <div v-if="item.content" class="msg-content-text">{{ item.content }}</div>
                  <div v-if="item.strategyId" class="msg-preview" @click.stop="goTarget(item)">
                    <img v-if="item.cover" :src="item.cover" class="preview-img" />
                    <span v-if="item.title" class="preview-text">{{ item.title }}</span>
                  </div>
                </div>
              </div>
            </div>
          </div>
          </van-pull-refresh>
        </van-tab>

      </van-tabs>
    </div>

    <van-back-top :bottom="84" :right="16" />
    <TabBar />
  </div>
</template>

<script setup>
import { ref, nextTick, onMounted, onUnmounted, onActivated, onDeactivated, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore, useAppStore } from '@/stores'
import { messageApi, dialogueApi, memberApi } from '@/api'
import TabBar from '@/components/common/TabBar.vue'
import wsClient from '@/utils/websocket'

defineOptions({ name: 'Message' })

const router = useRouter()
const authStore = useAuthStore()
const appStore = useAppStore()

// 内容类型映射（对应 LikeEnum 的 value）
const likeTypeMap = {
  1: '攻略',
  2: '攻略评论',
  3: '攻略回复',
  4: '讨论',
  5: '讨论回复'
}

// 获取消息前缀文本
const getContentPrefix = (item) => {
  const memberName = item.memberName || item.nickname || '某人'

  // 根据不同 type 拼接不同的文案
  switch (item.type) {
    case 1: // LIKE_STRATEGY
      return `${memberName}点赞了你的${likeTypeMap[1]}: `
    case 2: // LIKE_COMMENT
      return `${memberName}点赞了你的${likeTypeMap[2]}: `
    case 3: // LIKE_REPLY
      return `${memberName}点赞了你的${likeTypeMap[3]}: `
    case 5: // LIKE_DISCUSSION
      return `${memberName}点赞了你的${likeTypeMap[4]}: `
    case 6: // COMMENT_STRATEGY
      return `${memberName}评论了你的${likeTypeMap[1]}: `
    case 7: // COMMENT_DISCUSSION
      return `${memberName}向您求助: `
    case 8: // REPLY_COMMENT
      return `${memberName}回复了你的评论: `
    case 9: // FOLLOW
      return `${memberName}关注了你`
    default:
      return ''
  }
}

// 获取 target 内容（用于显示蓝色）
const getTargetContent = (item) => {
  if (item.type === 9) return '' // 关注类型没有 target
  return item.target || ''
}

const defaultAvatar = 'https://fastly.jsdelivr.net/npm/@vant/assets/user-active.png'
const activeTab = ref(0)
const tabsRef = ref(null)
const noticeLoading = ref(false)
const chatLoading = ref(false)
const replyLoading = ref(false)
const refreshing = ref(false)

// 各 Tab 是否已完成首次加载（空列表也算已加载，切换 Tab 不重复请求）
const loadedTabs = { 0: false, 1: false, 2: false }

// 列表请求版本号，防止切换/刷新时旧请求回写
let listVersion = 0

// 滚动位置按 Tab 分别保存
const SCROLL_PREFIX = 'messageScrollTop:'
const getScrollKey = (tab = activeTab.value) => `${SCROLL_PREFIX}${tab}`
let savedScrollTop = 0

const getCurrentScrollTop = () => window.scrollY || document.documentElement.scrollTop

const saveScrollPosition = () => {
  if (!authStore.isLogin) return
  const top = getCurrentScrollTop()
  savedScrollTop = top
  sessionStorage.setItem(getScrollKey(), String(top))
}

const restoreScrollPosition = (tab = activeTab.value) => {
  if (!authStore.isLogin) return
  const stored = sessionStorage.getItem(`${SCROLL_PREFIX}${tab}`)
  const top = stored == null ? 0 : Number(stored) || 0
  nextTick(() => {
    requestAnimationFrame(() => {
      window.scrollTo({ top, behavior: 'auto' })
    })
  })
}

// 保存Tab状态到localStorage
const saveTabState = () => {
  localStorage.setItem('messageActiveTab', activeTab.value)
}

// 恢复Tab状态
const restoreTabState = () => {
  const savedTab = localStorage.getItem('messageActiveTab')
  if (savedTab) {
    activeTab.value = parseInt(savedTab)
  }
}

// 监听状态变化，自动保存 Tab 与切换前的滚动位置
watch(activeTab, (val, oldVal) => {
  if (oldVal !== undefined && oldVal !== val) {
    sessionStorage.setItem(`${SCROLL_PREFIX}${oldVal}`, String(getCurrentScrollTop()))
  }
  saveTabState()
  restoreScrollPosition(val)
})

// 未读数
const unreadNotice = ref(0)
const unreadChat = ref(0)
const unreadReply = ref(0)
const unreadSum = ref(0)

// 各Tab的数据
const noticeList = ref([])
const chatList = ref([])
const replyList = ref([])

// 分页标记
const noticeLastTime = ref(null)
const replyLastTime = ref(null)
const chatLastId = ref(null)

const formatTime = (time) => {
  if (!time) return ''
  const date = new Date(time)
  const now = new Date()
  const diff = now - date

  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
  if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`
  if (diff < 604800000) return `${Math.floor(diff / 86400000)}天前`

  return `${date.getMonth() + 1}-${date.getDate()}`
}

const goLogin = () => {
  router.push({ name: 'Login', query: { redirect: '/message' } })
}

const goTarget = (item) => {
  if (item.strategyId) {
    const query = {}
    if (item.commentId) {
      query.commentId = item.commentId
    }
    if (item.replyId) {
      query.replyId = item.replyId
    }
    router.push({ name: 'StrategyDetail', params: { id: item.strategyId }, query })
  }
}

const goChat = async (item) => {
  // 先获取用户信息
  try {
    const userInfo = await memberApi.getById(item.targetId)
    // 将用户信息存到 sessionStorage 供对话页面使用
    sessionStorage.setItem('chatUserInfo', JSON.stringify(userInfo))
  } catch (error) {
    console.error('获取用户信息失败', error)
  }
  // 跳转到私聊对话页面
  router.push({ name: 'PrivateChat', params: { id: item.targetId } })
}

// 跳转到用户详情
const goToUserDetail = async (memberId) => {
  if (!memberId) return
  try {
    const userInfo = await memberApi.getById(memberId)
    sessionStorage.setItem('userDetailInfo', JSON.stringify(userInfo))
  } catch (error) {
    console.error('获取用户信息失败', error)
  }
  router.push({ name: 'UserDetail', query: { userId: memberId } })
}

// 标记已读
const markAsRead = async (type) => {
  try {
    await messageApi.confirm(type)
  } catch (err) {
    console.error('标记已读失败', err)
  }
}

// 加载未读数
const loadUnreadCount = async () => {
  try {
    const unread = await memberApi.getUnread()
    if (unread) {
      unreadNotice.value = Number(unread.unreadNotice) || 0
      unreadChat.value = Number(unread.unreadChat) || 0
      // 回复 Tab 聚合评论回复与商品讨论两类未读
      unreadReply.value = (Number(unread.unreadCommentReply) || 0) + (Number(unread.unreadDiscussion) || 0)
      unreadSum.value = Number(unread.unreadSum) || 0
      // 同步到全局状态
      appStore.setUnreadSum(unreadSum.value)
      // 角标显隐会改变 Tab 标题宽度，重新计算下划线位置，避免指示条错位
      nextTick(() => {
        tabsRef.value?.resize()
        requestAnimationFrame(() => tabsRef.value?.resize())
      })
    }
  } catch (error) {
    console.error('获取未读数失败', error)
  }
}

// 加载通知
const loadNotice = async () => {
  const version = listVersion
  noticeLoading.value = true
  try {
    const data = await messageApi.getMyLike(noticeLastTime.value)
    if (version !== listVersion) return
    if (data && data.length > 0) {
      noticeList.value.push(...data)
      noticeLastTime.value = data[data.length - 1].createTime
    }
    loadedTabs[0] = true
  } catch (error) {
    console.error('获取通知失败', error)
  } finally {
    if (version === listVersion) {
      noticeLoading.value = false
    }
  }
}

// 加载聊天
const loadChat = async () => {
  const version = listVersion
  chatLoading.value = true
  try {
    const data = await dialogueApi.rollPageDialogue(chatLastId.value)
    if (version !== listVersion) return
    if (data && data.length > 0) {
      // 按聊天对象去重，避免实时插入的会话在翻页时重复出现
      const existingTargetIds = new Set(chatList.value.map(item => item.targetId))
      chatList.value.push(...data.filter(item => !existingTargetIds.has(item.targetId)))
      chatLastId.value = data[data.length - 1].id
    }
    loadedTabs[1] = true
  } catch (error) {
    console.error('获取聊天失败', error)
  } finally {
    if (version === listVersion) {
      chatLoading.value = false
    }
  }
}

// 加载回复
const loadReply = async () => {
  const version = listVersion
  replyLoading.value = true
  try {
    const data = await messageApi.getMyReply(replyLastTime.value)
    if (version !== listVersion) return
    if (data && data.length > 0) {
      replyList.value.push(...data)
      replyLastTime.value = data[data.length - 1].createTime
    }
    loadedTabs[2] = true
  } catch (error) {
    console.error('获取回复失败', error)
  } finally {
    if (version === listVersion) {
      replyLoading.value = false
    }
  }
}

// 选中 Tab 时标记对应消息已读并刷新未读数
const confirmTabAsRead = async (tab) => {
  if (tab === 0) {
    await markAsRead(1)
  } else if (tab === 2) {
    await markAsRead(3)
  }
  await loadUnreadCount()
}

// 重置当前 Tab 的列表与分页状态
const resetCurrentList = () => {
  listVersion++
  switch (activeTab.value) {
    case 0: // 通知
      noticeLoading.value = false
      loadedTabs[0] = false
      noticeList.value = []
      noticeLastTime.value = null
      break
    case 1: // 聊天
      chatLoading.value = false
      loadedTabs[1] = false
      chatList.value = []
      chatLastId.value = null
      break
    case 2: // 回复
      replyLoading.value = false
      loadedTabs[2] = false
      replyList.value = []
      replyLastTime.value = null
      break
  }
}

// 加载当前 Tab 的列表（强制重新请求，用于刷新）
const loadCurrentList = async () => {
  switch (activeTab.value) {
    case 0: // 通知
      await loadNotice()
      break
    case 1: // 聊天
      await loadChat()
      break
    case 2: // 回复
      await loadReply()
      break
  }
}

// 确保某个 Tab 已加载（已加载或正在加载时不重复请求）
const ensureTabLoaded = async (tab) => {
  switch (tab) {
    case 0: // 通知
      if (!loadedTabs[0] && !noticeLoading.value) await loadNotice()
      break
    case 1: // 聊天
      if (!loadedTabs[1] && !chatLoading.value) await loadChat()
      break
    case 2: // 回复
      if (!loadedTabs[2] && !replyLoading.value) await loadReply()
      break
  }
}

// 仅刷新聊天 Tab 的所有接口（从私聊对话页退出返回时触发）
const refreshChatTab = async () => {
  if (!authStore.isLogin) {
    restoreScrollPosition()
    return
  }
  chatLoading.value = false
  loadedTabs[1] = false
  chatList.value = []
  chatLastId.value = null
  // 聊天 Tab 重新加载后回到顶部
  sessionStorage.setItem(`${SCROLL_PREFIX}1`, '0')
  if (activeTab.value === 1) {
    savedScrollTop = 0
    window.scrollTo({ top: 0, behavior: 'auto' })
  }
  try {
    await loadChat()
    await loadUnreadCount()
  } catch (error) {
    console.error('刷新聊天列表失败', error)
  }
}

const onTabChange = async (name) => {
  if (!authStore.isLogin) return
  const tab = Number.isNaN(Number(name)) ? activeTab.value : Number(name)
  // 仅在首次进入该 Tab 时加载，已加载过（包括空列表）不再重复请求
  await ensureTabLoaded(tab)
  restoreScrollPosition(tab)
  // 选中 Tab 时再标记对应消息已读
  await confirmTabAsRead(tab)
}

const handleScroll = () => {
  if (!authStore.isLogin) return
  const top = getCurrentScrollTop()
  savedScrollTop = top
  sessionStorage.setItem(getScrollKey(), String(top))
}

onMounted(async () => {
  if (authStore.isLogin) {
    // 确保 WebSocket 处于连接状态（服务端重启后自动重连）
    wsClient.connect()
    // 恢复之前的状态
    restoreTabState()
    // 根据状态加载对应数据（与 Tab 切换共用加载状态，避免重复请求）
    await ensureTabLoaded(activeTab.value)
    // 首次进入页面时，标记当前选中的 Tab 已读并刷新未读数
    await confirmTabAsRead(activeTab.value)
    // 数据渲染完成后恢复上次的滚动位置
    restoreScrollPosition()
  }
  window.addEventListener('scroll', handleScroll)
})

onActivated(() => {
  // 页面处于激活状态时才监听滚动，避免其他页面的滚动覆盖消息页保存的位置
  window.addEventListener('scroll', handleScroll)
  if (authStore.isLogin) {
    // 页面重新激活时检查并恢复 WebSocket 连接
    wsClient.connect()
  }
  // 从私聊对话页退出返回时，仅刷新聊天 Tab
  if (appStore.consumeChatTabRefresh()) {
    refreshChatTab()
  } else {
    restoreScrollPosition()
  }
})

onDeactivated(() => {
  // 离开消息页（如跳转攻略详情）后停止监听，防止详情页滚动改写消息页的滚动位置
  window.removeEventListener('scroll', handleScroll)
  saveScrollPosition()
})

onUnmounted(() => {
  saveScrollPosition()
  window.removeEventListener('scroll', handleScroll)
})

// 刷新全部三个 Tab（下拉刷新及再次点击底部“消息”Tab 时触发）
const refreshAllTabs = async () => {
  if (!authStore.isLogin) return
  refreshing.value = true
  const version = ++listVersion
  try {
    noticeLoading.value = false
    chatLoading.value = false
    replyLoading.value = false
    loadedTabs[0] = false
    loadedTabs[1] = false
    loadedTabs[2] = false
    noticeList.value = []
    noticeLastTime.value = null
    chatList.value = []
    chatLastId.value = null
    replyList.value = []
    replyLastTime.value = null
    // 重置三个 Tab 的滚动位置并回到顶部
    savedScrollTop = 0
    for (let i = 0; i < 3; i++) {
      sessionStorage.setItem(`${SCROLL_PREFIX}${i}`, '0')
    }
    window.scrollTo({ top: 0, behavior: 'auto' })
    await Promise.all([
      loadNotice(),
      loadChat(),
      loadReply()
    ])
    if (version !== listVersion) return
    // 刷新时只标记当前选中的 Tab 已读，未选中的 Tab 保持未读状态
    await confirmTabAsRead(activeTab.value)
  } catch (error) {
    console.error('刷新失败', error)
  } finally {
    if (version === listVersion) {
      refreshing.value = false
    }
  }
}

// 下拉刷新：与再次点击底部“消息”Tab 一样，刷新全部三个 Tab
const onRefresh = async () => {
  if (!authStore.isLogin) {
    refreshing.value = false
    return
  }
  await refreshAllTabs()
}

watch(() => appStore.tabRefreshTrigger, (newVal, oldVal) => {
  if (newVal !== oldVal && newVal > 0 && appStore.tabRefreshName === 'Message') {
    refreshAllTabs()
  }
})

// 收到新消息时，按发送者id查询刚刚更新的单个会话并移动到列表顶部
const refreshSingleChat = async (targetId) => {
  const version = listVersion
  try {
    const data = await dialogueApi.getDialogue(targetId)
    if (version !== listVersion) return
    if (!data) {
      // 会话记录不存在时兜底重新加载会话列表
      chatLoading.value = false
      loadedTabs[1] = false
      chatList.value = []
      chatLastId.value = null
      await loadChat()
      return
    }
    loadedTabs[1] = true
    const index = chatList.value.findIndex(item => item.targetId === targetId)
    if (index !== -1) {
      chatList.value.splice(index, 1)
    }
    chatList.value.unshift(data)
  } catch (error) {
    console.error('刷新单个会话失败，回退刷新会话列表', error)
    try {
      resetCurrentList()
      await loadCurrentList()
    } catch (e) {
      console.error('回退刷新会话列表失败', e)
    }
  }
}

// 监听全局消息刷新触发器（收到 websocket 消息时触发）
watch(() => appStore.messageRefreshTrigger, async (newVal, oldVal) => {
  if (newVal !== oldVal && newVal > 0) {
    if (!authStore.isLogin) return
    const senderId = Number(appStore.messageRefreshMemberId)
    if (activeTab.value === 1) {
      if (senderId) {
        // 当前在聊天 Tab：只按发送者id查询刚更新的会话，不查询整个会话列表
        await refreshSingleChat(senderId)
      } else {
        // 无法确定发送者时兜底重新加载会话列表
        resetCurrentList()
        await loadCurrentList()
      }
    } else {
      // 非聊天 Tab：重置聊天 Tab 缓存，切换过去时重新加载最新会话
      chatLoading.value = false
      loadedTabs[1] = false
      chatList.value = []
      chatLastId.value = null
    }
    // 刷新未读数
    await loadUnreadCount()
  }
})
</script>

<style scoped>
.message-page {
  min-height: 100vh;
  background: var(--bg);
  padding-bottom: 80px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 56px;
  padding: 0 18px;
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: saturate(180%) blur(18px);
  -webkit-backdrop-filter: saturate(180%) blur(18px);
  position: sticky;
  top: 0;
  z-index: 100;
}

.header-title {
  font-size: 22px;
  font-weight: 800;
  color: var(--ink-1);
  letter-spacing: 0.4px;
}

.login-tip {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 100px 20px;
}

.content :deep(.van-tabs__wrap) {
  position: sticky;
  top: 56px;
  z-index: 99;
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: saturate(180%) blur(18px);
  -webkit-backdrop-filter: saturate(180%) blur(18px);
  box-shadow: 0 4px 16px rgba(23, 24, 40, 0.04);
}

.content :deep(.van-tabs__nav) {
  padding-left: 8px;
  padding-right: 8px;
}

.tab-title-wrap {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.tab-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 17px;
  height: 17px;
  padding: 0 5px;
  background: var(--brand-gradient);
  color: #fff;
  font-size: 10px;
  font-weight: 700;
  line-height: 1;
  text-align: center;
  border-radius: 9px;
  box-shadow: 0 2px 6px rgba(255, 59, 92, 0.3);
}

.chat-avatar-wrap :deep(.van-badge) {
  position: absolute;
  top: -4px;
  right: -4px;
  min-width: 17px;
  height: 17px;
  padding: 0 4px;
  background: var(--brand-gradient);
  color: #fff;
  font-size: 10px;
  font-weight: 700;
  line-height: 17px;
  text-align: center;
  border-radius: 9px;
  box-shadow: 0 2px 6px rgba(255, 59, 92, 0.3);
}

.tab-refresh {
  min-height: calc(100vh - 150px);
}

.tab-content {
  min-height: calc(100vh - 150px);
  background: var(--bg);
}

.tab-loading {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: calc(100vh - 150px);
}

.message-list,
.chat-list {
  padding: 12px 12px 4px;
}

.message-item,
.chat-item {
  display: flex;
  gap: 12px;
  padding: 14px;
  background: var(--surface);
  margin-bottom: 10px;
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-card);
  cursor: pointer;
  transition: transform 0.18s ease;
}

.message-item:active,
.chat-item:active {
  transform: scale(0.985);
}

.msg-avatar,
.chat-avatar {
  width: 46px;
  height: 46px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
  cursor: pointer;
  border: 2px solid #fff;
  box-shadow: 0 2px 8px rgba(23, 24, 40, 0.12);
}

.chat-avatar-wrap {
  position: relative;
  flex-shrink: 0;
}

.msg-content,
.chat-info {
  flex: 1;
  min-width: 0;
}

.msg-header,
.chat-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 5px;
}

.msg-name,
.chat-name {
  font-size: 15px;
  font-weight: 700;
  color: var(--ink-1);
  cursor: pointer;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.msg-name:active,
.chat-name:active {
  opacity: 0.7;
}

.msg-time,
.chat-time {
  font-size: 11px;
  color: var(--ink-4);
  margin-left: auto;
  flex-shrink: 0;
}

.msg-text,
.chat-last {
  font-size: 13px;
  color: var(--ink-2);
  line-height: 1.5;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.msg-target {
  color: var(--brand);
  font-weight: 500;
  cursor: pointer;
}

.msg-content-text {
  font-size: 13px;
  color: var(--ink-2);
  line-height: 1.55;
  margin-top: 8px;
  padding: 10px 12px;
  background: #f6f7fb;
  border-radius: 12px;
}

.msg-preview {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 8px;
  padding: 8px 10px;
  background: #f6f7fb;
  border-radius: 12px;
  cursor: pointer;
}

.preview-img {
  width: 42px;
  height: 42px;
  border-radius: 10px;
  object-fit: cover;
  background: #eef0f5;
}

.preview-text {
  font-size: 12px;
  color: var(--ink-3);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex: 1;
}
</style>
