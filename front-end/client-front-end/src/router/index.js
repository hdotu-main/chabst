/**
 * 路由配置
 */
import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores'

const routes = [
  // ========== 底部导航页面 ==========
  {
    path: '/',
    name: 'Buy',
    component: () => import('@/pages/buy/index.vue'),
    meta: { title: '购买', showTabBar: true, restoreScroll: true }
  },
  {
    path: '/explore',
    name: 'Explore',
    component: () => import('@/pages/explore/index.vue'),
    meta: { title: '探索', showTabBar: true, restoreScroll: true }
  },
  {
    path: '/message',
    name: 'Message',
    component: () => import('@/pages/message/index.vue'),
    meta: { title: '消息', showTabBar: true }
  },
  {
    path: '/user',
    name: 'User',
    component: () => import('@/pages/user/index.vue'),
    meta: { title: '我', showTabBar: true }
  },
  {
    path: '/user/detail',
    name: 'UserDetail',
    component: () => import('@/pages/user/detail.vue'),
    meta: { title: '个人资料', requireAuth: true }
  },
  {
    path: '/user/follow',
    name: 'FollowList',
    component: () => import('@/pages/user/follow.vue'),
    meta: { title: '我的关注', requireAuth: true }
  },
  {
    path: '/user/fans',
    name: 'FansList',
    component: () => import('@/pages/user/fans.vue'),
    meta: { title: '我的粉丝', requireAuth: true }
  },
  {
    path: '/user/strategies',
    name: 'MyStrategies',
    component: () => import('@/pages/user/strategies.vue'),
    meta: { title: '我的攻略', requireAuth: true }
  },
  {
    path: '/user/likes',
    name: 'MyLikes',
    component: () => import('@/pages/user/likes.vue'),
    meta: { title: '获赞', requireAuth: true }
  },

  // ========== 搜索相关 ==========
  {
    path: '/search',
    name: 'Search',
    component: () => import('@/pages/search/index.vue'),
    meta: { title: '搜索' }
  },
  {
    path: '/search/result',
    name: 'SearchResult',
    component: () => import('@/pages/search/result.vue'),
    meta: { title: '搜索结果' }
  },
  {
    path: '/search/scan',
    name: 'SearchScan',
    component: () => import('@/pages/search/scan.vue'),
    meta: { title: 'AI识货', restoreScroll: true }
  },

  // ========== 分类/品牌相关 ==========
  {
    path: '/category',
    name: 'Category',
    component: () => import('@/pages/category/index.vue'),
    meta: { title: '分类', showTabBar: true }
  },
  {
    path: '/category/:twoId',
    name: 'CategoryDetail',
    component: () => import('@/pages/category/detail.vue'),
    meta: { title: '分类详情', restoreScroll: true }
  },
  {
    path: '/brand/:id',
    name: 'BrandDetail',
    component: () => import('@/pages/brand/detail.vue'),
    meta: { title: '品牌详情', restoreScroll: true }
  },
  {
    path: '/subject/:id',
    name: 'SubjectDetail',
    component: () => import('@/pages/subject/detail.vue'),
    meta: { title: '专题详情' }
  },
  {
    path: '/flash-sale',
    name: 'FlashSale',
    component: () => import('@/pages/flash-sale/index.vue'),
    meta: { title: '秒杀活动' }
  },

  // ========== 商品相关 ==========
  {
    path: '/product/:id',
    name: 'ProductDetail',
    component: () => import('@/pages/product/detail.vue'),
    meta: { title: '商品详情' }
  },

  // ========== 攻略相关 ==========
  {
    path: '/strategy/create',
    name: 'StrategyCreate',
    component: () => import('@/pages/strategy/create.vue'),
    meta: { title: '发布攻略', requireAuth: true }
  },
  {
    path: '/strategy/list',
    name: 'StrategyList',
    component: () => import('@/pages/strategy/list.vue'),
    meta: { title: '商品开箱' }
  },
  {
    path: '/strategy/:id',
    name: 'StrategyDetail',
    component: () => import('@/pages/strategy/detail.vue'),
    meta: { title: '攻略详情' }
  },

  // ========== 需要登录的页面 ==========
  {
    path: '/cart',
    name: 'Cart',
    component: () => import('@/pages/cart/index.vue'),
    meta: { title: '购物车', requireAuth: true }
  },
  {
    path: '/order/confirm',
    name: 'OrderConfirm',
    component: () => import('@/pages/order/confirm.vue'),
    meta: { title: '确认订单', requireAuth: true }
  },
  {
    path: '/order/list',
    name: 'OrderList',
    component: () => import('@/pages/order/list.vue'),
    meta: { title: '我的订单', requireAuth: true }
  },
  {
    path: '/order/detail/:id',
    name: 'OrderDetail',
    component: () => import('@/pages/order/detail.vue'),
    meta: { title: '订单详情', requireAuth: true }
  },
  {
    path: '/order/return',
    name: 'ReturnApply',
    component: () => import('@/pages/order/return.vue'),
    meta: { title: '申请退货', requireAuth: true }
  },
  {
    path: '/order/return-list',
    name: 'ReturnList',
    component: () => import('@/pages/order/return-list.vue'),
    meta: { title: '退货退款', requireAuth: true }
  },
  {
    path: '/message/dialogue/:id',
    name: 'DialogueDetail',
    component: () => import('@/pages/message/dialogue.vue'),
    meta: { title: '对话详情', requireAuth: true }
  },
  {
    path: '/message/private-chat/:id',
    name: 'PrivateChat',
    component: () => import('@/pages/message/dialogue.vue'),
    meta: { title: '私聊', requireAuth: true }
  },
  {
    path: '/customer-service',
    name: 'CustomerService',
    component: () => import('@/pages/customer-service/index.vue'),
    meta: { title: '智能客服', requireAuth: true }
  },

  // ========== 地址管理 ==========
  {
    path: '/address/list',
    name: 'AddressList',
    component: () => import('@/pages/address/list.vue'),
    meta: { title: '收货地址', requireAuth: true }
  },

  // ========== 收藏 ==========
  {
    path: '/favorite',
    name: 'Favorite',
    component: () => import('@/pages/favorite/index.vue'),
    meta: { title: '我的收藏', requireAuth: true }
  },

  // ========== 优惠券 ==========
  {
    path: '/coupon/center',
    name: 'CouponCenter',
    component: () => import('@/pages/coupon/center.vue'),
    meta: { title: '领券中心', requireAuth: true }
  },
  {
    path: '/coupon',
    name: 'Coupon',
    component: () => import('@/pages/coupon/index.vue'),
    meta: { title: '优惠券', requireAuth: true }
  },

  // ========== 浏览历史 ==========
  {
    path: '/history',
    name: 'History',
    component: () => import('@/pages/history/index.vue'),
    meta: { title: '浏览历史', requireAuth: true }
  },

  // ========== 登录注册 ==========
  {
    path: '/auth/login',
    name: 'Login',
    component: () => import('@/pages/auth/login.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/auth/register',
    name: 'Register',
    component: () => import('@/pages/auth/register.vue'),
    meta: { title: '注册' }
  },
  {
    path: '/auth/forgot-password',
    name: 'ForgotPassword',
    component: () => import('@/pages/auth/forgot-password.vue'),
    meta: { title: '找回密码' }
  },

  // 404
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/pages/NotFound.vue'),
    meta: { title: '页面不存在' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, from, savedPosition) {
    // 购买、探索页面由页面自身保存/恢复滚动位置
    if (to.meta.restoreScroll) {
      return false
    }
    if (savedPosition) {
      return savedPosition
    }
    return { top: 0 }
  }
})

// 路由守卫
router.beforeEach((to, from, next) => {
  const authStore = useAuthStore()
  // 直接访问而不解构，保持响应性
  const isLogin = authStore.isLogin
  const hasToken = !!localStorage.getItem('token')

  // 设置页面标题
  document.title = to.meta.title ? `${to.meta.title} - Chabst Mall` : 'Chabst Mall'

  // 如果目标页是登录页，但已有 token，则跳转到首页
  if (to.name === 'Login' && hasToken) {
    next({ name: 'Buy' })
    return
  }

  // 检查是否需要登录
  if (to.meta.requireAuth && !isLogin && !hasToken) {
    next({
      name: 'Login',
      query: { redirect: to.fullPath }
    })
  } else {
    next()
  }
})

export default router
