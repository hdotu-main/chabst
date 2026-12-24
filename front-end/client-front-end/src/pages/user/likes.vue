<template>
  <div class="likes-page">
    <NavBar :left-arrow="true" @click-left="appBack()" title="获赞" />

    <div class="content">
      <van-list
        v-model:loading="loading"
        :finished="finished"
        :finished-text="list.length ? '没有更多了' : ''"
        @load="loadList"
      >
        <div v-if="list.length > 0" class="message-list">
          <div
            v-for="(item, index) in list"
            :key="`${item.type}-${item.memberId}-${item.createTime}-${item.strategyId || ''}-${index}`"
            class="message-item"
            @click="goTarget(item)"
          >
            <img
              :src="item.memberAvatar || item.avatar || defaultAvatar"
              class="msg-avatar"
              @click.stop="goToUserDetail(item.memberId)"
            />
            <div class="msg-content">
              <div class="msg-header">
                <span class="msg-name" @click.stop="goToUserDetail(item.memberId)">
                  {{ item.memberName || item.nickname }}
                </span>
                <span class="msg-time">{{ formatTime(item.createTime) }}</span>
              </div>
              <div class="msg-text">
                {{ getContentPrefix(item) }}<span
                  v-if="getTargetContent(item)"
                  class="msg-target"
                  @click.stop="goTarget(item)"
                >{{ getTargetContent(item) }}</span>
              </div>
              <div v-if="item.strategyId" class="msg-preview" @click.stop="goTarget(item)">
                <img v-if="item.cover" :src="item.cover" class="preview-img" />
                <span v-if="item.title" class="preview-text">{{ item.title }}</span>
              </div>
            </div>
          </div>
        </div>
        <van-empty v-else-if="finished" description="还没有收到赞" />
      </van-list>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { messageApi, memberApi } from '@/api'
import NavBar from '@/components/common/NavBar.vue'
import { appBack } from '@/utils/navigation'

const router = useRouter()

const likeTypeMap = {
  1: '攻略',
  2: '攻略评论',
  3: '攻略回复',
  4: '讨论',
  5: '讨论回复'
}

const defaultAvatar = 'https://fastly.jsdelivr.net/npm/@vant/assets/user-active.png'

const list = ref([])
const loading = ref(false)
const finished = ref(false)
const lastTime = ref(null)

const getContentPrefix = (item) => {
  const memberName = item.memberName || item.nickname || '某人'
  switch (item.type) {
    case 1:
      return `${memberName}点赞了你的${likeTypeMap[1]}: `
    case 2:
      return `${memberName}点赞了你的${likeTypeMap[2]}: `
    case 3:
      return `${memberName}点赞了你的${likeTypeMap[3]}: `
    case 5:
      return `${memberName}点赞了你的${likeTypeMap[4]}: `
    default:
      return `${memberName}点赞了你的内容`
  }
}

const getTargetContent = (item) => item.target || ''

const formatTime = (time) => {
  if (!time) return ''
  const date = new Date(time)
  if (Number.isNaN(date.getTime())) return ''
  const now = new Date()
  const diff = now - date

  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
  if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`
  if (diff < 604800000) return `${Math.floor(diff / 86400000)}天前`

  return `${date.getMonth() + 1}-${date.getDate()}`
}

const loadList = async () => {
  try {
    const data = await messageApi.getMyLike(lastTime.value)
    if (Array.isArray(data) && data.length > 0) {
      const existing = new Set(
        list.value.map((item) => `${item.type}-${item.memberId}-${item.createTime}-${item.strategyId || ''}`)
      )
      const fresh = data.filter(
        (item) => !existing.has(`${item.type}-${item.memberId}-${item.createTime}-${item.strategyId || ''}`)
      )
      list.value.push(...fresh)
      lastTime.value = data[data.length - 1].createTime
      if (data.length < 10) {
        finished.value = true
      }
    } else {
      finished.value = true
    }
  } catch (error) {
    console.error('获取获赞列表失败', error)
    finished.value = true
  } finally {
    loading.value = false
  }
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
</script>

<style scoped>
.likes-page {
  min-height: 100vh;
  background: var(--bg);
  padding-bottom: 24px;
}

.content {
  padding: 12px;
}

.message-list {
  display: flex;
  flex-direction: column;
}

.message-item {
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

.message-item:active {
  transform: scale(0.985);
}

.msg-avatar {
  width: 46px;
  height: 46px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
  cursor: pointer;
  border: 2px solid #fff;
  box-shadow: 0 2px 8px rgba(23, 24, 40, 0.12);
}

.msg-content {
  flex: 1;
  min-width: 0;
}

.msg-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 5px;
}

.msg-name {
  font-size: 15px;
  font-weight: 700;
  color: var(--ink-1);
  cursor: pointer;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.msg-name:active {
  opacity: 0.7;
}

.msg-time {
  font-size: 11px;
  color: var(--ink-4);
  margin-left: auto;
  flex-shrink: 0;
}

.msg-text {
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
