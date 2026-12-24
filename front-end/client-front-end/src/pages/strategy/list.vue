<template>
  <div class="strategy-list-page">
    <NavBar :left-arrow="true" @click-left="appBack()" title="商品开箱" />

    <div v-if="loading" class="loading">
      <van-loading size="24px">加载中...</van-loading>
    </div>

    <div v-else-if="strategyList.length > 0" class="content">
      <van-list
        v-model:loading="loadingMore"
        :finished="finished"
        :finished-text="strategyList.length ? '没有更多了' : ''"
        @load="onLoad"
      >
        <div class="strategy-grid">
          <div
            v-for="strategy in strategyList"
            :key="strategy.id"
            class="strategy-item"
            @click="goToDetail(strategy)"
          >
            <div class="strategy-cover">
              <img :src="strategy.cover" :alt="strategy.title" />
              <div class="strategy-like">
                <van-icon name="good-job-o" />
                <span>{{ formatCount(strategy.likeCount) }}</span>
              </div>
            </div>
            <div class="strategy-info">
              <h3 class="strategy-title">{{ strategy.title }}</h3>
              <div class="strategy-author">
                <img :src="strategy.memberAvatar" class="author-avatar" @click.stop="goToUser(strategy.memberId)" />
                <span class="author-name" @click.stop="goToUser(strategy.memberId)">{{ strategy.memberName }}</span>
              </div>
            </div>
          </div>
        </div>
      </van-list>
    </div>

    <van-empty v-else description="暂无开箱攻略" />

    <TabBar />
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { strategyApi, memberApi } from '@/api'
import NavBar from '@/components/common/NavBar.vue'
import TabBar from '@/components/common/TabBar.vue'
import { appBack } from '@/utils/navigation'

const route = useRoute()
const router = useRouter()

const productId = computed(() => Number(route.query.productId))
const strategyList = ref([])
const loading = ref(true)
const loadingMore = ref(false)
const finished = ref(false)
const lastStrategyId = ref(null)

// 格式化数量显示
const formatCount = (count) => {
  if (!count) return 0
  if (count >= 10000) {
    return (count / 10000).toFixed(1) + 'w'
  }
  return count
}

// 加载更多
const onLoad = async () => {
  if (lastStrategyId.value === null && strategyList.value.length > 0) {
    return
  }
  await fetchStrategyList()
}

// 获取攻略列表
const fetchStrategyList = async () => {
  try {
    const data = await strategyApi.rollPageByProductId(productId.value, lastStrategyId.value)
    if (data && data.length > 0) {
      strategyList.value.push(...data)
      lastStrategyId.value = data[data.length - 1].id
      if (data.length < 10) {
        finished.value = true
      }
    } else {
      finished.value = true
    }
  } catch (error) {
    console.error('获取攻略列表失败', error)
    finished.value = true
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

// 跳转到攻略详情
const goToDetail = (strategy) => {
  router.push({
    name: 'StrategyDetail',
    params: { id: strategy.id }
  })
}

// 跳转到用户详情页
const goToUser = async (userId) => {
  if (!userId) return
  try {
    const userInfo = await memberApi.getById(userId)
    sessionStorage.setItem('userDetailInfo', JSON.stringify(userInfo))
  } catch (error) {
    console.error('获取用户信息失败', error)
  }
  router.push({ name: 'UserDetail', query: { userId } })
}

onMounted(() => {
  if (productId.value) {
    fetchStrategyList()
  } else {
    loading.value = false
  }
})
</script>

<style scoped>
.strategy-list-page {
  min-height: 100vh;
  background: var(--bg);
  padding-bottom: 78px;
}

.loading {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 48px;
}

.content {
  padding: 12px;
}

.strategy-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
}

.strategy-item {
  background: var(--surface);
  border-radius: var(--radius-md);
  overflow: hidden;
  cursor: pointer;
  box-shadow: var(--shadow-card);
  transition: transform 0.2s ease;
}

.strategy-item:active {
  transform: scale(0.975);
}

.strategy-cover {
  position: relative;
  aspect-ratio: 1;
  overflow: hidden;
  background: #f1f2f6;
}

.strategy-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.4s ease;
}

.strategy-item:hover .strategy-cover img {
  transform: scale(1.04);
}

.strategy-like {
  position: absolute;
  bottom: 8px;
  right: 8px;
  display: flex;
  align-items: center;
  gap: 3px;
  background: rgba(23, 24, 28, 0.5);
  backdrop-filter: blur(8px);
  color: #fff;
  padding: 4px 9px;
  border-radius: 12px;
  font-size: 11px;
  font-weight: 500;
}

.strategy-info {
  padding: 11px 12px 12px;
}

.strategy-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-1);
  margin: 0 0 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  line-height: 1.4;
  min-height: 2.8em;
}

.strategy-author {
  display: flex;
  align-items: center;
  gap: 6px;
}

.author-avatar {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  object-fit: cover;
  cursor: pointer;
}

.author-name {
  font-size: 12px;
  color: var(--ink-3);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 100px;
  cursor: pointer;
}

.author-name:active {
  opacity: 0.7;
}
</style>
