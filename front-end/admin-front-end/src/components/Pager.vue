<template>
  <div class="pager">
    <button :disabled="current <= 1" @click="$emit('change', current - 1)">上一页</button>
    <span>第 {{ current }} 页</span>
    <button :disabled="hasMore" @click="$emit('change', current + 1)">下一页</button>
    <span v-if="total !== null" class="muted">共 {{ total }} 条</span>
  </div>
</template>

<script setup>
defineProps({ current: Number, hasMore: Boolean, total: { type: [Number, String], default: null } })
defineEmits(['change'])
</script>
