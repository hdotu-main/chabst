/**
 * Axios请求封装
 */
import axios from 'axios'
import { showToast } from 'vant'
import { useAuthStore } from '@/stores/auth'

// 开发环境使用代理，生产环境使用完整URL
const isDev = import.meta.env.DEV
const baseURL = isDev ? '/gateway' : import.meta.env.VITE_API_BASE_URL

// 生产环境必须配置 API_BASE_URL
if (!isDev && !baseURL) {
  throw new Error('生产环境必须配置 VITE_API_BASE_URL 环境变量')
}

// 防止多个并发请求同时 401 时重复提示、重复跳转
let isRedirectingToLogin = false

// 创建axios实例
const request = axios.create({
  baseURL,
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json'
  }
})

// 请求拦截器
request.interceptors.request.use(
  config => {
    // 添加JWT Token - 同时检查 store 和 localStorage
    const authStore = useAuthStore()
    const token = authStore.token || localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  error => {
    return Promise.reject(error)
  }
)

// 响应拦截器
request.interceptors.response.use(
  response => {
    const res = response.data

    // 暂时注释掉 token 刷新逻辑，先解决登录问题
    // const newToken = response.headers['authorization'] || response.headers['Authorization']
    // if (newToken) {
    //   const authStore = useAuthStore()
    //   // 移除 Bearer 前缀（如果有的话）
    //   const tokenValue = newToken.startsWith('Bearer ') ? newToken.substring(7) : newToken
    //   authStore.token = tokenValue
    //   localStorage.setItem('token', tokenValue)
    // }

    // 后端返回格式: { code: "200", message: "", data: {} }
    if (res.code === '200' || res.code === 200) {
      return res.data
    }

    // 处理错误
    const message = res.message || '请求失败'
    showToast({
      message,
      type: 'fail'
    })
    // 标记错误已提示过，调用方无需重复弹窗（可通过 error.message 获取后端提示）
    const err = new Error(message)
    err.handled = true
    return Promise.reject(err)
  },
  error => {
    const { response, config } = error

    // 处理401未授权
    if (response?.status === 401) {
      // 如果配置了 skipAuthRedirect，则不跳转登录页面
      if (config?.skipAuthRedirect) {
        return Promise.reject(error)
      }
      // 若 WebSocket 已弹出“被顶下线”提示，避免重复弹窗与重复跳转
      if (window.__ssoKickedHandled) {
        return Promise.reject(error)
      }
      const authStore = useAuthStore()
      authStore.clearAuth()
      if (!window.location.pathname.startsWith('/auth/login') && !isRedirectingToLogin) {
        isRedirectingToLogin = true
        showToast({
          message: response?.data?.message || '登录状态已失效，请重新登录',
          type: 'fail'
        })
        window.location.href = '/auth/login'
      }
      return Promise.reject(error)
    }

    // 处理其他错误
    const message = response?.data?.message || error.message || '网络请求失败'
    if (!config?.silent) {
      showToast({
        message,
        type: 'fail'
      })
    }
    error.handled = true
    return Promise.reject(error)
  }
)

export default request
