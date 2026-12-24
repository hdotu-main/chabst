import axios from 'axios'
import router from '@/router'
import { toast } from './ui'

const baseURL = import.meta.env.DEV ? '/gateway' : (import.meta.env.VITE_API_BASE_URL || '')

const request = axios.create({ baseURL, timeout: 60000 })

request.interceptors.request.use((config) => {
  const token = localStorage.getItem('admin_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

request.interceptors.response.use(
  (response) => {
    const res = response.data
    if (res && (res.code === '200' || res.code === 200)) return res.data
    const message = res?.message || '请求失败'
    if (!response.config?.silent) toast(message, 'error')
    return Promise.reject(new Error(message))
  },
  (error) => {
    const status = error.response?.status
    const message = error.response?.data?.message || error.message || '网络请求失败'
    if (status === 401 || error.response?.data?.code === '401') {
      localStorage.removeItem('admin_token')
      localStorage.removeItem('admin_info')
      if (router.currentRoute.value.path !== '/login') router.push('/login')
    }
    if (!error.config?.silent) toast(message, 'error')
    return Promise.reject(new Error(message))
  }
)

export default request
