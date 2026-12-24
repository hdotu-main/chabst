/**
 * 认证状态管理
 */
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { userApi } from '@/api'
import { memberApi } from '@/api'
import wsClient from '@/utils/websocket'

export const useAuthStore = defineStore('auth', () => {
  // ========== 状态 ==========
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref(null)
  const isLogin = ref(!!localStorage.getItem('token'))

  // ========== 计算 ==========
  const userId = computed(() => userInfo.value?.id)

  // ========== 方法 ==========
  /**
   * 登录
   * @param {Object} loginData
   * @param {string} loginData.username - 用户名或手机号
   * @param {string} loginData.password - 密码
   * @param {string} loginData.code - 图形验证码
   * @param {string} loginData.key - 验证码密钥
   */
  async function login(loginData) {
    const tokenStr = await userApi.login(loginData)
    token.value = tokenStr
    isLogin.value = true
    // 持久化
    localStorage.setItem('token', tokenStr)
    localStorage.setItem('isLogin', 'true')
    // 获取用户信息
    await fetchUserInfo()
    // 登录后建立 WebSocket 连接，保证消息实时刷新
    wsClient.connect()
  }

  /**
   * 注册
   * @param {Object} registerData
   */
  async function register(registerData) {
    await userApi.register(registerData)
  }

  /**
   * 获取用户信息
   */
  async function fetchUserInfo() {
    if (!token.value) return
    try {
      // 使用 memberApi.getBasic() 获取当前登录用户信息
      const data = await memberApi.getBasic()
      if (data && data.id) {
        userInfo.value = data
        // 保存 userId 到 localStorage
        localStorage.setItem('userId', String(data.id))
      }
    } catch (error) {
      console.error('获取用户信息失败', error)
    }
  }

  /**
   * 仅清理本地登录状态
   */
  function clearAuth() {
    token.value = ''
    userInfo.value = null
    isLogin.value = false
    localStorage.removeItem('token')
    localStorage.removeItem('userId')
    localStorage.removeItem('isLogin')
    // 断开当前 WebSocket，避免退出/失效后的旧连接仍留在服务端会话表中
    wsClient.close()
  }

  /**
   * 登出（单点登录：通知服务端注销会话后再清理本地状态）
   */
  async function logout() {
    const currentToken = token.value || localStorage.getItem('token')
    if (currentToken) {
      try {
        await userApi.logout()
      } catch (error) {
        console.warn('服务端注销会话失败，仅清理本地登录状态', error)
      }
    }
    clearAuth()
  }

  /**
   * 从本地存储恢复状态
   */
  function restoreState() {
    const savedToken = localStorage.getItem('token')
    const savedIsLogin = localStorage.getItem('isLogin')
    const savedUserId = localStorage.getItem('userId')
    if (savedToken) {
      token.value = savedToken
    }
    if (savedIsLogin === 'true') {
      isLogin.value = true
    }
    if (savedUserId) {
      // 可以尝试获取用户信息
    }
  }

  /**
   * 保存用户ID
   */
  function saveUserId(id) {
    localStorage.setItem('userId', String(id))
  }

  return {
    token,
    userInfo,
    isLogin,
    userId,
    login,
    register,
    logout,
    clearAuth,
    fetchUserInfo,
    restoreState,
    saveUserId
  }
})
