<template>
  <van-overlay :show="show" :z-index="zIndex" class-name="action-loading-overlay">
    <div class="action-loading-box" @click.stop>
      <van-loading size="32px" color="#fff" />
      <span class="action-loading-text">{{ text }}</span>
    </div>
  </van-overlay>
</template>

<script setup>
defineProps({
  show: {
    type: Boolean,
    default: false
  },
  text: {
    type: String,
    default: '处理中...'
  },
  zIndex: {
    type: Number,
    default: 9999
  }
})
</script>

<style scoped>
.action-loading-box {
  position: fixed;
  left: 50%;
  top: 50%;
  transform: translate(-50%, -50%);
  min-width: 160px;
  max-width: 80vw;
  padding: 22px 26px;
  border-radius: 14px;
  background: rgba(0, 0, 0, 0.72);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  color: #fff;
  cursor: wait;
}

.action-loading-text {
  font-size: 14px;
  line-height: 1.4;
  text-align: center;
}
</style>
