import { showDialog } from 'vant'

class WebSocketClient {
  constructor() {
    this.ws = null
    this.reconnectTimer = null
    this.heartbeatTimer = null
    this.reconnectCount = 0
    this.maxReconnectCount = 5
    // 被顶下线后不再自动重连
    this.kicked = false
    // 用于存储 appStore 的引用
    this.appStore = null
  }

  // 设置 appStore 引用（延迟注入，避免循环依赖）
  setAppStore(store) {
    this.appStore = store
  }

  connect() {
    const token = localStorage.getItem('token')
    if (!token) {
      console.warn('未登录，无法建立WebSocket连接')
      return
    }
    // 重新建立连接时（如重新登录）重置被顶下线标记
    this.kicked = false

    // 防止重复连接
    if (this.ws && (this.ws.readyState === WebSocket.CONNECTING || this.ws.readyState === WebSocket.OPEN)) {
      return
    }

    // WebSocket连接地址 - 从环境变量获取配置
    const isDev = import.meta.env.DEV
    let wsUrl

    if (isDev) {
      // 开发环境：使用环境变量或默认配置
      const wsHost = import.meta.env.VITE_WS_HOST || window.location.hostname
      const wsPort = import.meta.env.VITE_WS_PORT || '8081'
      wsUrl = `ws://${wsHost}:${wsPort}/crm/webSocket?token=${token}`
    } else {
      // 生产环境：必须配置完整的 WebSocket URL
      const wsBaseUrl = import.meta.env.VITE_WS_URL
      if (!wsBaseUrl) {
        console.error('[WebSocket] 生产环境必须配置 VITE_WS_URL 环境变量')
        return
      }
      wsUrl = `${wsBaseUrl}/crm/webSocket?token=${token}`
    }

    try {
      this.ws = new WebSocket(wsUrl)

      this.ws.onopen = () => {
        this.reconnectCount = 0
        this.startHeartbeat()
      }

      this.ws.onmessage = (event) => {
        this.handleMessage(event.data)
      }

      this.ws.onerror = (error) => {
        console.error('[WebSocket] 错误:', error)
      }

      this.ws.onclose = (event) => {
        this.stopHeartbeat()
        if (this.kicked) {
          this.ws = null
          return
        }
        this.reconnect()
      }
    } catch (error) {
      console.error('[WebSocket] 连接失败:', error)
      this.reconnect()
    }
  }

  // 触发全局消息刷新
  triggerGlobalRefresh(memberId) {

    // 触发 app store 的刷新方法
    if (this.appStore && this.appStore.triggerMessageRefresh) {
      this.appStore.triggerMessageRefresh(memberId)
    } else {
      console.warn('[WebSocket] appStore 或 triggerMessageRefresh 不存在')
    }

    // 触发自定义事件，让任何组件都能监听
    window.dispatchEvent(new CustomEvent('websocket-message', {
      detail: {
        timestamp: Date.now(),
        memberId: memberId
      }
    }))
  }

  handleMessage(data) {
    try {
      // 尝试解析为JSON
      let message
      try {
        message = JSON.parse(data)
      } catch (e) {
        // 如果解析失败，说明是纯文本聊天消息
        this.handleChatMessage(data)
        return
      }

      // 如果解析成功但没有type字段，也视为聊天消息
      if (!message.type) {
        this.handleChatMessage(data)
        return
      }

      // 处理系统消息
      if (message.type === 'system' && message.content === 'refresh') {
        // 刷新页面数据
        window.location.reload()
        return
      }

      // 处理不同类型的消息
      switch (message.type) {
        case 'chat':
          this.handleChatMessage(message.content, message.memberId)
          break
        case 'kicked':
          this.handleKicked(message)
          break
        default:
          console.warn('[WebSocket] 未知的消息类型:', message.type)
          break
      }
    } catch (error) {
      console.error('[WebSocket] 处理消息失败:', error)
    }
  }

  // 处理聊天消息
  handleChatMessage(content, memberId) {

    // 触发全局刷新（通知所有页面刷新数据）
    this.triggerGlobalRefresh(memberId)

    // 触发自定义事件，让聊天页面可以监听并实时更新
    window.dispatchEvent(new CustomEvent('new-chat-message', {
      detail: {
        content: content,
        memberId: memberId,
        createTime: new Date().toISOString()
      }
    }))
  }

  // 处理被顶下线通知
  handleKicked(message) {
    if (window.__ssoKickedHandled) return
    window.__ssoKickedHandled = true
    this.kicked = true
    this.stopHeartbeat()
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer)
      this.reconnectTimer = null
    }
    try {
      if (this.ws) this.ws.close()
    } catch (e) {
      // 忽略关闭异常
    }
    this.ws = null
    // 清理本地登录状态，并通知 authStore 同步清理
    localStorage.removeItem('token')
    localStorage.removeItem('userId')
    localStorage.removeItem('isLogin')
    window.dispatchEvent(new CustomEvent('sso-kicked'))

    const text = message?.content || '您的账号已在其他设备登录，当前设备已下线'
    showDialog({
      title: '下线提示',
      message: text,
      confirmButtonText: '重新登录',
      closeOnClickOverlay: false,
      closeOnPopstate: false
    }).then(() => {
      if (!window.location.pathname.startsWith('/auth/login')) {
        window.location.replace('/auth/login')
      }
    }).catch(() => {
      if (!window.location.pathname.startsWith('/auth/login')) {
        window.location.replace('/auth/login')
      }
    })
  }

  startHeartbeat() {
    this.heartbeatTimer = setInterval(() => {
      if (this.ws && this.ws.readyState === WebSocket.OPEN) {
        this.ws.send(JSON.stringify({ type: 'heartbeat' }))
      }
    }, 30000)
  }

  stopHeartbeat() {
    if (this.heartbeatTimer) {
      clearInterval(this.heartbeatTimer)
      this.heartbeatTimer = null
    }
  }

  reconnect() {
    // 被顶下线后不再重连
    if (this.kicked) {
      return
    }
    // 如果没有token（用户已退出登录），不进行重连
    const token = localStorage.getItem('token')
    if (!token) {
      return
    }

    // 已有重连任务时避免重复调度
    if (this.reconnectTimer) return

    this.reconnectCount++

    // 服务端重启等情况下需要持续重连，直到连接成功或退出登录
    this.reconnectTimer = setTimeout(() => {
      this.reconnectTimer = null
      this.connect()
    }, 5000)
  }

  close() {
    this.stopHeartbeat()
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer)
      this.reconnectTimer = null
    }
    if (this.ws) {
      const oldWs = this.ws
      this.ws = null
      oldWs.close()
    }
  }

  send(data) {
    if (this.ws && this.ws.readyState === WebSocket.OPEN) {
      this.ws.send(JSON.stringify(data))
    } else {
      console.warn('[WebSocket] 未连接')
    }
  }
}

export default new WebSocketClient()
