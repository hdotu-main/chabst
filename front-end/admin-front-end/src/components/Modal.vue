<template>
  <div v-if="modelValue" class="modal-mask" @click.self="$emit('update:modelValue', false)">
    <div class="modal">
      <div class="bar" style="justify-content: space-between">
        <h3 style="margin: 0">{{ title }}</h3>
        <button class="small" @click="$emit('update:modelValue', false)">关闭</button>
      </div>
      <slot />
    </div>
  </div>
</template>

<script setup>
defineProps({ modelValue: Boolean, title: { type: String, default: '' } })
defineEmits(['update:modelValue'])
</script>
