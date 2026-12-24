<template>
  <div class="goods-list" :class="`layout-${layout}`">
    <div
      v-for="item in list"
      :key="item.id"
      class="goods-item"
      @click="onClick(item)"
    >
      <div class="goods-cover">
        <img :src="item.cover || defaultCover" :alt="item.name" />
        <span v-if="item.newStatus === 1" class="cover-badge">新品</span>
      </div>
      <div class="goods-info">
        <div class="goods-name">{{ item.name }}</div>
        <div v-if="item.subTitle" class="goods-subtitle">{{ item.subTitle }}</div>
        <div class="goods-price-row">
          <span class="goods-price"><small>¥</small>{{ formatPrice(item.price) }}</span>
          <span v-if="item.originalPrice && item.originalPrice > item.price" class="goods-original">
            ¥{{ formatPrice(item.originalPrice) }}
          </span>
        </div>
      </div>
    </div>

    <van-loading v-if="loading" class="loading">加载中...</van-loading>
    <div v-if="finished && list.length > 0" class="finished">· 已经到底啦 ·</div>
    <van-empty v-if="!list.length && !loading" description="暂无商品" />
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  list: {
    type: Array,
    default: () => []
  },
  layout: {
    type: String,
    default: 'grid', // grid | list | waterfall
    validator: (val) => ['grid', 'list', 'waterfall'].includes(val)
  },
  loading: {
    type: Boolean,
    default: false
  },
  finished: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['click'])

const defaultCover = computed(() => {
  return 'https://fastly.jsdelivr.net/npm/@vant/assets/cat.jpeg'
})

const formatPrice = (price) => {
  return Number(price).toFixed(2)
}

const onClick = (item) => {
  emit('click', item)
}
</script>

<style scoped>
.goods-list {
  padding: 10px 12px;
}

/* 网格布局 */
.goods-list.layout-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
}

/* 列表布局 */
.goods-list.layout-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.goods-list.layout-list .goods-item {
  display: flex;
}

.goods-list.layout-list .goods-cover {
  width: 110px;
  height: 110px;
  padding-top: 0;
  flex-shrink: 0;
}

.goods-list.layout-list .goods-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  min-width: 0;
}

/* 瀑布流布局 */
.goods-list.layout-waterfall {
  column-count: 2;
  column-gap: 10px;
}

.goods-list.layout-waterfall .goods-item {
  break-inside: avoid;
  margin-bottom: 10px;
}

.goods-item {
  background: var(--surface);
  border-radius: var(--radius-md);
  overflow: hidden;
  cursor: pointer;
  box-shadow: var(--shadow-card);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.goods-item:active {
  transform: scale(0.975);
}

.goods-cover {
  position: relative;
  width: 100%;
  padding-top: 100%;
  background: #f1f2f6;
  overflow: hidden;
}

.goods-cover img {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.4s ease;
}

.goods-item:hover .goods-cover img {
  transform: scale(1.04);
}

.cover-badge {
  position: absolute;
  top: 8px;
  left: 8px;
  padding: 2px 8px;
  background: linear-gradient(135deg, #ff7a45 0%, #ff3b5c 100%);
  color: #fff;
  font-size: 10px;
  font-weight: 600;
  border-radius: 8px;
}

.goods-info {
  padding: 10px 11px 12px;
}

.goods-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-1);
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  line-height: 1.4;
  min-height: 2.8em;
}

.goods-subtitle {
  margin-top: 4px;
  font-size: 12px;
  color: var(--ink-3);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.goods-price-row {
  display: flex;
  align-items: baseline;
  gap: 6px;
  margin-top: 8px;
}

.goods-price {
  font-size: 18px;
  font-weight: 800;
  color: var(--brand);
  font-family: var(--font-num);
  font-variant-numeric: tabular-nums;
  line-height: 1;
}

.goods-price small {
  font-size: 12px;
  font-weight: 600;
  margin-right: 1px;
}

.goods-original {
  font-size: 11px;
  color: var(--ink-4);
  text-decoration: line-through;
}

.loading,
.finished,
.goods-list > .van-empty {
  grid-column: 1 / -1;
  width: 100%;
  text-align: center;
  padding: 16px;
  color: var(--ink-4);
  font-size: 12px;
}

.goods-list > .van-empty .van-empty__description {
  white-space: nowrap;
}

.finished {
  padding: 20px 16px;
  letter-spacing: 1px;
}
</style>
