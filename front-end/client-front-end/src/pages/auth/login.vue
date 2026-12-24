<template>
  <div class="login-page">
    <NavBar title="登录" :left-arrow="true" @click-left="onBack" />

    <div class="login-content">
      <div class="logo">
        <div class="logo-mark">
          <van-icon name="shop" />
        </div>
        <h1>Chabst Mall</h1>
        <p>潮流购物社区 · 发现美好生活</p>
      </div>

      <div class="login-card">
        <van-form @submit="onLogin">
          <van-cell-group inset>
            <van-field
                v-model="form.username"
                name="username"
                left-icon="user-o"
                placeholder="请输入用户名/手机号"
                clearable
                :rules="[{ required: true, message: '请输入用户名/手机号' }]"
            />
            <van-field
                v-model="form.password"
                type="password"
                name="password"
                left-icon="lock"
                placeholder="请输入密码"
                clearable
                :rules="[{ required: true, message: '请输入密码' }]"
            />
            <van-field
                v-model="form.captcha"
                name="captcha"
                left-icon="shield-o"
                placeholder="请输入验证码"
                type="text"
                maxlength="4"
                clearable
                :rules="[{ required: true, message: '请输入验证码' }]"
            >
              <template #button>
                <div class="captcha-img" @click="refreshCaptcha" v-if="captchaImage">
                  <img :src="captchaImage" alt="验证码" />
                </div>
                <van-button size="small" @click="refreshCaptcha" v-else :loading="captchaLoading">
                  获取验证码
                </van-button>
              </template>
            </van-field>
          </van-cell-group>
          <div class="form-actions">
            <van-button round block type="primary" native-type="submit" :loading="loading">
              登录
            </van-button>
          </div>
        </van-form>
      </div>

      <div class="footer-links">
        <router-link to="/auth/register">注册账号</router-link>
        <span class="divider"></span>
        <router-link to="/auth/forgot-password">忘记密码？</router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { showToast } from 'vant'
import { userApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import NavBar from '@/components/common/NavBar.vue'
import { appBack } from '@/utils/navigation'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()

const loading = ref(false)
const captchaLoading = ref(false)
const captchaImage = ref('')
const captchaSecret = ref('')

const form = reactive({
  username: '',
  password: '',
  captcha: ''
})

const onBack = () => {
  const redirect = route.query.redirect
  if (redirect) {
    router.replace(redirect)
  } else {
    appBack('/')
  }
}

// 获取图形验证码
const refreshCaptcha = async () => {
  captchaLoading.value = true
  try {
    const data = await userApi.getCaptcha()
    captchaImage.value = data.image
    captchaSecret.value = data.secret
    form.captcha = ''
  } catch (error) {
    console.error('获取验证码失败', error)
    showToast('获取验证码失败，请重试')
  } finally {
    captchaLoading.value = false
  }
}

const onLogin = async () => {
  if (!form.captcha) {
    showToast('请输入验证码')
    return
  }

  loading.value = true
  try {
    // 使用 authStore.login() 方法，会自动保存 token 并获取用户信息
    await authStore.login({
      username: form.username,
      password: form.password,
      secret: captchaSecret.value,
      captcha: form.captcha
    })


    showToast({ type: 'success', message: '登录成功' })

    // 等待 Vue 响应式更新完成后再跳转
    await nextTick()

    const redirect = route.query.redirect || '/'

    await router.replace(redirect)
  } catch (error) {
    console.error('登录失败，错误:', error)
    // 后端业务错误已由 request 拦截器提示（error.message 即后端返回的 message），避免被通用提示覆盖
    if (!error?.handled) {
      showToast(error?.message || '登录失败，请检查用户名和密码')
    }
    refreshCaptcha() // 刷新验证码
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  refreshCaptcha()
})
</script>

<style scoped>
.login-page {
  position: relative;
  min-height: 100vh;
  background:
    radial-gradient(circle at 100% 0%, #ffe4dc 0%, transparent 42%),
    radial-gradient(circle at 0% 100%, #ffe8ef 0%, transparent 45%),
    #f7f8fc;
  overflow: hidden;
}

.login-content {
  padding: 8px 14px 32px;
}

.logo {
  text-align: center;
  padding: 36px 0 28px;
  color: var(--ink-1);
}

.logo-mark {
  width: 68px;
  height: 68px;
  margin: 0 auto 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 34px;
  color: #fff;
  background: var(--brand-gradient);
  border-radius: 22px;
  box-shadow: 0 12px 28px rgba(255, 77, 79, 0.32);
  transform: rotate(-6deg);
}

.logo h1 {
  font-size: 28px;
  font-weight: 800;
  letter-spacing: 0.5px;
  margin: 0 0 8px;
  background: linear-gradient(135deg, #ff7a45 0%, #ff3b5c 100%);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
}

.logo p {
  font-size: 13px;
  color: var(--ink-3);
  margin: 0;
  letter-spacing: 0.5px;
}

.login-card {
  margin-top: 4px;
}

.login-card :deep(.van-cell-group--inset) {
  margin: 0 0 8px !important;
  border-radius: 20px !important;
  box-shadow: 0 10px 30px rgba(23, 24, 40, 0.07);
}

.login-card :deep(.van-field) {
  padding: 16px;
}

.login-card :deep(.van-field__left-icon) {
  margin-right: 10px;
  font-size: 18px;
  color: var(--ink-3);
}

.form-actions {
  padding: 16px 2px 8px;
}

.form-actions :deep(.van-button) {
  height: 48px;
  font-size: 16px;
  border-radius: 24px;
}

.captcha-img {
  width: 84px;
  height: 34px;
  cursor: pointer;
  border-radius: 9px;
  overflow: hidden;
  border: 1px solid var(--line);
}

.captcha-img img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.footer-links {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 16px;
  padding: 22px 12px;
  color: var(--ink-3);
  font-size: 14px;
}

.footer-links a {
  color: var(--ink-2);
  font-weight: 500;
  transition: color 0.2s ease;
}

.footer-links a:active {
  color: var(--brand);
}

.footer-links .divider {
  width: 1px;
  height: 12px;
  background: #d9dce5;
}
</style>
