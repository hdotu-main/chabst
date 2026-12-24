<template>
  <div class="my-strategy-page" :class="{ 'manage-mode': managing }">
    <NavBar :left-arrow="true" @click-left="appBack()" :title="isViewingOthers ? 'TA的攻略' : '我的攻略'">
      <template #right>
        <span
          v-if="!isViewingOthers && list.length > 0"
          class="nav-action"
          @click="toggleManage"
        >
          {{ managing ? '完成' : '管理' }}
        </span>
      </template>
    </NavBar>

    <!-- 排序切换 -->
    <div class="sort-tabs">
      <div
        class="tab-item"
        :class="{ active: activeSort === 'time' }"
        @click="switchSort('time')"
      >
        按时间
      </div>
      <div
        class="tab-item"
        :class="{ active: activeSort === 'like' }"
        @click="switchSort('like')"
      >
        按点赞
      </div>
      <div class="order-toggle" @click="toggleOrder">
        <span>{{ activeOrder === 'desc' ? '倒序' : '正序' }}</span>
        <van-icon :name="activeOrder === 'desc' ? 'arrow-down' : 'arrow-up'" />
      </div>
    </div>

    <div v-if="loading && list.length === 0" class="loading">
      <van-loading size="24px">加载中...</van-loading>
    </div>

    <div v-else class="content">
      <van-list
        v-model:loading="loadingMore"
        :finished="finished"
        :finished-text="list.length ? '没有更多了' : ''"
        @load="onLoad"
      >
        <div v-if="list.length > 0" class="strategy-grid">
          <div
            v-for="item in list"
            :key="item.id"
            class="strategy-item"
            :class="{ selecting: managing, selected: isSelected(item.id) }"
            @click="onItemClick(item)"
          >
            <div class="strategy-cover">
              <img :src="item.cover || defaultCover" :alt="item.title" />
              <div v-if="managing" class="select-overlay">
                <span class="checkbox" :class="{ checked: isSelected(item.id) }">
                  <van-icon v-if="isSelected(item.id)" name="success" color="#fff" size="14" />
                </span>
              </div>
              <div
                v-else-if="!isViewingOthers"
                class="delete-btn"
                @click.stop="handleDeleteOne(item)"
              >
                <van-icon name="delete-o" size="16" />
              </div>
              <div class="strategy-like">
                <van-icon name="good-job-o" />
                <span>{{ formatCount(item.likeCount) }}</span>
              </div>
            </div>
            <div class="strategy-info">
              <h3 class="strategy-title">{{ item.title }}</h3>
              <div class="strategy-time">{{ formatTime(item.createTime) }}</div>
            </div>
          </div>
        </div>
        <van-empty v-else :description="isViewingOthers ? 'TA还没有发布攻略' : '还没有发布攻略'" />
      </van-list>
    </div>

    <!-- 批量管理底部栏 -->
    <div v-if="managing" class="manage-bar">
      <div class="select-all" @click="toggleSelectAll">
        <van-icon
          :name="allSelected ? 'checked' : 'circle'"
          :color="allSelected ? 'var(--brand)' : '#bbb'"
          size="22"
        />
        <span>全选</span>
      </div>
      <span class="selected-count">已选 {{ selectedIds.length }} 项</span>
      <van-button
        type="danger"
        size="small"
        round
        :disabled="selectedIds.length === 0 || deleting"
        :loading="deleting"
        loading-text="删除中..."
        @click="handleBatchDelete"
      >
        删除
      </van-button>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { showToast, showConfirmDialog } from 'vant'
import { strategyApi } from '@/api'
import NavBar from '@/components/common/NavBar.vue'
import { appBack } from '@/utils/navigation'

const router = useRouter()
const route = useRoute()

const isViewingOthers = computed(() => !!route.query.userId)
const targetUserId = computed(() => route.query.userId)

const defaultCover = 'https://fastly.jsdelivr.net/npm/@vant/assets/cat.jpeg'

const activeSort = ref('time') // time | like
const activeOrder = ref('desc') // desc | asc
const list = ref([])
const loading = ref(true)
const loadingMore = ref(false)
const finished = ref(false)

// 批量管理状态
const managing = ref(false)
const selectedIds = ref([])
const deleting = ref(false)

const isSelected = (id) => selectedIds.value.includes(id)

const allSelected = computed(() => {
  return list.value.length > 0 && list.value.every((item) => selectedIds.value.includes(item.id))
})

const lastCreateTime = ref(null)
const lastLikeCount = ref(null)
const lastId = ref(null)

let requestSeq = 0
let fetching = false

const formatCount = (count) => {
  if (!count) return 0
  if (count >= 10000) {
    return (count / 10000).toFixed(1) + 'w'
  }
  return count
}

const formatTime = (time) => {
  if (!time) return ''
  const date = new Date(time)
  if (Number.isNaN(date.getTime())) return ''
  const month = (date.getMonth() + 1).toString().padStart(2, '0')
  const day = date.getDate().toString().padStart(2, '0')
  return `${date.getFullYear()}-${month}-${day}`
}

const fetchList = async () => {
  if (fetching || finished.value) {
    loadingMore.value = false
    return
  }
  fetching = true
  loadingMore.value = true
  const seq = requestSeq
  try {
    const data = await strategyApi.rollPageMine({
      sortType: activeSort.value,
      order: activeOrder.value,
      lastCreateTime: activeSort.value === 'time' ? lastCreateTime.value : null,
      lastLikeCount: activeSort.value === 'like' ? lastLikeCount.value : null,
      lastId: lastId.value,
      memberId: isViewingOthers.value ? targetUserId.value : null
    })
    if (seq !== requestSeq) return
    if (Array.isArray(data) && data.length > 0) {
      const existing = new Set(list.value.map((item) => item.id))
      const fresh = data.filter((item) => !existing.has(item.id))
      list.value.push(...fresh)
      const last = data[data.length - 1]
      if (activeSort.value === 'time') {
        lastCreateTime.value = last.createTime
      } else {
        lastLikeCount.value = last.likeCount ?? 0
      }
      lastId.value = last.id
      if (data.length < 10) {
        finished.value = true
      }
    } else {
      finished.value = true
    }
  } catch (error) {
    console.error('获取我的攻略失败', error)
    if (seq === requestSeq) {
      finished.value = true
      showToast('获取攻略失败，请稍后重试')
    }
  } finally {
    if (seq === requestSeq) {
      loading.value = false
      loadingMore.value = false
      fetching = false
    }
  }
}

const onLoad = async () => {
  await fetchList()
}

const resetAndFetch = () => {
  requestSeq += 1
  fetching = false
  list.value = []
  selectedIds.value = []
  lastCreateTime.value = null
  lastLikeCount.value = null
  lastId.value = null
  finished.value = false
  loading.value = true
  loadingMore.value = false
  fetchList()
}

const switchSort = (sortType) => {
  if (activeSort.value === sortType) return
  activeSort.value = sortType
  resetAndFetch()
}

const toggleOrder = () => {
  activeOrder.value = activeOrder.value === 'desc' ? 'asc' : 'desc'
  resetAndFetch()
}

const goToDetail = (item) => {
  router.push({ name: 'StrategyDetail', params: { id: item.id } })
}

const toggleManage = () => {
  managing.value = !managing.value
  selectedIds.value = []
}

const toggleSelectAll = () => {
  if (allSelected.value) {
    selectedIds.value = []
  } else {
    selectedIds.value = list.value.map((item) => item.id)
  }
}

const toggleSelect = (id) => {
  const index = selectedIds.value.indexOf(id)
  if (index > -1) {
    selectedIds.value.splice(index, 1)
  } else {
    selectedIds.value.push(id)
  }
}

const onItemClick = (item) => {
  if (managing.value) {
    toggleSelect(item.id)
  } else {
    goToDetail(item)
  }
}

const removeLocalItems = (ids) => {
  const removedSet = new Set(ids)
  list.value = list.value.filter((item) => !removedSet.has(item.id))
  selectedIds.value = selectedIds.value.filter((id) => !removedSet.has(id))
  if (list.value.length === 0) {
    if (managing.value) {
      managing.value = false
    }
    resetAndFetch()
  }
}

const handleDeleteOne = async (item) => {
  if (deleting.value) return
  try {
    await showConfirmDialog({
      title: '确认删除？',
      message: `删除后无法恢复，确认要删除「${item.title || '这篇攻略'}」吗？`
    })
  } catch {
    return
  }
  deleting.value = true
  try {
    await strategyApi.removeById(item.id)
    removeLocalItems([item.id])
    showToast('删除成功')
  } catch (error) {
    console.error('删除攻略失败', error)
    showToast(error?.response?.data?.message || error?.message || '删除失败，请重试')
  } finally {
    deleting.value = false
  }
}

const handleBatchDelete = async () => {
  if (deleting.value || selectedIds.value.length === 0) return
  const ids = [...selectedIds.value]
  try {
    await showConfirmDialog({
      title: '确认删除？',
      message: `删除后无法恢复，确认要删除选中的 ${ids.length} 篇攻略吗？`
    })
  } catch {
    return
  }
  deleting.value = true
  try {
    await strategyApi.removeByIds(ids)
    removeLocalItems(ids)
    showToast('删除成功')
  } catch (error) {
    console.error('批量删除攻略失败', error)
    showToast(error?.response?.data?.message || error?.message || '删除失败，请重试')
  } finally {
    deleting.value = false
  }
}

onMounted(() => {
  fetchList()
})
</script>

<style scoped>
.my-strategy-page {
  min-height: 100vh;
  background: var(--bg);
  padding-bottom: 24px;
}

.sort-tabs {
  display: flex;
  background: #fff;
  border-bottom: 1px solid #eee;
}

.tab-item {
  flex: 1;
  text-align: center;
  padding: 14px 0;
  font-size: 15px;
  color: #666;
  position: relative;
  cursor: pointer;
}

.tab-item.active {
  color: var(--brand);
  font-weight: 500;
}

.tab-item.active::after {
  content: '';
  position: absolute;
  bottom: 0;
  left: 50%;
  transform: translateX(-50%);
  width: 30px;
  height: 3px;
  background: var(--brand);
  border-radius: 2px;
}

.order-toggle {
  display: flex;
  align-items: center;
  gap: 2px;
  padding: 0 14px;
  font-size: 13px;
  color: #666;
  cursor: pointer;
  white-space: nowrap;
}

.order-toggle:active {
  color: var(--brand);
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
  margin: 0 0 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  line-height: 1.4;
  min-height: 2.8em;
}

.strategy-time {
  font-size: 12px;
  color: var(--ink-3);
}

/* 顶部管理按钮 */
.nav-action {
  font-size: 14px;
  color: var(--brand);
  font-weight: 500;
  cursor: pointer;
}

/* 单条删除按钮 */
.delete-btn {
  position: absolute;
  top: 8px;
  right: 8px;
  width: 28px;
  height: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: rgba(23, 24, 28, 0.5);
  backdrop-filter: blur(8px);
  color: #fff;
  cursor: pointer;
}

.delete-btn:active {
  background: rgba(238, 10, 36, 0.85);
}

/* 批量管理选中态 */
.select-overlay {
  position: absolute;
  inset: 0;
  background: rgba(0, 0, 0, 0);
  pointer-events: none;
}

.checkbox {
  position: absolute;
  top: 8px;
  left: 8px;
  width: 22px;
  height: 22px;
  border-radius: 50%;
  border: 2px solid #fff;
  box-sizing: border-box;
  background: rgba(23, 24, 28, 0.35);
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.15s ease, border-color 0.15s ease;
}

.checkbox.checked {
  background: var(--brand);
  border-color: var(--brand);
}

.strategy-item.selecting .strategy-cover img {
  transition: transform 0.2s ease;
}

.strategy-item.selected {
  outline: 2px solid var(--brand);
  outline-offset: -2px;
}

.strategy-item.selected .strategy-cover::after {
  content: '';
  position: absolute;
  inset: 0;
  background: rgba(0, 0, 0, 0.08);
  pointer-events: none;
}

/* 底部批量操作栏 */
.manage-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 100;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 16px;
  padding-bottom: calc(10px + env(safe-area-inset-bottom));
  background: #fff;
  border-top: 1px solid #eee;
  box-shadow: 0 -2px 12px rgba(0, 0, 0, 0.06);
}

.select-all {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  color: var(--ink-1);
  cursor: pointer;
}

.selected-count {
  flex: 1;
  font-size: 13px;
  color: var(--ink-3);
}

.my-strategy-page.manage-mode {
  padding-bottom: 88px;
}
</style>
