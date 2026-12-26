/**
 * AI 相关 API
 */
const isDev = import.meta.env.DEV
// 去掉末尾斜杠，避免生产环境 baseURL 为 "/" 时拼出 "//api/..." 被浏览器当作协议相对 URL
const baseURL = (isDev ? '/gateway' : import.meta.env.VITE_API_BASE_URL || '').replace(/\/+$/, '')

const CUSTOMER_SERVICE_PATH = '/api/ai/ai-customer-service'

/**
 * 解析 SSE 流并逐段回调
 * Spring SseEmitter 输出格式: data:<token>\n\n
 * @param {ReadableStream} body - 响应流
 * @param {(token: string) => void} onToken - 收到 token 时回调
 * @param {AbortSignal} [signal] - 中止信号
 * @returns {Promise<string>} 完整回复内容
 */
async function consumeSseStream(body, onToken, signal) {
  const reader = body.getReader()
  const decoder = new TextDecoder('utf-8')
  let buffer = ''
  let fullContent = ''

  const processEvent = (rawEvent) => {
    if (!rawEvent) return
    const dataLines = []
    let eventType = 'message'
    for (const line of rawEvent.split('\n')) {
      if (line.startsWith('data:')) {
        dataLines.push(line.slice(5))
      } else if (line.startsWith('event:')) {
        eventType = line.slice(6).trim()
      }
    }
    if (dataLines.length === 0) return
    const data = dataLines.join('\n')
    if (eventType === 'error') {
      throw new Error(data || '客服服务异常')
    }
    if (data) {
      fullContent += data
      onToken(data, fullContent)
    }
  }

  try {
    while (true) {
      if (signal?.aborted) {
        const abortError = new Error('请求已取消')
        abortError.name = 'AbortError'
        throw abortError
      }
      const { value, done } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })
      buffer = buffer.replace(/\r\n/g, '\n')
      let index
      while ((index = buffer.indexOf('\n\n')) !== -1) {
        const rawEvent = buffer.slice(0, index)
        buffer = buffer.slice(index + 2)
        processEvent(rawEvent)
      }
    }
    buffer += decoder.decode()
    buffer = buffer.replace(/\r\n/g, '\n')
    if (buffer.trim()) {
      processEvent(buffer)
    }
  } finally {
    try {
      reader.releaseLock()
    } catch {
      // ignore
    }
  }

  return fullContent
}

/**
 * 解析错误响应消息
 */
async function parseErrorMessage(response) {
  const fallback = `请求失败（${response.status}）`
  try {
    const text = await response.text()
    if (!text) return fallback
    try {
      const data = JSON.parse(text)
      return data.message || data.msg || fallback
    } catch {
      return text.length > 200 ? fallback : text
    }
  } catch {
    return fallback
  }
}

export const aiCustomerServiceApi = {
  /**
   * AI 客服流式对话
   * @param {Object} options
   * @param {string} options.message - 用户消息
   * @param {string} [options.sessionId] - 会话ID，用于多轮记忆隔离
   * @param {(token: string, fullContent: string) => void} options.onToken - 流式回调
   * @param {AbortSignal} [options.signal] - 中止信号
   * @returns {Promise<string>} 完整回复内容
   */
  async chat({ message, sessionId, onToken, signal }) {
    const token = localStorage.getItem('token')
    const headers = {
      'Content-Type': 'application/json',
      Accept: 'text/event-stream'
    }
    if (token) {
      headers.Authorization = `Bearer ${token}`
    }

    const response = await fetch(`${baseURL}${CUSTOMER_SERVICE_PATH}/chat`, {
      method: 'POST',
      headers,
      body: JSON.stringify({ message, sessionId }),
      signal
    })

    if (!response.ok) {
      if (response.status === 401 || response.status === 403) {
        throw new Error('请先登录后再使用智能客服')
      }
      throw new Error(await parseErrorMessage(response))
    }

    const contentType = response.headers.get('content-type') || ''
    if (!contentType.includes('text/event-stream')) {
      // 后端异常时可能返回普通 JSON 响应
      const text = await response.text()
      let msg = '客服服务返回异常'
      try {
        const data = JSON.parse(text)
        msg = data.message || data.msg || msg
      } catch {
        // ignore
      }
      throw new Error(msg)
    }

    if (!response.body) {
      throw new Error('当前浏览器不支持流式响应')
    }

    return consumeSseStream(response.body, onToken || (() => {}), signal)
  }
}

export default {
  aiCustomerServiceApi
}
