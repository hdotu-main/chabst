<template>
  <div class="follow-list-page">
    <!-- 导航栏 -->
    <van-nav-bar :title="pageTitle" left-arrow @click-left="goBack" />

    <!-- 列表 -->
    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <van-list
        v-model:loading="loading"
        :finished="finished"
        :finished-text="list.length ? '没有更多了' : ''"
        @load="onLoad"
      >
        <div v-for="item in list" :key="item.id" class="user-item" @click="goUserDetail(item.id)">
          <div class="avatar">
            <img :src="item.avatar || defaultAvatar" alt="avatar" />
          </div>
          <div class="info">
            <div class="name" :class="{ 'is-self': isSelf(item) }">
              {{ item.nickname || '用户' }}
              <span v-if="isSelf(item)" class="self-tag">我</span>
            </div>
            <div class="signature">{{ item.description || '这个人很懒，什么都没写' }}</div>
          </div>
          <div v-if="!isSelf(item)" class="action">
            <van-button
              size="small"
              icon="chat-o"
              plain
              @click.stop="handleMessage(item)"
            >
              发消息
            </van-button>
            <van-button
              size="small"
              :type="getButtonType(item)"
              :class="{ 'mutual': isMutual(item), 'follow-back': isFollowBack(item), 'follow-new': isNewFollow(item) }"
              @click.stop="toggleFollow(item)"
            >
              {{ getButtonText(item) }}
            </van-button>
          </div>
        </div>
      </van-list>
    </van-pull-refresh>

    <!-- 空状态 -->
    <van-empty v-if="!loading && list.length === 0" description="还没有关注任何人" />
  </div>
</template>

<script setup>
import { useRouter, useRoute } from 'vue-router'
import { showToast } from 'vant'
import { ref, watch, computed } from 'vue'
import { memberApi } from '@/api/user'
import { followApi, dialogueApi } from '@/api'
import { appBack } from '@/utils/navigation'
import { useAuthStore } from '@/stores'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()
// 当前登录用户 ID（刷新后 authStore.userInfo 可能尚未恢复，兜底取 localStorage）
const currentUserId = computed(() => authStore.userId ?? localStorage.getItem('userId'))
// 判断列表项是否为当前登录用户自己
const isSelf = (item) => {
  if (currentUserId.value == null) return false
  return String(item.id) === String(currentUserId.value)
}
const defaultAvatar = 'https://fastly.jsdelivr.net/npm/@vant/assets/user-active.png'

// 动态页面标题
const pageTitle = computed(() => {
  return route.query.targetId ? 'TA的关注' : '我的关注'
})

const list = ref([])
const loading = ref(false)
const finished = ref(false)
const refreshing = ref(false)
const current = ref(1)
const targetId = ref(route.query.targetId || null)

// 监听路由参数变化
watch(() => route.query.targetId, (newTargetId) => {
  if (newTargetId) {
    targetId.value = newTargetId
    // 重置列表状态并重新加载
    list.value = []
    current.value = 1
    finished.value = false
    // 延迟加载，确保响应式变量已更新
    setTimeout(() => {
      onLoad()
    })
  }
})

const goBack = () => {
  appBack('/user')
}

// 发消息
const handleMessage = async (item) => {
  try {
    // 调用新建对话接口
    await dialogueApi.addDialogue(item.id)
    // 先获取用户信息
    const userInfo = await memberApi.getById(item.id)
    // 将用户信息存到 sessionStorage 供对话页面使用
    sessionStorage.setItem('chatUserInfo', JSON.stringify(userInfo))
    // 跳转到私聊对话页面
    router.push({ name: 'PrivateChat', params: { id: item.id } })
  } catch (error) {
    console.error('发起对话失败:', error)
    showToast('发起对话失败')
  }
}

const goUserDetail = async (id) => {
  // 先获取用户信息，并存到 sessionStorage 供详情页使用
  try {
    const userInfo = await memberApi.getById(id)
    sessionStorage.setItem('userDetailInfo', JSON.stringify(userInfo))
  } catch (error) {
    console.error('获取用户信息失败', error)
  }
  // 跳转到用户详情页
  router.push({ name: 'UserDetail', query: { userId: id } })
}

/**
 * 根据用户关系状态计算按钮文字
 * @param {Object} item - 用户信息
 * @returns {string} 按钮文字
 */
const getButtonText = (item) => {
  const followStatus = item.followStatus // 我是否关注了对方
  const fanStatus = item.fanStatus // 对方是否关注了我

  if (followStatus && fanStatus) {
    return '已互粉'
  } else if (followStatus && !fanStatus) {
    return '已关注'
  } else if (!followStatus && fanStatus) {
    return '回关'
  } else {
    return '关注'
  }
}

/**
 * 根据用户关系状态计算按钮类型
 * @param {Object} item - 用户信息
 * @returns {string} 按钮类型
 */
const getButtonType = (item) => {
  const followStatus = item.followStatus
  const fanStatus = item.fanStatus

  // 已关注或已互粉时使用默认样式
  if (followStatus) {
    return 'default'
  }
  // 关注或回关时使用主要样式
  return 'primary'
}

/**
 * 判断是否已互粉
 * @param {Object} item - 用户信息
 * @returns {boolean}
 */
const isMutual = (item) => {
  return item.followStatus && item.fanStatus
}

/**
 * 判断是否需要回关
 * @param {Object} item - 用户信息
 * @returns {boolean}
 */
const isFollowBack = (item) => {
  return !item.followStatus && item.fanStatus
}

/**
 * 判断是否为未关注状态（显示“关注”）
 */
const isNewFollow = (item) => {
  return !item.followStatus && !item.fanStatus
}

const toggleFollow = async (item) => {
  // 保存当前 loading 状态，并在操作期间设为 true 阻止 van-list 自动加载
  const originalLoading = loading.value
  loading.value = true

  try {
    await followApi.follow(item.id)
    // 切换关注状态
    if (item.followStatus) {
      // 当前已关注，点击后取消关注
      item.followStatus = false
      showToast('已取消关注')
    } else {
      // 当前未关注，点击后关注
      item.followStatus = true
      showToast('关注成功')
    }
  } catch (error) {
    console.error('操作失败:', error)
    showToast('操作失败')
  } finally {
    // 恢复原始 loading 状态
    loading.value = originalLoading
  }
}

const onLoad = async () => {
  if (refreshing.value) {
    list.value = []
    current.value = 1
    refreshing.value = false
  }

  try {
    // request.js 响应拦截器已经返回 res.data，所以 res 就是数据对象（数组）
    const res = await memberApi.getFollow(current.value, targetId.value)
    if (res && res.length > 0) {
      // 查看自己的关注列表时，列表中的用户必然都已被自己关注
      if (!targetId.value) {
        res.forEach(item => {
          item.followStatus = true
        })
      }
      list.value.push(...res)
      if (res.length < 10) {
        finished.value = true
      } else {
        current.value++
      }
    } else {
      finished.value = true
    }
  } catch (error) {
    console.error('获取关注列表失败:', error)
    showToast('获取关注列表失败')
  } finally {
    loading.value = false
  }
}

const onRefresh = () => {
  finished.value = false
  loading.value = true
  onLoad()
}
</script>

<style scoped>
.follow-list-page {
  min-height: 100vh;
  background: var(--bg);
}

.user-item {
  background: #fff;
  padding: 12px 16px;
  display: flex;
  align-items: center;
  gap: 12px;
  cursor: pointer;
}

.user-item:active {
  background: var(--bg);
}

.avatar {
  width: 50px;
  height: 50px;
  border-radius: 50%;
  overflow: hidden;
  flex-shrink: 0;
}

.avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.info {
  flex: 1;
  min-width: 0;
}

.name {
  font-size: 15px;
  font-weight: 500;
  color: #333;
  margin-bottom: 4px;
}

.name.is-self {
  color: transparent;
  background: linear-gradient(135deg, #ff6b9d, #c44dff);
  -webkit-background-clip: text;
  background-clip: text;
  font-weight: 700;
  display: flex;
  align-items: center;
  gap: 6px;
}

.self-tag {
  display: inline-flex;
  align-items: center;
  height: 16px;
  padding: 0 6px;
  border-radius: 8px;
  font-size: 10px;
  font-weight: 500;
  color: #fff;
  background: linear-gradient(135deg, #ff6b9d, #c44dff);
  -webkit-background-clip: border-box;
  background-clip: border-box;
  line-height: 1;
}

.signature {
  font-size: 12px;
  color: #999;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.action {
  flex-shrink: 0;
  display: flex;
  gap: 8px;
}

.action :deep(.van-button) {
  min-width: 60px;
  height: 30px;
  padding: 0 12px;
}

.action .mutual {
  background: #ff69b4 !important;
  color: #fff !important;
  border-color: #ff69b4 !important;
}

.action .follow-back {
  background: #32cd32 !important;
  color: #fff !important;
  border-color: #32cd32 !important;
}

.action .follow-new {
  background: #1989fa !important;
  color: #fff !important;
  border-color: #1989fa !important;
}
</style>
