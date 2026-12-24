import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/login', component: () => import('@/views/Login.vue'), meta: { public: true, title: '登录' } },
  { path: '/', component: () => import('@/views/Dashboard.vue'), meta: { title: '数据概览' } },
  { path: '/members', component: () => import('@/views/Members.vue'), meta: { title: '会员管理' } },
  { path: '/strategies', component: () => import('@/views/Strategies.vue'), meta: { title: '攻略管理' } },
  { path: '/products', component: () => import('@/views/Products.vue'), meta: { title: '商品管理' } },
  { path: '/categories', component: () => import('@/views/Categories.vue'), meta: { title: '分类管理' } },
  { path: '/brands', component: () => import('@/views/Brands.vue'), meta: { title: '品牌管理' } },
  { path: '/subjects', component: () => import('@/views/Subjects.vue'), meta: { title: '专题管理' } },
  { path: '/attributes', component: () => import('@/views/Attributes.vue'), meta: { title: '属性管理' } },
  { path: '/skus', component: () => import('@/views/Skus.vue'), meta: { title: 'SKU库存' } },
  { path: '/discussions', component: () => import('@/views/Discussions.vue'), meta: { title: '商品讨论' } },
  { path: '/orders', component: () => import('@/views/Orders.vue'), meta: { title: '订单管理' } },
  { path: '/order-returns', component: () => import('@/views/OrderReturns.vue'), meta: { title: '退货管理' } },
  { path: '/freight', component: () => import('@/views/Freight.vue'), meta: { title: '运费模板' } },
  { path: '/origins', component: () => import('@/views/Origins.vue'), meta: { title: '发货地址' } },
  { path: '/coupons', component: () => import('@/views/Coupons.vue'), meta: { title: '优惠券' } },
  { path: '/flash', component: () => import('@/views/Flash.vue'), meta: { title: '秒杀管理' } },
  { path: '/promotions', component: () => import('@/views/Promotions.vue'), meta: { title: '满减与阶梯价' } },
  { path: '/points', component: () => import('@/views/Points.vue'), meta: { title: '积分设置' } },
  { path: '/admins', component: () => import('@/views/Admins.vue'), meta: { title: '管理员' } },
  { path: '/tools', component: () => import('@/views/SearchTools.vue'), meta: { title: '搜索与知识库' } }
]

const router = createRouter({ history: createWebHistory(), routes })

router.beforeEach((to) => {
  document.title = (to.meta.title ? to.meta.title + ' - ' : '') + '后台管理'
  if (to.meta.public) return true
  if (!localStorage.getItem('admin_token')) return '/login'
  return true
})

export default router
