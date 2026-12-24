<template>
  <router-view v-if="$route.meta.public" />
  <div v-else class="layout">
    <aside class="sidebar">
      <div class="brand">chabst-mall 后台</div>
      <div class="group">概览</div>
      <router-link to="/">数据概览</router-link>
      <div class="group">内容与用户</div>
      <router-link to="/members">会员管理</router-link>
      <router-link to="/strategies">攻略管理</router-link>
      <router-link to="/discussions">商品讨论</router-link>
      <div class="group">商品</div>
      <router-link to="/products">商品管理</router-link>
      <router-link to="/categories">分类管理</router-link>
      <router-link to="/brands">品牌管理</router-link>
      <router-link to="/subjects">专题管理</router-link>
      <router-link to="/attributes">属性管理</router-link>
      <router-link to="/skus">SKU库存</router-link>
      <div class="group">订单</div>
      <router-link to="/orders">订单管理</router-link>
      <router-link to="/order-returns">退货管理</router-link>
      <router-link to="/freight">运费模板</router-link>
      <router-link to="/origins">发货地址</router-link>
      <div class="group">营销</div>
      <router-link to="/coupons">优惠券</router-link>
      <router-link to="/flash">秒杀管理</router-link>
      <router-link to="/promotions">满减与阶梯价</router-link>
      <router-link to="/points">积分设置</router-link>
      <div class="group">系统</div>
      <router-link to="/admins">管理员</router-link>
      <router-link to="/tools">搜索与知识库</router-link>
    </aside>
    <div class="main">
      <header class="header">
        <span class="muted">当前管理员：{{ info.nickName || info.username || '-' }}</span>
        <button @click="openPwd">修改密码</button>
        <button @click="logout">退出登录</button>
      </header>
      <main class="content"><router-view /></main>
    </div>
  </div>

  <Modal v-model="pwdVisible" title="修改当前管理员密码">
    <div class="form-grid">
      <label>原密码</label><input v-model="pwd.oldPassword" type="password" />
      <label>新密码</label><input v-model="pwd.newPassword" type="password" placeholder="6-20位，含字母和数字" />
      <label></label><button class="primary" @click="changePwd">确认修改</button>
    </div>
  </Modal>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import Modal from '@/components/Modal.vue'
import { adminApi } from '@/api'
import { toast } from '@/utils/ui'

const router = useRouter()
const info = reactive(JSON.parse(localStorage.getItem('admin_info') || '{}'))
const pwdVisible = ref(false)
const pwd = reactive({ oldPassword: '', newPassword: '' })

function openPwd() {
  pwd.oldPassword = ''
  pwd.newPassword = ''
  pwdVisible.value = true
}

async function changePwd() {
  if (!pwd.oldPassword || !pwd.newPassword) return toast('请输入原密码和新密码', 'error')
  try {
    await adminApi.changePassword({ adminId: info.id, oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
    toast('密码修改成功')
    pwdVisible.value = false
  } catch (e) { /* 已提示 */ }
}

async function logout() {
  try { await adminApi.logout() } catch (e) { /* ignore */ }
  localStorage.removeItem('admin_token')
  localStorage.removeItem('admin_info')
  router.push('/login')
}
</script>
