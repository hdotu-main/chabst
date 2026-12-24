<template>
  <div class="search-page">
    <!-- 搜索栏 -->
    <div class="search-bar">
      <van-icon name="arrow-left" @click="appBack()" />
      <div class="search-input-wrapper">
        <van-search
          v-model="keyword"
          placeholder="搜索商品、品牌"
          shape="round"
          :focus="showFocus"
          @update:model-value="onInput"
          @search="onSearch"
        />
        <!-- 联想搜索下拉列表 -->
        <div v-if="showAssociation && associationList.length" class="association-list">
          <div
            v-for="(item, index) in associationList"
            :key="index"
            class="association-item"
            @click="onAssociationClick(item)"
          >
            <van-icon name="search" />
            <span v-html="highlightKeyword(item)"></span>
          </div>
        </div>
      </div>
      <span class="search-btn" @click="onSearch">搜索</span>
    </div>

    <div v-if="!showResult" class="search-content">
      <!-- 搜索历史 -->
      <div v-if="searchHistory.length" class="history-section">
        <div class="section-header">
          <span>搜索历史</span>
          <van-icon name="delete-o" @click="clearHistory" />
        </div>
        <div class="history-list">
          <van-tag
            v-for="(item, index) in searchHistory"
            :key="index"
            plain
            @click="onHistoryClick(item)"
          >
            {{ item }}
          </van-tag>
        </div>
      </div>

      <!-- 热门搜索 -->
      <div class="hot-section">
        <div class="section-header">
          <span>热门搜索</span>
        </div>
        <div class="hot-list">
          <div
            v-for="(item, index) in hotKeywords"
            :key="index"
            class="hot-item"
            @click="onHotClick(item)"
          >
            <span class="hot-index" :class="index < 3 ? 'top' : ''">{{ index + 1 }}</span>
            <span>{{ item }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import { searchHistoryApi, esProductApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import { appBack } from '@/utils/navigation'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const keyword = ref('')
const showResult = ref(false)
const showFocus = ref(true)
const showAssociation = ref(false)
const searchHistory = ref([])
const hotKeywords = ref([])
const associationList = ref([])

let associationTimer = null

// 获取搜索历史（仅在登录状态下调用）
const fetchSearchHistory = async () => {
  if (!authStore.isLogin) return

  try {
    const data = await searchHistoryApi.getSearchHistoryList()
    searchHistory.value = data || []
  } catch (error) {
    console.error('获取搜索历史失败', error)
  }
}

// 获取热门搜索
const fetchHotSearch = async () => {
  try {
    const data = await searchHistoryApi.getHotSearchList()
    hotKeywords.value = data || []
  } catch (error) {
    console.error('获取热门搜索失败', error)
  }
}

// 输入时联想搜索
const onInput = (val) => {
  showAssociation.value = !!val

  if (associationTimer) {
    clearTimeout(associationTimer)
  }

  if (!val) {
    associationList.value = []
    return
  }

  associationTimer = setTimeout(async () => {
    try {
      const data = await esProductApi.listAssociation(val)
      associationList.value = data || []
    } catch (error) {
      console.error('联想搜索失败', error)
    }
  }, 300)
}

// 高亮关键词
const highlightKeyword = (text) => {
  if (!keyword.value) return text
  const reg = new RegExp(`(${keyword.value})`, 'gi')
  return text.replace(reg, '<span class="highlight">$1</span>')
}

// 点击联想词
const onAssociationClick = (item) => {
  keyword.value = item
  onSearch()
}

// 搜索
const onSearch = async () => {
  if (!keyword.value.trim()) {
    showToast('请输入搜索关键词')
    return
  }

  // 添加搜索历史（仅在登录状态下）
  if (authStore.isLogin) {
    try {
      await searchHistoryApi.addSearchHistory(keyword.value)
    } catch (error) {
      console.error('添加搜索历史失败', error)
    }
  }

  // 跳转到搜索结果页，保留 type 参数（如果有）
  const query = { keyword: keyword.value }
  if (route.query.type) {
    query.type = route.query.type
  }
  router.push({
    name: 'SearchResult',
    query
  })
}

// 点击历史记录
const onHistoryClick = (item) => {
  keyword.value = item
  onSearch()
}

// 点击热门搜索
const onHotClick = (item) => {
  keyword.value = item
  onSearch()
}

// 清空历史
const clearHistory = async () => {
  try {
    await searchHistoryApi.clearSearchHistory()
    searchHistory.value = []
    showToast({ type: 'success', message: '已清空搜索历史' })
  } catch (error) {
    console.error('清空搜索历史失败', error)
  }
}

onMounted(() => {
  fetchSearchHistory()
  fetchHotSearch()
})
</script>

<style scoped>
.search-page {
  min-height: 100vh;
  background: var(--bg);
  padding-bottom: 24px;
}

.search-bar {
  position: sticky;
  top: 0;
  z-index: 100;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: saturate(180%) blur(18px);
  -webkit-backdrop-filter: saturate(180%) blur(18px);
  box-shadow: 0 4px 20px rgba(23, 24, 40, 0.04);
}

.search-bar > .van-icon {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 18px;
  color: var(--ink-1);
  background: #f2f3f8;
  border-radius: 50%;
  cursor: pointer;
}

.search-input-wrapper {
  flex: 1;
  position: relative;
  min-width: 0;
}

.search-input-wrapper :deep(.van-search) {
  padding: 0;
  background: transparent;
}

.search-input-wrapper :deep(.van-search__content) {
  background: #f2f3f8;
  border-radius: 20px;
  padding-left: 12px;
}

.search-input-wrapper :deep(.van-search__field) {
  padding: 0 10px 0 0;
  height: 36px;
  align-items: center;
}

.search-input-wrapper :deep(.van-field__control) {
  font-size: 14px;
}

.association-list {
  position: absolute;
  top: calc(100% + 6px);
  left: 0;
  right: 0;
  background: var(--surface);
  border-radius: 16px;
  box-shadow: 0 12px 32px rgba(23, 24, 40, 0.14);
  z-index: 10;
  max-height: 300px;
  overflow-y: auto;
  padding: 4px 0;
}

.association-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 16px;
  border-bottom: 1px solid var(--line);
  cursor: pointer;
  font-size: 14px;
  color: var(--ink-2);
}

.association-item:last-child {
  border-bottom: none;
}

.association-item:active {
  background: #f7f8fc;
}

.association-item :deep(.highlight) {
  color: var(--brand);
  font-weight: 600;
}

.search-btn {
  flex-shrink: 0;
  padding: 7px 14px;
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  background: var(--brand-gradient);
  border-radius: 16px;
  cursor: pointer;
  box-shadow: 0 4px 12px rgba(255, 77, 79, 0.24);
}

.search-content {
  padding: 14px;
}

.history-section,
.hot-section {
  background: var(--surface);
  border-radius: var(--radius-lg);
  padding: 16px;
  margin-bottom: 12px;
  box-shadow: var(--shadow-card);
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 14px;
  font-size: 15px;
  font-weight: 700;
  color: var(--ink-1);
}

.section-header .van-icon {
  font-size: 17px;
  color: var(--ink-4);
  cursor: pointer;
}

.history-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.history-list :deep(.van-tag) {
  padding: 6px 12px;
  font-size: 12px;
  color: var(--ink-2);
  background: #f4f5f9;
  border: none;
  border-radius: 14px;
}

.hot-list {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 14px 12px;
}

.hot-item {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  color: var(--ink-2);
  cursor: pointer;
}

.hot-item:active {
  opacity: 0.7;
}

.hot-index {
  width: 22px;
  height: 22px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  background: #f2f3f8;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 700;
  color: var(--ink-3);
  font-family: var(--font-num);
}

.hot-index.top {
  background: var(--brand-gradient);
  color: #fff;
  box-shadow: 0 3px 8px rgba(255, 77, 79, 0.24);
}
</style>
