<template>
  <van-nav-bar
    :title="title"
    :left-text="leftText"
    :right-text="rightText"
    :left-arrow="leftArrow"
    :fixed="fixed"
    :placeholder="placeholder"
    :z-index="zIndex"
    @click-left="onClickLeft"
    @click-right="onClickRight"
  >
    <template #left>
      <slot name="left">
        <van-icon v-if="leftArrow" name="arrow-left" size="18" />
      </slot>
    </template>
    <template #title>
      <slot name="title">{{ title }}</slot>
    </template>
    <template #right>
      <slot name="right">
        <span v-if="rightText">{{ rightText }}</span>
      </slot>
    </template>
  </van-nav-bar>
</template>

<script setup>
defineProps({
  title: {
    type: String,
    default: ''
  },
  leftText: {
    type: String,
    default: ''
  },
  rightText: {
    type: String,
    default: ''
  },
  leftArrow: {
    type: Boolean,
    default: false
  },
  fixed: {
    type: Boolean,
    default: true
  },
  placeholder: {
    type: Boolean,
    default: true
  },
  zIndex: {
    type: Number,
    default: 999
  }
})

const emit = defineEmits(['clickLeft', 'clickRight'])

const onClickLeft = () => {
  emit('clickLeft')
}

const onClickRight = () => {
  emit('clickRight')
}
</script>
