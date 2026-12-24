<template>
  <van-tabbar
    v-model="active"
    :fixed="true"
    :safe-area-inset-bottom="true"
    @change="onChange"
  >
    <van-tabbar-item
      v-for="item in tabList"
      :key="item.name"
      :name="item.name"
      @click="onTabClick(item.name)"
    >
      <span>{{ item.label }}</span>
      <template #icon="{ active: isActive }">
        <span class="tab-icon" :class="{ active: isActive }">
          <van-icon :name="isActive ? item.activeIcon : item.icon" />
        </span>
        <span
          v-if="item.name === 'Message' && badgeCount > 0"
          class="red-badge"
        >{{ badgeText }}</span>
      </template>
    </van-tabbar-item>
  </van-tabbar>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore, useAppStore } from '@/stores'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const appStore = useAppStore()

const tabList = [
  { name: 'Buy', label: '购买', icon: 'shop-o', activeIcon: 'shop' },
  { name: 'Explore', label: '探索', icon: 'guide-o', activeIcon: 'guide-o' },
  { name: 'Message', label: '消息', icon: 'chat-o', activeIcon: 'chat' },
  { name: 'User', label: '我的', icon: 'user-o', activeIcon: 'user' }
]

const badgeCount = computed(() => {
  if (!authStore.isLogin) return 0
  return appStore.unreadSum || 0
})

const badgeText = computed(() => {
  if (badgeCount.value > 99) return '99+'
  return badgeCount.value.toString()
})

const active = computed({
  get: () => {
    const name = route.name
    return tabList.find(item => item.name === name)?.name || 'Buy'
  },
  set: () => {}
})

// 待切换完成后触发的长时间未点击刷新
let pendingStaleRefresh = null

const onChange = (name) => {
  router.replace({ name }).then(() => {
    if (pendingStaleRefresh === name) {
      pendingStaleRefresh = null
      appStore.triggerTabRefresh(name)
    }
  }).catch(() => {
    pendingStaleRefresh = null
  })
}

// 点击底部 Tab：
// 1. 再次点击当前已激活的 Tab：立即触发对应页面刷新
// 2. 点击长时间未点击过的其他 Tab：切换完成后触发对应页面刷新
const onTabClick = (name) => {
  const stale = appStore.isTabStale(name)
  appStore.markTabClicked(name)
  if (name === route.name) {
    appStore.triggerTabRefresh(name)
  } else if (stale) {
    pendingStaleRefresh = name
  }
}
</script>

<style scoped>
:deep(.van-tabbar) {
  height: 64px;
  padding-bottom: env(safe-area-inset-bottom);
}

:deep(.van-tabbar-item) {
  position: relative;
}

:deep(.van-tabbar-item__icon) {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  height: 28px;
  margin-bottom: 4px;
}

.tab-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 28px;
  border-radius: 14px;
  transition: all 0.25s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.tab-icon.active {
  background: linear-gradient(135deg, rgba(255, 122, 69, 0.16) 0%, rgba(255, 59, 92, 0.16) 100%);
  color: var(--brand);
  transform: translateY(-1px);
}

.red-badge {
  position: absolute;
  top: -4px;
  left: calc(50% + 8px);
  min-width: 16px;
  height: 16px;
  padding: 0 4px;
  background: linear-gradient(135deg, #ff7a45 0%, #ff3b5c 100%);
  color: #fff;
  font-size: 10px;
  font-weight: 700;
  line-height: 16px;
  text-align: center;
  border-radius: 8px;
  box-shadow: 0 2px 6px rgba(255, 59, 92, 0.35);
}
</style>
