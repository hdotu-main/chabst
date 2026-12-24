<template>
  <div>
    <h2>数据概览</h2>
    <div class="card">
      <div class="bar">
        <button class="primary" :disabled="loading" @click="load">{{ loading ? '加载中...' : '刷新数据' }}</button>
        <span class="muted">预设测试数据已包含在数据库中，可直接在左侧各模块查看和操作。</span>
      </div>
      <div class="stats">
        <div class="stat"><div class="muted">会员总数</div><div class="num">{{ nums.members }}</div></div>
        <div class="stat"><div class="muted">攻略总数</div><div class="num">{{ nums.strategies }}</div></div>
        <div class="stat"><div class="muted">商品总数</div><div class="num">{{ nums.products }}</div></div>
        <div class="stat"><div class="muted">订单总数</div><div class="num">{{ nums.orders }}</div></div>
        <div class="stat"><div class="muted">优惠券总数</div><div class="num">{{ nums.coupons }}</div></div>
        <div class="stat"><div class="muted">运费模板</div><div class="num">{{ nums.freights }}</div></div>
        <div class="stat"><div class="muted">管理员</div><div class="num">{{ nums.admins }}</div></div>
      </div>
    </div>
    <div class="card">
      <h3>订单状态分布</h3>
      <table>
        <tr><th>待付款</th><th>待发货</th><th>已发货</th><th>已完成</th><th>已关闭</th><th>无效订单</th></tr>
        <tr><td>{{ orderStats.status0 ?? '-' }}</td><td>{{ orderStats.status1 ?? '-' }}</td><td>{{ orderStats.status2 ?? '-' }}</td><td>{{ orderStats.status3 ?? '-' }}</td><td>{{ orderStats.status4 ?? '-' }}</td><td>{{ orderStats.status5 ?? '-' }}</td></tr>
      </table>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { adminApi, couponApi, freightApi, memberApi, orderApi, productApi, strategyApi } from '@/api'

const loading = ref(false)
const nums = reactive({ members: '-', strategies: '-', products: '-', orders: '-', coupons: '-', freights: '-', admins: '-' })
const orderStats = reactive({})

async function safe(promise) {
  try { return await promise } catch (e) { return null }
}

async function load() {
  loading.value = true
  const [admins, members, strategies, products, orders, coupons, freights, stats] = await Promise.all([
    safe(adminApi.page({ current: 1, size: 1 })),
    safe(memberApi.listAll()),
    safe(strategyApi.page({ current: 1, size: 1 })),
    safe(productApi.page({ current: 1, size: 1 })),
    safe(orderApi.stats()),
    safe(couponApi.page({ current: 1, size: 1 })),
    safe(freightApi.page({ current: 1, size: 1 })),
    safe(orderApi.stats())
  ])
  nums.admins = admins?.total ?? '-'
  nums.members = Array.isArray(members) ? members.length : '-'
  nums.strategies = strategies?.total ?? '-'
  nums.products = products?.total ?? '-'
  nums.orders = orders?.total ?? '-'
  nums.coupons = coupons?.total ?? '-'
  nums.freights = freights?.total ?? '-'
  Object.assign(orderStats, stats || {})
  loading.value = false
}

onMounted(load)
</script>
