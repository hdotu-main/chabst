<template>
  <router-view v-slot="{ Component }">
    <keep-alive :include="['Buy', 'Explore', 'Message', 'User', 'SearchScan', 'CategoryDetail', 'BrandDetail']">
      <component :is="Component" />
    </keep-alive>
  </router-view>
</template>

<script setup>
import { onMounted, onUnmounted } from 'vue'
import { useAuthStore, useAppStore } from '@/stores'
import wsClient from '@/utils/websocket'

// 应用启动时恢复用户状态
const authStore = useAuthStore()
const appStore = useAppStore()

// 被顶下线时同步清理 Pinia 中的登录状态（本地存储已由 websocket.js 清理）
const handleSsoKicked = () => {
  authStore.clearAuth()
}

onMounted(async () => {
  window.addEventListener('sso-kicked', handleSsoKicked)
  // 如果有 token，尝试获取用户信息
  if (authStore.token && !authStore.userInfo) {
    await authStore.fetchUserInfo()
  }
  // 注入 appStore 引用，使 WebSocket 收到新消息时能触发全局消息刷新
  wsClient.setAppStore(appStore)
  // 初始化未读数（独立未读接口走 Redis 缓存，高频读取开销低）
  if (authStore.token) {
    await appStore.refreshUnreadCount()
    // 全局连接 WebSocket
    wsClient.connect()
  }
})

onUnmounted(() => {
  window.removeEventListener('sso-kicked', handleSsoKicked)
  // 应用卸载时关闭 WebSocket（可选，通常不需要关闭）
  // wsClient.close()
})
</script>

<style>
#app {
  min-height: 100vh;
}
</style>
