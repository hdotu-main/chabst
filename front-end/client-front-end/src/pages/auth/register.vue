<template>
  <div class="register-page">
    <NavBar title="注册" :left-arrow="true" @click-left="appBack()" />

    <div class="auth-hero">
      <h2>创建账号</h2>
      <p>加入 Chabst Mall，开启品质生活</p>
    </div>

    <div class="register-content">
      <van-form @submit="onRegister">
        <van-cell-group inset>
          <van-field
              v-model="form.username"
              name="username"
              label="用户名"
              placeholder="4-16位字母、数字或下划线"
              clearable
              :rules="[
              { required: true, message: '请输入用户名' },
              { pattern: /^[a-zA-Z0-9_]{4,16}$/, message: '用户名为4-16位字母、数字或下划线' }
            ]"
          />
          <van-field
              v-model="form.phone"
              name="phone"
              label="手机号"
              type="tel"
              placeholder="请输入手机号"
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
                  @click="onSendCode"
              >
                {{ countdown > 0 ? `${countdown}s` : '发送验证码' }}
              </van-button>
            </template>
          </van-field>
          <van-field
              v-model="form.password"
              name="password"
              label="密码"
              type="password"
              placeholder="8-16位，包含字母和数字"
              clearable
              :rules="[
              { required: true, message: '请设置密码' },
              { pattern: /^(?=.*[a-zA-Z])(?=.*\d).{8,16}$/, message: '密码为8-16位，必须包含字母和数字' }
            ]"
          />
          <van-field
              v-model="form.confirmPassword"
              name="confirmPassword"
              label="确认密码"
              type="password"
              placeholder="请再次输入密码"
              clearable
              :rules="[
              { required: true, message: '请再次输入密码' },
              { validator: validateConfirmPassword, message: '两次密码不一致' }
            ]"
          />
        </van-cell-group>

        <div class="agreement">
          <van-checkbox v-model="agreed">
            我已阅读并同意
            <a href="#">《用户协议》</a>
            和
            <a href="#">《隐私政策》</a>
          </van-checkbox>
        </div>

        <div class="form-actions">
          <van-button round block type="primary" native-type="submit" :loading="loading">
            注册
          </van-button>
        </div>
      </van-form>

      <div class="footer-link">
        已有账号？
        <router-link to="/auth/login">立即登录</router-link>
      </div>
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

const loading = ref(false)
const captchaLoading = ref(false)
const countdown = ref(0)
const agreed = ref(true)
const captchaImage = ref('')
const captchaSecret = ref('')

const form = reactive({
  username: '',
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

// 发送短信验证码
const onSendCode = async () => {
  if (!form.phone) {
    showToast('请输入手机号')
    return
  }
  if (!/^1[3-9]\d{9}$/.test(form.phone)) {
    showToast('手机号格式不正确')
    return
  }
  if (!form.captcha || form.captcha.length !== 4) {
    showToast('请输入正确的图形验证码')
    return
  }

  try {
    await userApi.getCode({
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
    refreshCaptcha() // 刷新图形验证码
  }
}

const onRegister = async () => {
  if (!agreed.value) {
    showToast('请先同意用户协议')
    return
  }

  loading.value = true
  try {
    await userApi.register({
      username: form.username,
      phone: form.phone,
      password: form.password,
      code: form.code
    })
    showToast({ type: 'success', message: '注册成功，请登录' })
    setTimeout(() => {
      router.replace('/auth/login')
    }, 1000)
  } catch (error) {
    console.error('注册失败', error)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  refreshCaptcha()
})
</script>

<style scoped>
.register-page {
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

.register-content {
  padding: 4px 0 8px;
}

.register-content :deep(.van-cell-group--inset) {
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

.agreement {
  padding: 4px 18px;
  margin: 10px 0 0;
  font-size: 13px;
}

.agreement :deep(.van-checkbox__label) {
  color: var(--ink-3);
}

.agreement a {
  color: var(--brand);
  font-weight: 500;
}

.form-actions {
  padding: 16px 16px 8px;
}

.form-actions :deep(.van-button) {
  height: 48px;
  font-size: 16px;
  border-radius: 24px;
}

.footer-link {
  text-align: center;
  padding: 16px 20px;
  color: var(--ink-3);
  font-size: 14px;
}

.footer-link a {
  color: var(--brand);
  font-weight: 600;
  margin-left: 2px;
}
</style>
