<template>
  <van-empty :image="image" :description="description">
    <template v-if="$slots.image" #image>
      <slot name="image" />
    </template>
    <template v-if="$slots.default" #default>
      <slot />
    </template>
  </van-empty>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  description: {
    type: String,
    default: '暂无数据'
  },
  type: {
    type: String,
    default: 'default',
    validator: (val) => ['default', 'error', 'search', 'network', 'cart'].includes(val)
  }
})

// 使用 Vant 内置插画，避免外部图片地址失效导致裂图
const image = computed(() => {
  const imageMap = {
    default: 'default',
    error: 'error',
    search: 'search',
    network: 'network',
    cart: 'default'
  }
  return imageMap[props.type] || 'default'
})
</script>
