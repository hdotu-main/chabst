/**
 * 应用入口
 */
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import Vant from 'vant'
import 'vant/lib/index.css'

import App from './App.vue'
import router from './router'
import websocket from './utils/websocket'
import { useAppStore } from './stores'
import './styles/index.scss'

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)
app.use(router)
app.use(Vant)

app.mount('#app')

// 图片加载失败时的统一占位图，避免页面出现浏览器裂图与 alt 文本撑乱布局
const imageFallback = 'data:image/svg+xml;charset=utf-8,' + encodeURIComponent(
  '<svg xmlns="http://www.w3.org/2000/svg" width="200" height="200" viewBox="0 0 200 200">' +
  '<rect width="200" height="200" fill="#f1f2f6"/>' +
  '<circle cx="72" cy="74" r="16" fill="#d5d8e2"/>' +
  '<path d="M28 150l40-42 28 28 22-20 54 34v12a8 8 0 0 1-8 8H36a8 8 0 0 1-8-8z" fill="#d5d8e2"/>' +
  '</svg>'
)

document.addEventListener('error', (event) => {
  const target = event.target
  if (target && target.tagName === 'IMG' && target.dataset.fallbackApplied !== '1') {
    target.dataset.fallbackApplied = '1'
    target.src = imageFallback
  }
}, true)

// 在 Pinia 安装后，将 appStore 注入到 websocket
const appStore = useAppStore()
websocket.setAppStore(appStore)
