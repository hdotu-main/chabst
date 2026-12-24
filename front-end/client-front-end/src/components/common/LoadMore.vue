<template>
  <div class="load-more">
    <van-loading v-if="loading" size="16px">加载中...</van-loading>
    <div v-else-if="finished" class="finished">没有更多了</div>
    <div v-else-if="error" class="error" @click="onRetry">加载失败，点击重试</div>
  </div>
</template>

<script setup>
defineProps({
  loading: {
    type: Boolean,
    default: false
  },
  finished: {
    type: Boolean,
    default: false
  },
  error: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['retry'])

const onRetry = () => {
  emit('retry')
}
</script>

<style scoped>
.load-more {
  padding: 16px;
  text-align: center;
}

.finished {
  color: #999;
  font-size: 12px;
}

.error {
  color: var(--brand);
  font-size: 12px;
  cursor: pointer;
}
</style>
