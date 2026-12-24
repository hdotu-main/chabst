<template>
  <div>
    <h2>管理员</h2>
    <div class="card">
      <div class="bar">
        <input v-model="query.keyword" placeholder="用户名 / 昵称" />
        <select v-model="query.status"><option value="">全部状态</option><option :value="1">启用</option><option :value="0">禁用</option></select>
        <button class="primary" @click="load">搜索</button>
        <button @click="openAdd">新增管理员</button>
      </div>
      <table>
        <tr><th>ID</th><th>用户名</th><th>昵称</th><th>状态</th><th>创建时间</th><th>最后登录</th><th>操作</th></tr>
        <tr v-for="a in list" :key="a.id">
          <td>{{ a.id }}</td><td>{{ a.username }}</td><td>{{ a.nickName }}</td>
          <td>{{ a.status === 1 ? '启用' : '禁用' }}</td>
          <td>{{ fmt(a.createTime) }}</td><td>{{ fmt(a.lastLoginTime) }}</td>
          <td>
            <button class="small" @click="openEdit(a)">编辑</button>
            <button class="small" @click="resetPwd(a)">重置密码</button>
            <button class="small danger" @click="remove(a)">删除</button>
          </td>
        </tr>
      </table>
      <Pager :current="query.current" :has-more="list.length < query.size" :total="total" @change="(p) => { query.current = p; load() }" />
    </div>

    <Modal v-model="visible" :title="form.id ? '编辑管理员' : '新增管理员'">
      <div class="form-grid">
        <label>用户名</label><input v-model="form.username" :disabled="!!form.id" placeholder="4-20位字母数字下划线" />
        <label v-if="!form.id">密码</label><input v-if="!form.id" v-model="form.password" type="password" placeholder="6-20位，含字母和数字" />
        <label>昵称</label><input v-model="form.nickName" />
        <label>头像URL</label><input v-model="form.icon" />
        <label>状态</label><select v-model="form.status"><option :value="1">启用</option><option :value="0">禁用</option></select>
        <label></label><button class="primary" @click="save">保存</button>
      </div>
    </Modal>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import Modal from '@/components/Modal.vue'
import Pager from '@/components/Pager.vue'
import { adminApi } from '@/api'
import { clean, fmt } from '@/utils/form'
import { confirmDo, toast } from '@/utils/ui'

const query = reactive({ current: 1, size: 10, keyword: '', status: '' })
const list = ref([])
const total = ref(0)
const visible = ref(false)
const form = reactive({ id: null, username: '', password: '', nickName: '', icon: '', status: 1 })

async function load() {
  try {
    const data = await adminApi.page(clean(query))
    list.value = data.records || []
    total.value = data.total || 0
  } catch (e) { /* ignore */ }
}

function openAdd() {
  Object.assign(form, { id: null, username: '', password: '', nickName: '', icon: '', status: 1 })
  visible.value = true
}

function openEdit(a) {
  Object.assign(form, { id: a.id, username: a.username, password: '', nickName: a.nickName, icon: a.icon, status: a.status })
  visible.value = true
}

async function save() {
  try {
    if (form.id) await adminApi.update(clean({ id: form.id, nickName: form.nickName, icon: form.icon, status: form.status }))
    else await adminApi.add(clean(form))
    toast('保存成功')
    visible.value = false
    load()
  } catch (e) { /* ignore */ }
}

async function resetPwd(a) {
  const pwd = window.prompt(`为 ${a.username} 设置新密码（6-20位，含字母和数字）`)
  if (!pwd) return
  try { await adminApi.resetPassword(a.id, pwd); toast('密码已重置') } catch (e) { /* ignore */ }
}

async function remove(a) {
  if (!confirmDo(`确定删除管理员 ${a.username}？`)) return
  try { await adminApi.remove(a.id); toast('已删除'); load() } catch (e) { /* ignore */ }
}

onMounted(load)
</script>
