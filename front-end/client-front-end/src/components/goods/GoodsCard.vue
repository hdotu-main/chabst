<template>
  <div class="goods-card" @click="onClick">
    <div class="goods-cover">
      <img :src="cover || defaultCover" :alt="name" />
      <div v-if="tags && tags.length" class="goods-tags">
        <span v-for="(tag, index) in tags.slice(0, 2)" :key="index" class="tag">{{ tag }}</span>
      </div>
      <div v-if="showLike" class="like-btn" @click.stop="onLike">
        <van-icon :name="liked ? 'like' : 'like-o'" :color="liked ? '#ff4d4f' : '#8b90a0'" />
      </div>
    </div>
    <div class="goods-info">
      <div class="goods-name">{{ name }}</div>
      <div v-if="subTitle" class="goods-subtitle">{{ subTitle }}</div>
      <div class="goods-price-row">
        <span class="goods-price"><small>¥</small>{{ formatPrice(price) }}</span>
        <span v-if="originalPrice && originalPrice > price" class="goods-original">¥{{ formatPrice(originalPrice) }}</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  id: {
    type: Number,
    required: true
  },
  cover: {
    type: String,
    default: ''
  },
  name: {
    type: String,
    default: ''
  },
  subTitle: {
    type: String,
    default: ''
  },
  price: {
    type: Number,
    default: 0
  },
  originalPrice: {
    type: Number,
    default: 0
  },
  tags: {
    type: Array,
    default: () => []
  },
  showLike: {
    type: Boolean,
    default: false
  },
  liked: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['click', 'like'])

const defaultCover = computed(() => {
  return 'https://fastly.jsdelivr.net/npm/@vant/assets/cat.jpeg'
})

const formatPrice = (price) => {
  return Number(price).toFixed(2)
}

const onClick = () => {
  emit('click', props.id)
}

const onLike = () => {
  emit('like', props.id)
}
</script>

<style scoped>
.goods-card {
  background: var(--surface);
  border-radius: var(--radius-md);
  overflow: hidden;
  cursor: pointer;
  box-shadow: var(--shadow-card);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.goods-card:active {
  transform: scale(0.975);
  box-shadow: 0 2px 10px rgba(23, 24, 40, 0.06);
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

.goods-card:hover .goods-cover img {
  transform: scale(1.04);
}

.goods-tags {
  position: absolute;
  top: 10px;
  left: 10px;
  display: flex;
  gap: 4px;
}

.goods-tags .tag {
  padding: 2px 8px;
  background: linear-gradient(135deg, #ff7a45 0%, #ff3b5c 100%);
  color: #fff;
  font-size: 10px;
  font-weight: 600;
  border-radius: 8px;
  box-shadow: 0 2px 6px rgba(255, 59, 92, 0.25);
}

.like-btn {
  position: absolute;
  bottom: 10px;
  right: 10px;
  width: 30px;
  height: 30px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(8px);
  border-radius: 50%;
  box-shadow: 0 2px 8px rgba(23, 24, 40, 0.12);
}

.goods-info {
  padding: 10px 12px 12px;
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
  font-size: 12px;
  color: var(--ink-3);
  margin-top: 4px;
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
</style>
