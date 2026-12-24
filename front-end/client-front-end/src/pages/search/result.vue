<template>
  <div class="search-result-page">
    <!-- 搜索栏 -->
    <div class="search-bar">
      <van-icon name="arrow-left" @click="appBack()" />
      <van-search
        v-model="keyword"
        placeholder="搜索商品、品牌"
        shape="round"
        @search="onSearch"
        class="search-input"
      />
      <span class="search-btn" @click="onSearch">搜索</span>
    </div>

    <!-- 三个Tab -->
    <van-tabs v-model:active="activeTab" @change="onTabChange">
      <van-tab title="商品" />
      <van-tab title="攻略" />
      <van-tab title="用户" />
    </van-tabs>

    <!-- 商品列表 -->
    <div v-if="activeTab === 0" class="tab-content">
      <!-- 排序选择 -->
      <div class="sort-bar">
        <div
          v-for="item in sortOptions"
          :key="item.value"
          class="sort-item"
          :class="{ active: sort === item.value }"
          @click="onSortClick(item.value)"
        >
          {{ item.text }}
        </div>
        <div
          class="sort-item price-btn"
          :class="{ active: isPriceActive }"
          @click="onPriceClick"
        >
          价格
          <span class="arrows">
            <span class="arrow-up" :class="{ bold: sort === 3 }"></span>
            <span class="arrow-down" :class="{ bold: sort === 4 }"></span>
          </span>
        </div>
      </div>

      <van-list
        v-model:loading="loading"
        :finished="finished"
        :finished-text="productList.length ? '没有更多了' : ''"
        @load="onLoad"
      >
        <div class="product-grid">
          <div
            v-for="item in productList"
            :key="item.id"
            class="product-item"
            @click="goProduct(item.id)"
          >
            <img :src="item.cover || defaultCover" />
            <div class="product-name">{{ item.name }}</div>
            <div class="product-price">¥{{ formatPrice(item.price) }}</div>
          </div>
        </div>
      </van-list>
      <van-empty v-if="!loading && !productList.length" description="暂无商品" />
    </div>

    <!-- 攻略列表 -->
    <div v-if="activeTab === 1" class="tab-content strategy-list-content">
      <van-list
        v-model:loading="loading"
        :finished="finished"
        :finished-text="strategyList.length ? '没有更多了' : ''"
        @load="onLoad"
      >
        <div v-if="strategyList.length" class="strategy-grid">
          <div
            v-for="item in strategyList"
            :key="item.id"
            class="strategy-item-search"
            @click="goStrategy(item.id)"
          >
            <img :src="item.cover || defaultCover" />
            <div class="strategy-info">
              <div class="strategy-title">{{ item.title }}</div>
              <div class="strategy-meta">
                <img :src="item.memberAvatar || defaultAvatar" class="user-avatar" />
                <span class="user-name">{{ item.memberName }}</span>
                <span v-if="item.likeCount != null" class="like-count">
                  <van-icon name="good-job-o" />
                  {{ item.likeCount }}
                </span>
              </div>
            </div>
          </div>
        </div>
      </van-list>
      <van-empty v-if="!loading && !strategyList.length" description="暂无攻略" />
    </div>

    <!-- 用户列表 -->
    <div v-if="activeTab === 2" class="tab-content">
      <van-list
        v-model:loading="loading"
        :finished="finished"
        :finished-text="memberList.length ? '没有更多了' : ''"
        @load="onLoad"
      >
        <div
          v-for="item in memberList"
          :key="item.id"
          class="member-item"
          @click="goMember(item.id)"
        >
          <img :src="item.avatar || defaultAvatar" />
          <div class="member-info">
            <div class="member-name">{{ item.nickname || item.username }}</div>
            <div class="member-desc">{{ item.signature || '这个人很懒，什么都没写' }}</div>
          </div>
          <van-button size="small" round>关注</van-button>
        </div>
      </van-list>
      <van-empty v-if="!loading && !memberList.length" description="暂无用户" />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { esProductApi, esStrategyApi, esMemberApi, searchHistoryApi, memberApi } from '@/api'
import { appBack } from '@/utils/navigation'

const route = useRoute()
const router = useRouter()

const defaultCover = 'https://fastly.jsdelivr.net/npm/@vant/assets/cat.jpeg'
const defaultAvatar = 'https://fastly.jsdelivr.net/npm/@vant/assets/user-active.png'

const keyword = ref(route.query.keyword || '')
// 根据 type 参数设置默认 Tab: strategy=攻略(1), 其他默认商品(0)
const defaultTab = route.query.type === 'strategy' ? 1 : 0
const activeTab = ref(defaultTab)
const sort = ref(0) // 默认综合排序
// 排序选项: 0-按相关度 1-按新品 2-按销量
const sortOptions = [
  { text: '综合', value: 0 },
  { text: '最新', value: 1 },
  { text: '销量', value: 2 }
]

// 是否为价格排序
const isPriceActive = computed(() => sort.value === 3 || sort.value === 4)

const productList = ref([])
const strategyList = ref([])
const memberList = ref([])

const loading = ref(false)
const finished = ref(false)
const currentPage = ref(1)
const pageSize = 20

const formatPrice = (price) => {
  return Number(price).toFixed(2)
}

// 保存Tab和排序状态到localStorage
const saveState = () => {
  localStorage.setItem('searchActiveTab', activeTab.value)
  localStorage.setItem('searchSort', sort.value)
}

// 恢复Tab和排序状态
const restoreState = () => {
  const savedTab = localStorage.getItem('searchActiveTab')
  const savedSort = localStorage.getItem('searchSort')
  // 明确指定 type=strategy 时以路由为准，不被本地保存的 Tab 覆盖
  if (route.query.type === 'strategy') {
    activeTab.value = 1
  } else if (savedTab !== null) {
    activeTab.value = parseInt(savedTab)
  }
  if (savedSort !== null) {
    sort.value = parseInt(savedSort)
  }
}

// 监听状态变化，自动保存
watch([activeTab, sort], () => {
  saveState()
})

const onTabChange = () => {
  currentPage.value = 1
  finished.value = false
  productList.value = []
  strategyList.value = []
  memberList.value = []
  onLoad()
}

const onSortChange = () => {
  currentPage.value = 1
  finished.value = false
  productList.value = []
  onLoad()
}

const onSortClick = (value) => {
  if (sort.value === value) return
  sort.value = value
  onSortChange()
}

const onPriceClick = () => {
  // 在价格从高到低(4)和价格从低到高(3)之间切换
  sort.value = sort.value === 4 ? 3 : 4
  onSortChange()
}

const onLoad = async () => {
  if (loading.value || finished.value) return

  loading.value = true
  try {
    let data
    const params = {
      keyword: keyword.value,
      current: currentPage.value,
      size: pageSize
    }

    if (activeTab.value === 0) {
      // 商品搜索需要 sort 参数: 0-按相关度 1-按新品 2-按销量 3-价格从低到高 4-价格从高到低
      data = await esProductApi.integrativeSearch({ ...params, sort: sort.value })
      if (data?.records) {
        productList.value.push(...data.records)
        if (productList.value.length >= data.total) {
          finished.value = true
        } else {
          currentPage.value++
        }
      } else {
        finished.value = true
      }
    } else if (activeTab.value === 1) {
      // 异步记录搜索历史
      if (keyword.value) {
        searchHistoryApi.addSearchHistory(keyword.value).catch(() => {})
      }
      data = await esStrategyApi.search(params)
      // 后端返回的是数组，不是分页对象
      if (data && Array.isArray(data) && data.length > 0) {
        strategyList.value.push(...data)
        currentPage.value++
        if (data.length < pageSize) {
          finished.value = true
        }
      } else {
        finished.value = true
      }
    } else {
      // 异步记录搜索历史
      if (keyword.value) {
        searchHistoryApi.addSearchHistory(keyword.value).catch(() => {})
      }
      data = await esMemberApi.search({ ...params, sort: 0 })
      // 后端返回的是数组，不是分页对象
      if (data && Array.isArray(data) && data.length > 0) {
        memberList.value.push(...data)
        currentPage.value++
        if (data.length < pageSize) {
          finished.value = true
        }
      } else {
        finished.value = true
      }
    }
  } catch (error) {
    console.error('搜索失败', error)
    finished.value = true
  } finally {
    loading.value = false
  }
}

const onSearch = () => {
  currentPage.value = 1
  finished.value = false
  productList.value = []
  strategyList.value = []
  memberList.value = []
  onLoad()
}

const goProduct = (id) => {
  router.push(`/product/${id}`)
}

const goStrategy = (id) => {
  router.push(`/strategy/${id}`)
}

const goMember = async (id) => {
  try {
    const userInfo = await memberApi.getById(id)
    sessionStorage.setItem('userDetailInfo', JSON.stringify(userInfo))
  } catch (error) {
    console.error('获取用户信息失败', error)
  }
  router.push({ name: 'UserDetail', query: { userId: id } })
}

onMounted(() => {
  // 恢复之前的状态
  restoreState()
  if (keyword.value) {
    onLoad()
  }
})
</script>

<style scoped>
.search-result-page {
  min-height: 100vh;
  background: var(--bg);
}

.search-bar {
  position: sticky;
  top: 0;
  z-index: 100;
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 12px;
  background: #fff;
}

.search-input {
  flex: 1;
}

.tab-content {
  padding: 12px;
  min-height: calc(100vh - 100px);
}

.sort-bar {
  position: sticky;
  top: 0;
  z-index: 10;
  display: flex;
  align-items: center;
  background: #fff;
  padding: 8px 12px;
  margin: -12px -12px 12px -12px;
  gap: 8px;
}

.sort-item {
  flex: 1;
  text-align: center;
  padding: 6px 0;
  font-size: 14px;
  color: #666;
  cursor: pointer;
  transition: color 0.2s;
}

.sort-item.active {
  color: var(--brand);
  font-weight: 500;
}

.price-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 2px;
}

.arrows {
  display: inline-flex;
  flex-direction: column;
  gap: 2px;
  margin-left: 4px;
}

.arrow-up {
  width: 0;
  height: 0;
  border-left: 4px solid transparent;
  border-right: 4px solid transparent;
  border-bottom: 4px solid #999;
}

.arrow-down {
  width: 0;
  height: 0;
  border-left: 4px solid transparent;
  border-right: 4px solid transparent;
  border-top: 4px solid #999;
}

.arrow-up.bold,
.arrow-down.bold {
  border-bottom-color: var(--brand);
  border-top-color: var(--brand);
}

.product-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px;
}

.product-item {
  background: #fff;
  border-radius: 8px;
  overflow: hidden;
  cursor: pointer;
}

.product-item img {
  width: 100%;
  height: 180px;
  object-fit: cover;
}

.product-name {
  padding: 8px;
  font-size: 14px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.product-price {
  padding: 0 8px 8px;
  font-size: 16px;
  font-weight: bold;
  color: var(--brand);
}

.strategy-item {
  display: flex;
  gap: 12px;
  padding: 12px;
  background: #fff;
  border-radius: 8px;
  margin-bottom: 8px;
  cursor: pointer;
}

.strategy-item img {
  width: 80px;
  height: 80px;
  border-radius: 8px;
  object-fit: cover;
}

.strategy-info {
  flex: 1;
}

.strategy-title {
  font-size: 14px;
  font-weight: 500;
  margin-bottom: 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.strategy-meta {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #999;
}

/* 攻略搜索结果卡片样式 */
.strategy-list-content {
  padding: 12px;
}

.strategy-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
}

.strategy-item-search {
  background: var(--surface);
  border-radius: var(--radius-md);
  overflow: hidden;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  box-shadow: var(--shadow-card);
  transition: transform 0.2s ease;
}

.strategy-item-search:active {
  transform: scale(0.975);
}

.strategy-item-search > img {
  width: 100%;
  aspect-ratio: 3 / 4;
  object-fit: cover;
  display: block;
  background: #f1f2f6;
}

.strategy-item-search .strategy-info {
  padding: 10px 11px 11px;
}

.strategy-item-search .strategy-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-1);
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  min-height: 2.8em;
  margin-bottom: 6px;
}

.strategy-item-search .strategy-meta {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 11px;
  color: var(--ink-3);
}

.strategy-item-search .user-avatar {
  width: 18px;
  height: 18px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
}

.strategy-item-search .user-name {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--ink-2);
}

.strategy-item-search .like-count {
  display: flex;
  align-items: center;
  gap: 3px;
  flex-shrink: 0;
  margin-left: auto;
}

.member-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  background: #fff;
  border-radius: 8px;
  margin-bottom: 8px;
  cursor: pointer;
}

.member-item img {
  width: 50px;
  height: 50px;
  border-radius: 50%;
  object-fit: cover;
}

.member-info {
  flex: 1;
}

.member-name {
  font-size: 16px;
  font-weight: 500;
}

.member-desc {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
}

.search-bar { display: flex; align-items: center; gap: 8px; padding: 10px 14px; background: rgba(255,255,255,.9); backdrop-filter: saturate(180%) blur(18px); box-shadow: 0 4px 16px rgba(23,24,40,.04); }
.search-bar > .van-icon:first-child { width: 32px; height: 32px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; font-size: 18px; color: var(--ink-1); background: #f2f3f8; border-radius: 50%; }
.search-input { flex: 1; min-width: 0; padding: 0; background: transparent; }
.search-input :deep(.van-search__content) { background: #f2f3f8; border-radius: 20px; padding-left: 12px; }
.search-input :deep(.van-search__field) { padding: 0 10px 0 0; height: 36px; align-items: center; }
.search-input :deep(.van-field__left-icon) { margin-right: 6px; }
.search-btn { flex-shrink: 0; padding: 7px 14px; color: #fff; font-size: 13px; font-weight: 600; background: var(--brand-gradient); border-radius: 16px; cursor: pointer; box-shadow: 0 4px 12px rgba(255, 77, 79, .24); }
.tab-content { padding: 12px; }
.sort-bar { gap: 8px; padding: 0 0 12px; margin: 0 0 12px; background: transparent; }
.sort-item { padding: 8px 0; font-size: 13px; font-weight: 500; color: var(--ink-2); background: var(--surface); border-radius: 12px; box-shadow: 0 2px 8px rgba(23,24,40,.04); }
.sort-item.active { color: var(--brand); background: var(--brand-soft); font-weight: 700; }
.product-grid { gap: 10px; }
.product-item { border-radius: var(--radius-md); overflow: hidden; box-shadow: var(--shadow-card); }
.product-item img { width: 100%; aspect-ratio: 1; object-fit: cover; }
.product-name { padding: 10px 10px 0; font-weight: 600; color: var(--ink-1); }
.product-price { padding: 6px 10px 12px; font-size: 17px; font-weight: 800; color: var(--brand); font-family: var(--font-num); }
.member-item { border-radius: var(--radius-md); box-shadow: var(--shadow-card); }
.member-item { padding: 12px; }
.member-item img { width: 46px; height: 46px; }
.member-name { font-weight: 600; color: var(--ink-1); }

</style>
