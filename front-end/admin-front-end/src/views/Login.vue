<template>
  <div class="login">
    <h2>后台管理系统登录</h2>
    <div class="row"><input v-model="form.username" placeholder="用户名" autocomplete="username" /></div>
    <div class="row"><input v-model="form.password" type="password" placeholder="密码" autocomplete="current-password" @keyup.enter="submit" /></div>
    <div class="row captcha">
      <input v-model="form.captcha" placeholder="4位验证码" maxlength="4" @keyup.enter="submit" />
      <img v-if="captcha.image" :src="captcha.image" title="点击刷新" @click="loadCaptcha" />
      <button @click="loadCaptcha">刷新</button>
    </div>
    <button class="primary" style="width: 100%" :disabled="loading" @click="submit">{{ loading ? '登录中...' : '登录' }}</button>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { adminApi } from '@/api'
import { toast } from '@/utils/ui'

const router = useRouter()
const form = reactive({ username: '', password: '', secret: '', captcha: '' })
const captcha = reactive({ secret: '', image: '' })
const loading = ref(false)

function normalizeImage(image) {
  if (!image) return ''
  return image.startsWith('data:') ? image : 'data:image/png;base64,' + image
}

async function loadCaptcha() {
  try {
    const data = await adminApi.captcha()
    captcha.secret = data.secret
    captcha.image = normalizeImage(data.image)
    form.secret = data.secret
    form.captcha = ''
  } catch (e) { /* request 已提示 */ }
}

async function submit() {
  if (!form.username || !form.password) return toast('请输入用户名和密码', 'error')
  if (!form.captcha) return toast('请输入验证码', 'error')
  loading.value = true
  try {
    const token = await adminApi.login({ ...form })
    localStorage.setItem('admin_token', token)
    const info = await adminApi.current()
    localStorage.setItem('admin_info', JSON.stringify(info || {}))
    toast('登录成功')
    router.push('/')
  } catch (e) {
    toast(e.message || '登录失败', 'error')
    loadCaptcha()
  } finally {
    loading.value = false
  }
}

onMounted(loadCaptcha)
</script>
