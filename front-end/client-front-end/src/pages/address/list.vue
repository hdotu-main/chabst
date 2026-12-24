<template>
  <div class="address-page">
    <NavBar title="收货地址" left-arrow @click-left="appBack()">
      <template #right>
        <span class="add-btn" @click="onAdd">新增</span>
      </template>
    </NavBar>

    <div v-if="loading" class="loading">
      <van-loading size="24px">加载中...</van-loading>
    </div>

    <div v-else-if="addressList.length === 0" class="empty">
      <van-empty description="暂无收货地址">
        <van-button type="primary" size="small" @click="onAdd">添加地址</van-button>
      </van-empty>
    </div>

    <div v-else class="address-list">
      <div
        v-for="item in addressList"
        :key="item.id"
        class="address-item"
        :class="{ default: item.defaultStatus === 1 }"
      >
        <div class="address-content" @click="onSelect(item)">
          <div class="address-header">
            <span class="name">{{ item.userName }}</span>
            <span class="phone">{{ item.phone }}</span>
            <van-tag v-if="item.defaultStatus === 1" type="danger" size="small">默认</van-tag>
          </div>
          <div class="address-text">
            {{ item.province }}{{ item.city }}{{ item.region }}{{ item.detailAddress }}
          </div>
        </div>
        <div class="address-actions">
          <div class="action-btn" @click="onSetDefault(item)">
            <van-radio :checked="item.defaultStatus === 1" />
            <span>默认地址</span>
          </div>
          <div class="action-btn" @click="onEdit(item)">
            <van-icon name="edit" size="18" />
            <span>编辑</span>
          </div>
          <div class="action-btn delete" @click="onDelete(item)">
            <van-icon name="delete-o" size="18" />
            <span>删除</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 地址编辑弹窗 -->
    <van-popup
      v-model:show="showEditPopup"
      position="bottom"
      round
      :style="{ maxHeight: '85vh' }"
    >
      <div class="edit-popup">
        <div class="edit-header">
          <span class="edit-title">{{ isEdit ? '编辑地址' : '新增地址' }}</span>
          <van-icon name="cross" @click="showEditPopup = false" />
        </div>

        <van-form @submit="onSubmit">
          <van-cell-group inset>
            <van-field
              v-model="formData.userName"
              label="收货人"
              placeholder="请输入收货人姓名"
              :rules="[{ required: true, message: '请输入收货人姓名' }]"
            />
            <van-field
              v-model="formData.phone"
              label="手机号"
              type="tel"
              placeholder="请输入手机号"
              :rules="[
                { required: true, message: '请输入手机号' },
                { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号' }
              ]"
            />
            <van-field
              v-model="areaText"
              is-link
              readonly
              label="所在地区"
              placeholder="请选择省/市/区"
              @click="showAreaPicker = true"
              :rules="[{ required: true, message: '请选择地区' }]"
            />
            <van-field
              v-model="formData.detailAddress"
              type="textarea"
              label="详细地址"
              placeholder="街道、楼牌号等"
              :rules="[{ required: true, message: '请输入详细地址' }]"
            />
            <van-field
              v-model="formData.postCode"
              label="邮政编码"
              type="tel"
              placeholder="请输入邮政编码（选填）"
            />
          </van-cell-group>

          <div class="default-switch">
            <van-cell center title="设为默认地址">
              <template #right-icon>
                <van-switch v-model="formData.defaultStatus" size="20" />
              </template>
            </van-cell>
          </div>

          <div class="edit-footer">
            <van-button round block type="primary" native-type="submit">
              保存
            </van-button>
          </div>
        </van-form>
      </div>
    </van-popup>

    <!-- 地区选择器 -->
    <van-popup v-model:show="showAreaPicker" position="bottom" round>
      <van-area
        v-model="areaValue"
        :area-list="areaList"
        @confirm="onAreaConfirm"
        @cancel="showAreaPicker = false"
      />
    </van-popup>

    <LoadingOverlay :show="!!actionLoading" :text="actionLoading" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showConfirmDialog } from 'vant'
import { userAddressApi } from '@/api'
import { useAuthStore } from '@/stores'
import NavBar from '@/components/common/NavBar.vue'
import LoadingOverlay from '@/components/common/LoadingOverlay.vue'
import { appBack } from '@/utils/navigation'

const router = useRouter()
const authStore = useAuthStore()

const loading = ref(false)
const actionLoading = ref('')
const addressList = ref([])
const showEditPopup = ref(false)
const isEdit = ref(false)
const showAreaPicker = ref(false)

// 表单数据
const formData = ref({
  id: null,
  userName: '',
  phone: '',
  province: '',
  city: '',
  region: '',
  detailAddress: '',
  postCode: '',
  defaultStatus: false
})

// 地区选择
const areaValue = ref(['110000', '110100', '110101'])
const areaList = ref({
  province_list: {
    '110000': '北京市',
    '120000': '天津市',
    '310000': '上海市',
    '440000': '广东省',
    '330000': '浙江省',
    '320000': '江苏省',
    '510000': '四川省',
    '420000': '湖北省',
    '410000': '河南省',
    '370000': '山东省',
    '500000': '重庆市'
  },
  city_list: {
    '110100': '北京市',
    '120100': '天津市',
    '310100': '上海市',
    '440100': '广州市',
    '440300': '深圳市',
    '330100': '杭州市',
    '320100': '南京市',
    '510100': '成都市',
    '420100': '武汉市',
    '410100': '郑州市',
    '370100': '济南市',
    '500100': '重庆市'
  },
  county_list: {
    '110101': '东城区',
    '110102': '西城区',
    '110105': '朝阳区',
    '110106': '丰台区',
    '110108': '海淀区',
    '440103': '荔湾区',
    '440104': '越秀区',
    '440105': '天河区',
    '440106': '白云区',
    '440305': '南山区',
    '440306': '宝安区',
    '440307': '龙岗区',
    '330102': '上城区',
    '330103': '下城区',
    '330106': '西湖区',
    '320102': '玄武区',
    '320104': '秦淮区',
    '320105': '建邺区',
    '510104': '锦江区',
    '510105': '青羊区',
    '510106': '金牛区',
    '420102': '江岸区',
    '420103': '江汉区',
    '420106': '武昌区',
    '410102': '中原区',
    '410103': '二七区',
    '410104': '管城回族区',
    '370102': '历下区',
    '370103': '市中区',
    '370104': '槐荫区',
    '500101': '万州区',
    '500102': '涪陵区',
    '500103': '渝中区'
  }
})

const areaText = computed(() => {
  if (formData.value.province && formData.value.city && formData.value.region) {
    return `${formData.value.province}/${formData.value.city}/${formData.value.region}`
  }
  return ''
})

// 获取地址列表
const fetchAddressList = async () => {
  loading.value = true
  try {
    const userId = authStore.userId || localStorage.getItem('userId')
    if (!userId) {
      showToast('获取用户信息失败，请重新登录')
      router.push('/auth/login')
      return
    }
    const data = await userAddressApi.listByUserId(userId)
    addressList.value = data || []
  } catch (error) {
    console.error('获取地址列表失败', error)
    showToast('获取地址列表失败')
  } finally {
    loading.value = false
  }
}

// 新增地址
const onAdd = () => {
  isEdit.value = false
  formData.value = {
    id: null,
    userName: '',
    phone: '',
    province: '',
    city: '',
    region: '',
    detailAddress: '',
    postCode: '',
    defaultStatus: false
  }
  areaValue.value = ['110000', '110100', '110101']
  showEditPopup.value = true
}

// 编辑地址
const onEdit = (item) => {
  isEdit.value = true
  formData.value = {
    id: item.id,
    userName: item.userName || '',
    phone: item.phone || '',
    province: item.province || '',
    city: item.city || '',
    region: item.region || '',
    detailAddress: item.detailAddress || '',
    postCode: item.postCode || '',
    defaultStatus: item.defaultStatus === 1
  }
  showEditPopup.value = true
}

// 设置默认地址
const onSetDefault = async (item) => {
  if (item.defaultStatus === 1 || actionLoading.value) return

  actionLoading.value = '正在设置默认地址...'
  try {
    await userAddressApi.update({
      id: item.id,
      userName: item.userName,
      phone: item.phone,
      province: item.province,
      city: item.city,
      region: item.region,
      detailAddress: item.detailAddress,
      postCode: item.postCode,
      defaultStatus: 1
    })
    showToast('已设为默认地址')
    await fetchAddressList()
  } catch (error) {
    console.error('设置失败', error)
    showToast('设置失败')
  } finally {
    actionLoading.value = ''
  }
}

// 删除地址
const onDelete = async (item) => {
  if (actionLoading.value) return
  try {
    await showConfirmDialog({
      title: '确认删除',
      message: '确定要删除这个地址吗？'
    })
  } catch {
    return
  }
  actionLoading.value = '正在删除地址...'
  try {
    await userAddressApi.delete(item.id)
    showToast('删除成功')
    await fetchAddressList()
  } catch (error) {
    console.error('删除地址失败', error)
  } finally {
    actionLoading.value = ''
  }
}

// 选择地址（用于订单确认页返回选中地址）
const onSelect = (item) => {
  // 从订单确认页跳转过来，选择后返回
  if (router.currentRoute.value.query.from === 'order') {
    appBack('/order/confirm')
  }
}

// 地区选择确认
const onAreaConfirm = ({ selectedValues, selectedOptions }) => {
  const province = areaList.value.province_list[selectedValues[0]]
  const city = areaList.value.city_list[selectedValues[1]]
  const region = areaList.value.county_list[selectedValues[2]]

  formData.value.province = province
  formData.value.city = city
  formData.value.region = region
  areaValue.value = selectedValues
  showAreaPicker.value = false
}

// 提交表单
const onSubmit = async () => {
  if (actionLoading.value) return
  actionLoading.value = '正在保存地址...'
  try {
    const data = {
      userName: formData.value.userName,
      phone: formData.value.phone,
      province: formData.value.province,
      city: formData.value.city,
      region: formData.value.region,
      detailAddress: formData.value.detailAddress,
      postCode: formData.value.postCode,
      defaultStatus: formData.value.defaultStatus ? 1 : 0
    }

    if (isEdit.value) {
      data.id = formData.value.id
      await userAddressApi.update(data)
      showToast('修改成功')
    } else {
      await userAddressApi.add(data)
      showToast('添加成功')
    }

    showEditPopup.value = false
    await fetchAddressList()
  } catch (error) {
    console.error('保存失败', error)
    showToast('保存失败')
  } finally {
    actionLoading.value = ''
  }
}

onMounted(() => {
  fetchAddressList()
})
</script>

<style scoped>
.address-page {
  min-height: 100vh;
  background: var(--bg);
}

.loading {
  display: flex;
  justify-content: center;
  padding: 40px;
}

.empty {
  padding: 60px 0;
}

.add-btn {
  font-size: 14px;
  color: var(--brand);
  cursor: pointer;
}

.address-list {
  padding: 12px;
}

.address-item {
  background: #fff;
  border-radius: 8px;
  margin-bottom: 12px;
  overflow: hidden;
}

.address-item.default {
  border: 1px solid var(--brand);
}

.address-content {
  padding: 16px;
  cursor: pointer;
}

.address-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 8px;
}

.name {
  font-size: 16px;
  font-weight: 500;
  color: #333;
}

.phone {
  font-size: 14px;
  color: #666;
}

.address-text {
  font-size: 14px;
  color: #666;
  line-height: 1.6;
}

.address-actions {
  display: flex;
  border-top: 1px solid var(--bg);
}

.action-btn {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  padding: 12px;
  font-size: 13px;
  color: #666;
  cursor: pointer;
  border-right: 1px solid var(--bg);
}

.action-btn:last-child {
  border-right: none;
}

.action-btn.delete {
  color: var(--brand);
}

/* 编辑弹窗 */
.edit-popup {
  padding: 16px;
  max-height: 85vh;
  overflow-y: auto;
}

.edit-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.edit-title {
  font-size: 16px;
  font-weight: 500;
}

.default-switch {
  margin: 16px 0;
}

.edit-footer {
  margin-top: 24px;
}

.address-item { border-radius: var(--radius-md); box-shadow: var(--shadow-card); border: 1px solid transparent; }
.address-item.default { border-color: rgba(255,77,79,.4); box-shadow: 0 6px 20px rgba(255,77,79,.12); }
.address-actions { border-top: 1px solid var(--line); }
.edit-popup { padding: 4px 0 20px; }
.edit-title { font-weight: 700; color: var(--ink-1); }
.default-switch { margin: 12px 14px; border-radius: var(--radius-md); overflow: hidden; box-shadow: var(--shadow-card); }
.edit-footer { padding: 16px 14px 0; }

</style>
