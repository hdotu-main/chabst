<template>
  <div class="forgot-password-page">
    <NavBar title="找回密码" :left-arrow="true" @click-left="appBack()" />

    <div class="auth-hero">
      <h2>找回密码</h2>
      <p>验证手机号后即可重置登录密码</p>
    </div>

    <div class="content">
      <div class="steps">
        <van-steps :active="step">
          <van-step>验证手机</van-step>
          <van-step>重置密码</van-step>
        </van-steps>
      </div>

      <!-- 第一步：验证手机号 -->
      <van-form v-if="step === 0" @submit="onVerifyPhone">
        <van-cell-group inset>
          <van-field
              v-model="form.phone"
              name="phone"
              label="手机号"
              type="tel"
              placeholder="请输入注册手机号"
              clearable
              :rules="[
              { required: true, message: '请输入手机号' },
              { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确' }
            ]"
          />
          <van-field
              v-model="form.captcha"
              name="captcha"
              label="图形验证"
              type="text"
              maxlength="4"
              placeholder="请输入图形验证码"
              clearable
              :rules="[{ required: true, message: '请输入图形验证码' }]"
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
            下一步
          </van-button>
        </div>
      </van-form>

      <!-- 第二步：重置密码 -->
      <van-form v-if="step === 1" @submit="onResetPassword">
        <div class="phone-display">
          <van-icon name="phone-o" />
          <span>{{ form.phone }}</span>
          <van-button type="primary" plain size="small" @click="goBack">修改</van-button>
        </div>

        <van-cell-group inset>
          <van-field
              v-model="form.code"
              name="code"
              label="短信验证码"
              type="digit"
              maxlength="6"
              placeholder="请输入短信验证码"
              clearable
              :rules="[{ required: true, message: '请输入短信验证码' }]"
          >
            <template #button>
              <van-button
                  size="small"
                  type="primary"
                  :disabled="countdown > 0"
                  @click="onResendCode"
              >
                {{ countdown > 0 ? `${countdown}s` : '重新发送' }}
              </van-button>
            </template>
          </van-field>
          <van-field
              v-model="form.password"
              name="password"
              label="新密码"
              type="password"
              placeholder="8-16位，包含字母和数字"
              clearable
              :rules="[
              { required: true, message: '请输入新密码' },
              { pattern: /^(?=.*[a-zA-Z])(?=.*\d).{8,16}$/, message: '密码为8-16位，必须包含字母和数字' }
            ]"
          />
          <van-field
              v-model="form.confirmPassword"
              name="confirmPassword"
              label="确认密码"
              type="password"
              placeholder="请再次输入新密码"
              clearable
              :rules="[
              { required: true, message: '请再次输入新密码' },
              { validator: validateConfirmPassword, message: '两次密码不一致' }
            ]"
          />
        </van-cell-group>

        <div class="form-actions">
          <van-button round block type="primary" native-type="submit" :loading="loading">
            重置密码
          </van-button>
        </div>
      </van-form>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import { userApi } from '@/api'
import NavBar from '@/components/common/NavBar.vue'
import { appBack } from '@/utils/navigation'

const router = useRouter()

const step = ref(0)
const loading = ref(false)
const captchaLoading = ref(false)
const countdown = ref(0)
const captchaImage = ref('')
const captchaSecret = ref('')

const form = reactive({
  phone: '',
  captcha: '',
  code: '',
  password: '',
  confirmPassword: ''
})

const validateConfirmPassword = (val) => {
  return val === form.password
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

// 验证手机号，发送短信验证码
const onVerifyPhone = async () => {
  if (!form.captcha || form.captcha.length !== 4) {
    showToast('请输入正确的图形验证码')
    return
  }

  loading.value = true
  try {
    await userApi.findPassword({
      phone: form.phone,
      secret: captchaSecret.value,
      captcha: form.captcha
    })
    step.value = 1
    countdown.value = 60
    const timer = setInterval(() => {
      countdown.value--
      if (countdown.value <= 0) {
        clearInterval(timer)
      }
    }, 1000)
    showToast({ type: 'success', message: '验证码已发送' })
  } catch (error) {
    console.error('验证失败', error)
    refreshCaptcha()
  } finally {
    loading.value = false
  }
}

// 重新发送短信验证码
const onResendCode = async () => {
  if (!form.captcha || form.captcha.length !== 4) {
    showToast('请输入正确的图形验证码')
    return
  }

  try {
    await userApi.findPassword({
      phone: form.phone,
      secret: captchaSecret.value,
      captcha: form.captcha
    })
    countdown.value = 60
    const timer = setInterval(() => {
      countdown.value--
      if (countdown.value <= 0) {
        clearInterval(timer)
      }
    }, 1000)
    showToast({ type: 'success', message: '验证码已发送' })
  } catch (error) {
    console.error('发送验证码失败', error)
    refreshCaptcha()
  }
}

// 重置密码
const onResetPassword = async () => {
  loading.value = true
  try {
    await userApi.resetPassword({
      phone: form.phone,
      password: form.password,
      code: form.code
    })
    showToast({ type: 'success', message: '密码重置成功，请登录' })
    setTimeout(() => {
      router.replace('/auth/login')
    }, 1000)
  } catch (error) {
    console.error('重置密码失败', error)
  } finally {
    loading.value = false
  }
}

const goBack = () => {
  step.value = 0
  form.code = ''
  form.password = ''
  form.confirmPassword = ''
}

onMounted(() => {
  refreshCaptcha()
})
</script>

<style scoped>
.forgot-password-page {
  min-height: 100vh;
  background:
    radial-gradient(circle at 100% 0%, #ffe4dc 0%, transparent 40%),
    radial-gradient(circle at 0% 100%, #ffe8ef 0%, transparent 45%),
    #f7f8fc;
  padding-bottom: 24px;
}

.auth-hero {
  padding: 22px 22px 6px;
}

.auth-hero h2 {
  margin: 0 0 6px;
  font-size: 24px;
  font-weight: 800;
  color: var(--ink-1);
  letter-spacing: 0.3px;
}

.auth-hero p {
  margin: 0;
  font-size: 13px;
  color: var(--ink-3);
}

.content {
  padding: 4px 0 8px;
}

.steps {
  margin: 12px 14px 4px;
  padding: 14px 6px 6px;
  background: var(--surface);
  border-radius: 20px;
  box-shadow: var(--shadow-card);
  overflow: hidden;
}

.steps :deep(.van-step--process .van-step__title) {
  color: var(--brand);
  font-weight: 700;
}

.steps :deep(.van-step__circle) {
  background: #d5d8e2;
}

.steps :deep(.van-step--process .van-step__circle) {
  background: var(--brand);
  box-shadow: 0 0 0 4px rgba(255, 77, 79, 0.12);
}

.steps :deep(.van-step__line) {
  background: #e4e6ee;
}

.content :deep(.van-cell-group--inset) {
  border-radius: 20px !important;
  box-shadow: 0 10px 30px rgba(23, 24, 40, 0.07);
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

.phone-display {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 16px;
  margin: 12px 14px;
  background: var(--surface);
  border-radius: 16px;
  box-shadow: var(--shadow-card);
  color: var(--ink-1);
  font-weight: 600;
}

.phone-display > .van-icon {
  font-size: 18px;
  color: var(--brand);
}

.phone-display span {
  flex: 1;
}

.form-actions {
  padding: 16px;
}

.form-actions :deep(.van-button) {
  height: 48px;
  font-size: 16px;
  border-radius: 24px;
}
</style>
