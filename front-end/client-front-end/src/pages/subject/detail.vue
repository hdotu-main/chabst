<template>
  <div class="subject-page">
    <van-sticky>
      <NavBar :title="subject?.title || '专题详情'" :left-arrow="true" @click-left="appBack()" />
    </van-sticky>

    <!-- 专题信息 -->
    <div v-if="subject" class="subject-header">
      <img :src="subject.picture" :alt="subject.title" />
      <div class="subject-info">
        <div class="subject-title">{{ subject.title }}</div>
        <div v-if="subject.description" class="subject-desc">{{ subject.description }}</div>
        <div v-if="subject.productCount !== undefined" class="subject-count">
          共 {{ subject.productCount }} 件商品
        </div>
      </div>
    </div>

    <!-- 一级分类导航 -->
    <div class="category-nav">
      <div class="nav-scroll">
        <div
          class="nav-item"
          :class="{ active: activeCategoryId === null }"
          @click="onCategoryClick(null)"
        >
          全部
        </div>
        <div
          v-for="item in levelOneCategories"
          :key="item.id"
          class="nav-item"
          :class="{ active: activeCategoryId === item.id }"
          @click="onCategoryClick(item.id)"
        >
          {{ item.name }}
        </div>
      </div>
    </div>

    <!-- 商品列表 -->
    <div class="product-section">
      <div v-if="loading" class="loading">
        <van-loading size="24px">加载中...</van-loading>
      </div>
      <div v-else-if="productList.length === 0" class="empty">
        <van-empty description="暂无商品" />
      </div>
      <div v-else class="product-grid">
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
      <!-- 加载更多 -->
      <div v-if="!loading && !finished && productList.length > 0" class="load-more" @click="loadMore">
        加载更多
      </div>
      <div v-else-if="finished && productList.length > 0" class="load-more finished">
        没有更多了
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { showToast } from 'vant'
import { subjectApi, categoryApi } from '@/api'
import NavBar from '@/components/common/NavBar.vue'
import { appBack } from '@/utils/navigation'

const router = useRouter()
const route = useRoute()

const defaultCover = 'https://fastly.jsdelivr.net/npm/@vant/assets/cat.jpeg'

const subject = ref(null)
const levelOneCategories = ref([])
const productList = ref([])
const loading = ref(false)
const finished = ref(false)

const activeCategoryId = ref(null)
const currentPage = ref(1)
const pageSize = 20
const subjectId = ref(null)

const formatPrice = (price) => {
  return price.toFixed(2)
}

// 获取专题详情
const fetchSubjectDetail = async (id) => {
  try {
    const data = await subjectApi.getById(id)
    subject.value = data
    subjectId.value = id
  } catch (error) {
    console.error('获取专题详情失败', error)
    showToast('获取专题详情失败')
  }
}

// 获取一级分类
const fetchLevelOne = async () => {
  try {
    const data = await categoryApi.listLevelOne()
    levelOneCategories.value = data || []
  } catch (error) {
    console.error('获取一级分类失败', error)
  }
}

// 获取专题商品
const fetchSubjectProducts = async (isLoadMore = false) => {
  if (loading.value || finished.value) return

  loading.value = true
  try {
    const data = await subjectApi.getSubjectProductByCategoryId(
      currentPage.value,
      activeCategoryId.value,
      subjectId.value
    )

    if (data && data.length > 0) {
      if (isLoadMore) {
        productList.value.push(...data)
      } else {
        productList.value = data
      }

      if (data.length < pageSize) {
        finished.value = true
      } else {
        currentPage.value++
      }
    } else {
      if (!isLoadMore) {
        productList.value = []
      }
      finished.value = true
    }
  } catch (error) {
    console.error('获取专题商品失败', error)
    showToast('获取商品失败')
    finished.value = true
  } finally {
    loading.value = false
  }
}

// 点击分类
const onCategoryClick = (categoryId) => {
  activeCategoryId.value = categoryId
  currentPage.value = 1
  finished.value = false
  fetchSubjectProducts(false)
}

// 加载更多
const loadMore = () => {
  fetchSubjectProducts(true)
}

// 跳转商品详情
const goProduct = (id) => {
  router.push(`/product/${id}`)
}

onMounted(async () => {
  const id = route.params.id
  if (id) {
    await fetchSubjectDetail(id)
    await fetchLevelOne()
    fetchSubjectProducts(false)
  }
})
</script>

<style scoped>
.subject-page {
  min-height: 100vh;
  background: var(--bg);
  padding-bottom: 20px;
}

.subject-header {
  position: relative;
  width: 100%;
  height: 200px;
  overflow: hidden;
}

.subject-header img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.subject-info {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 16px;
  background: linear-gradient(transparent, rgba(0, 0, 0, 0.8));
  color: #fff;
}

.subject-title {
  font-size: 20px;
  font-weight: 600;
  margin-bottom: 6px;
}

.subject-desc {
  font-size: 14px;
  opacity: 0.9;
  margin-bottom: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.subject-count {
  font-size: 12px;
  opacity: 0.8;
}

/* 分类导航 */
.category-nav {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  background: #fff;
  border-bottom: 1px solid var(--bg);
}

.nav-scroll {
  display: flex;
  gap: 12px;
  flex: 1;
  overflow-x: auto;
  scrollbar-width: none;
}

.nav-scroll::-webkit-scrollbar {
  display: none;
}

.category-nav .nav-item {
  flex-shrink: 0;
  padding: 8px 16px;
  font-size: 14px;
  color: #666;
  background: var(--bg);
  border-radius: 20px;
  cursor: pointer;
  transition: all 0.2s;
}

.category-nav .nav-item.active {
  color: #fff;
  background: var(--brand);
  font-weight: 500;
}

/* 商品列表 */
.product-section {
  padding: 12px;
}

.loading {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 40px;
}

.empty {
  padding: 40px 0;
}

.product-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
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
  padding: 10px;
  font-size: 14px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.product-price {
  padding: 0 10px 10px;
  font-size: 16px;
  font-weight: bold;
  color: var(--brand);
}

.load-more {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 16px;
  color: #666;
  font-size: 14px;
  cursor: pointer;
}

.load-more.finished {
  color: #ccc;
  cursor: default;
}
</style>
