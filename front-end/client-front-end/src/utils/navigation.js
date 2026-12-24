/**
 * 页面返回与历史栈优化
 *
 * - 有应用内上一页时正常后退
 * - 直接从外部（如支付回跳、刷新、分享链接）进入时，回退到当前页面的逻辑父页面，
 *   避免 router.back() 返回到支付宝等外部站点或无响应
 */
import router from '@/router'

const FALLBACK_RULES = [
  [/^\/order\/detail\//, '/order/list'],
  [/^\/order\/return/, '/order/list'],
  [/^\/order\/list/, '/user'],
  [/^\/order\/confirm/, '/cart'],
  [/^\/address\//, '/user'],
  [/^\/user\/detail/, '/user'],
  [/^\/user\/follow/, '/user'],
  [/^\/user\/fans/, '/user'],
  [/^\/cart/, '/'],
  [/^\/product\//, '/'],
  [/^\/brand\//, '/'],
  [/^\/category/, '/'],
  [/^\/search/, '/'],
  [/^\/strategy\/create/, '/explore'],
  [/^\/strategy\//, '/explore'],
  [/^\/flash-sale/, '/'],
  [/^\/subject\//, '/'],
  [/^\/customer-service/, '/user'],
  [/^\/favorite/, '/user'],
  [/^\/coupon/, '/user'],
  [/^\/history/, '/user'],
  [/^\/message\//, '/message'],
  [/^\/auth\//, '/']
]

export function resolveFallback(path) {
  for (const [pattern, fallback] of FALLBACK_RULES) {
    if (pattern.test(path)) return fallback
  }
  return '/'
}

export function hasInAppHistory() {
  const state = window.history.state
  return !!(state && state.back)
}

/**
 * 智能返回：应用内有上一页则后退，否则跳转到逻辑父页面（使用 replace 避免再次叠栈）
 * @param {string} [fallback] 自定义兜底路径
 */
export function appBack(fallback) {
  const current = router.currentRoute.value
  const target = fallback || current.meta?.fallback || resolveFallback(current.path)
  if (hasInAppHistory()) {
    router.back()
  } else {
    router.replace(target)
  }
}
