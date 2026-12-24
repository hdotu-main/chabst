<template>
  <div class="home-page">
    <!-- 搜索栏 -->
    <div class="search-bar">
      <div class="search-input" @click="goSearch">
        <van-icon name="search" size="18" />
        <span>搜索商品、品牌</span>
      </div>
      <van-icon name="envelop-o" size="24" />
    </div>

    <!-- 分类导航 -->
    <div class="category-nav">
      <div
        v-for="item in categories"
        :key="item.id"
        class="category-item"
        @click="goCategory(item.id)"
      >
        <img :src="item.icon || defaultIcon" :alt="item.name" />
        <span>{{ item.name }}</span>
      </div>
    </div>

    <!-- Banner轮播 -->
    <van-swipe :autoplay="3000" indicator-color="#fff" class="banner">
      <van-swipe-item v-for="(item, index) in banners" :key="index">
        <img :src="item.image" />
      </van-swipe-item>
    </van-swipe>

    <!-- 快捷功能入口 -->
    <div class="quick-actions">
      <div class="action-item" @click="goFlashSale">
        <van-icon name="fire-o" color="#ff5000" size="24" />
        <span>限时秒杀</span>
      </div>
      <div class="action-item" @click="goNew">
        <van-icon name="new-o" color="#1989fa" size="24" />
        <span>新品首发</span>
      </div>
      <div class="action-item" @click="goBrand">
        <van-icon name="gem-o" color="#07c160" size="24" />
        <span>品牌专区</span>
      </div>
      <div class="action-item" @click="goSearchByImage">
        <van-icon name="photo-o" color="#ff976a" size="24" />
        <span>图片识物</span>
      </div>
    </div>

    <!-- 商品推荐 -->
    <div class="goods-section">
      <van-tabs v-model:active="activeTab" :line-width="40">
        <van-tab title="推荐" />
        <van-tab title="新品" />
        <van-tab title="热销" />
      </van-tabs>

      <GoodsList
        :list="productList"
        :loading="loading"
        :finished="finished"
        layout="grid"
        @click="onProductClick"
      />

      <div v-if="!productList.length && !loading" class="empty">
        <Empty description="暂无商品" />
      </div>
    </div>

    <!-- 底部导航 -->
    <TabBar />
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { productApi, categoryApi } from '@/api'
import { useAppStore } from '@/stores'
import TabBar from '@/components/common/TabBar.vue'
import GoodsList from '@/components/goods/GoodsList.vue'
import Empty from '@/components/common/Empty.vue'

const router = useRouter()
const appStore = useAppStore()

const categories = ref([])
const banners = ref([
  { image: 'https://fastly.jsdelivr.net/npm/@vant/assets/apple-1.jpeg' },
  { image: 'https://fastly.jsdelivr.net/npm/@vant/assets/apple-2.jpeg' }
])
const productList = ref([])
const loading = ref(false)
const finished = ref(false)
const activeTab = ref(0)
const currentPage = ref(1)
const pageSize = 10

const defaultIcon = 'https://fastly.jsdelivr.net/npm/@vant/assets/user-active.png'

// 获取分类
const fetchCategories = async () => {
  try {
    const data = await categoryApi.listLevelOne()
    categories.value = (data || []).slice(0, 5)
    appStore.setCategories(data || [])
  } catch (error) {
    console.error('获取分类失败', error)
  }
}

// 获取商品列表
const fetchProducts = async () => {
  if (loading.value || finished.value) return

  loading.value = true
  try {
    const data = await productApi.page({
      current: currentPage.value,
      size: pageSize,
      status: 1
    })

    if (data?.records) {
      if (currentPage.value === 1) {
        productList.value = data.records
      } else {
        productList.value.push(...data.records)
      }

      if (productList.value.length >= data.total) {
        finished.value = true
      } else {
        currentPage.value++
      }
    } else {
      finished.value = true
    }
  } catch (error) {
    console.error('获取商品失败', error)
    finished.value = true
  } finally {
    loading.value = false
  }
}

// 切换Tab
const onTabChange = () => {
  currentPage.value = 1
  finished.value = false
  productList.value = []
  fetchProducts()
}

// 跳转搜索
const goSearch = () => {
  router.push('/search')
}

// 跳转分类
const goCategory = (id) => {
  router.push({ name: 'Category', query: { categoryId: id } })
}

// 跳转秒杀
const goFlashSale = () => {
  router.push({ name: 'Category', query: { flash: 1 } })
}

// 跳转新品
const goNew = () => {
  router.push({ name: 'Category', query: { new: 1 } })
}

// 跳转品牌
const goBrand = () => {
  router.push({ name: 'Category', query: { type: 'brand' } })
}

// 图片识物
const goSearchByImage = () => {
  router.push({ name: 'Search', query: { type: 'image' } })
}

// 点击商品
const onProductClick = (item) => {
  router.push(`/product/${item.id}`)
}

// 滚动加载更多
const onScroll = () => {
  const { scrollTop, scrollHeight, clientHeight } = document.documentElement
  if (scrollTop + clientHeight >= scrollHeight - 100) {
    fetchProducts()
  }
}

onMounted(() => {
  fetchCategories()
  fetchProducts()
  window.addEventListener('scroll', onScroll)
})

onUnmounted(() => {
  window.removeEventListener('scroll', onScroll)
})
</script>

<style scoped>
.home-page {
  min-height: 100vh;
  background: var(--bg);
  padding-bottom: 50px;
}

.search-bar {
  position: sticky;
  top: 0;
  z-index: 100;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  background: #fff;
}

.search-input {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  background: var(--bg);
  border-radius: 20px;
  color: #999;
  font-size: 14px;
}

.category-nav {
  display: flex;
  gap: 16px;
  padding: 16px;
  background: #fff;
  overflow-x: auto;
}

.category-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  min-width: 60px;
  flex-shrink: 0;
}

.category-item img {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  object-fit: cover;
}

.category-item span {
  font-size: 12px;
  color: #666;
}

.banner {
  height: 160px;
  margin: 8px 16px;
  border-radius: 8px;
  overflow: hidden;
}

.banner img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.quick-actions {
  display: flex;
  justify-content: space-around;
  padding: 16px;
  background: #fff;
  margin: 8px 16px;
  border-radius: 8px;
}

.action-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
}

.action-item span {
  font-size: 12px;
  color: #666;
}

.goods-section {
  background: #fff;
  margin: 8px 0;
}

.empty {
  padding: 40px 0;
}
</style>
