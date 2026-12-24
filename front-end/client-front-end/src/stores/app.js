/**
 * 应用全局状态
 */
import { defineStore } from 'pinia'
import { ref } from 'vue'
import { memberApi } from '@/api'

export const useAppStore = defineStore('app', () => {
  // ========== 状态 ==========
  // 设备信息
  const isMobile = ref(true)
  const isApp = ref(false)

  // UI状态
  const loading = ref(false)
  const tabBarVisible = ref(true)

  // 分类数据缓存
  const categories = ref([])
  const brands = ref([])

  // 消息未读数
  const unreadSum = ref(0)

  // 消息刷新触发器（每次收到新消息时递增，用于监听消息变化）
  const messageRefreshTrigger = ref(0)
  // 最近一次收到消息的发送者id（用于按id刷新单个会话）
  const messageRefreshMemberId = ref(null)

  // 底部 Tab 重复点击刷新触发器（记录当前需要刷新的 Tab 名称）
  const tabRefreshName = ref('')
  const tabRefreshTrigger = ref(0)

  // 从私聊对话页返回消息页时，待刷新聊天 Tab 的标记
  const chatTabRefreshPending = ref(false)

  // 底部 4 个 Tab：长时间未点击后再点击触发刷新的阈值（5 分钟）
  const TAB_STALE_INTERVAL = 5 * 60 * 1000
  // 各底部 Tab 上次点击时间
  const lastTabClickTimes = {}

  // ========== 方法 ==========
  function setLoading(value) {
    loading.value = value
  }

  function setTabBarVisible(value) {
    tabBarVisible.value = value
  }

  function setCategories(value) {
    categories.value = value
  }

  function setBrands(value) {
    brands.value = value
  }

  function setUnreadSum(value) {
    unreadSum.value = value
  }

  // 刷新未读数
  async function refreshUnreadCount() {
    try {
      const unread = await memberApi.getUnread()
      if (unread && unread.unreadSum !== undefined) {
        unreadSum.value = Number(unread.unreadSum) || 0
      }
    } catch (error) {
      console.error('[AppStore] 刷新未读数失败', error)
    }
  }

  // 触发消息刷新（收到 websocket 消息时调用）
  function triggerMessageRefresh(memberId) {
    messageRefreshMemberId.value = memberId ?? null
    messageRefreshTrigger.value++
    // 同时刷新未读数
    refreshUnreadCount()
  }

  // 触发指定底部 Tab 页面的刷新
  function triggerTabRefresh(name) {
    tabRefreshName.value = name
    tabRefreshTrigger.value++
  }

  // 记录某个底部 Tab 被点击
  function markTabClicked(name) {
    lastTabClickTimes[name] = Date.now()
  }

  // 判断某个底部 Tab 是否长时间未被点击（首次点击返回 false，由页面自身初始化加载）
  function isTabStale(name) {
    const last = lastTabClickTimes[name]
    if (!last) return false
    return Date.now() - last >= TAB_STALE_INTERVAL
  }

  // 标记返回消息页时需要刷新聊天 Tab
  function requestChatTabRefresh() {
    chatTabRefreshPending.value = true
  }

  // 读取并清除聊天 Tab 刷新标记（返回 true 表示需要刷新）
  function consumeChatTabRefresh() {
    const pending = chatTabRefreshPending.value
    chatTabRefreshPending.value = false
    return pending
  }

  return {
    isMobile,
    isApp,
    loading,
    tabBarVisible,
    categories,
    brands,
    unreadSum,
    messageRefreshTrigger,
    messageRefreshMemberId,
    tabRefreshName,
    tabRefreshTrigger,
    chatTabRefreshPending,
    setLoading,
    setTabBarVisible,
    setCategories,
    setBrands,
    setUnreadSum,
    triggerMessageRefresh,
    triggerTabRefresh,
    markTabClicked,
    isTabStale,
    requestChatTabRefresh,
    consumeChatTabRefresh,
    refreshUnreadCount
  }
})
