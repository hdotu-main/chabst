<template>
  <div class="user-detail-page">
    <!-- 导航栏 -->
    <van-nav-bar title="个人资料" left-arrow @click-left="goBack" />

    <!-- 顶部渐变背景 -->
    <div class="hero-bg"></div>

    <!-- 用户信息卡片 -->
    <div class="user-info-section">
      <!-- 头像和按钮 -->
      <div class="header-row">
        <div class="avatar-wrapper" @click="isEditing && !isViewingOthers && onAvatarClick()">
          <img :src="formData.avatar || defaultAvatar" alt="avatar" />
          <div v-if="isEditing && !isViewingOthers" class="avatar-edit">
            <van-icon name="photo-o" size="16" />
          </div>
          <input
            v-if="!isViewingOthers"
            ref="avatarInput"
            type="file"
            accept="image/*"
            style="display: none"
            @change="onAvatarChange"
          />
        </div>
        <!-- 右侧按钮 -->
        <div class="header-actions">
          <!-- 操作按钮 (查看他人资料时显示) -->
          <div v-if="isViewingOthers" class="action-buttons">
            <van-button icon="chat-o" size="small" plain @click="handleMessage">
              发消息
            </van-button>
            <van-button :type="followButtonType" size="small" :loading="followLoading" :class="{ 'mutual': isMutual, 'follow-back': isFollowBack, 'follow-new': !isFollowing && !isFan }" @click="toggleFollow">
              {{ followButtonText }}
            </van-button>
          </div>
          <!-- 编辑按钮 (自己资料页时显示) -->
          <div v-else-if="!isEditing" class="action-buttons">
            <van-button size="small" type="primary" plain icon="edit" @click="startEdit">
              编辑资料
            </van-button>
          </div>
          <div v-else class="action-badges">
            <span class="editing-tag"><van-icon name="edit" /> 编辑中</span>
          </div>
        </div>
      </div>
      <!-- 用户详情 -->
      <div class="user-info">
        <!-- 昵称和详细信息 -->
        <div class="nickname-row">
          <span class="nickname">{{ formData.nickname || '用户' }}</span>
          <span v-if="formData.username" class="username">@{{ formData.username }}</span>
        </div>
        <div class="detail-chips">
          <span class="detail-chip">
            <van-icon name="user-o" />{{ genderText || '未设置' }}
          </span>
          <span class="detail-chip">
            <van-icon name="birthday-cake-o" />{{ birthdayDisplayText || '未设置' }}
          </span>
          <span class="detail-chip">
            <van-icon name="bag-o" />{{ formData.job || '未设置' }}
          </span>
        </div>
        <!-- 用户统计（顺序与“我的”页面一致：关注、粉丝、攻略、获赞） -->
        <div class="user-stats">
          <div class="stat-item" @click="goToFollow">
            <span class="stat-value">{{ formData.followCount || 0 }}</span>
            <span class="stat-label">关注</span>
          </div>
          <div class="stat-item" @click="goToFans">
            <span class="stat-value">{{ formData.fanCount || 0 }}</span>
            <span class="stat-label">粉丝</span>
          </div>
          <div class="stat-item" @click="goToStrategies">
            <span class="stat-value">{{ formData.strategyCount || 0 }}</span>
            <span class="stat-label">攻略</span>
          </div>
          <div class="stat-item" @click="goToLikes">
            <span class="stat-value">{{ formData.likeCount || 0 }}</span>
            <span class="stat-label">获赞</span>
          </div>
        </div>
        <div class="detail-desc">
          <van-icon name="notes-o" class="desc-icon" />
          <span v-if="formData.description">{{ formData.description }}</span>
          <span v-else class="desc-placeholder">
            {{ isViewingOthers ? 'TA还没有填写个人简介' : '还没有填写个人简介' }}
          </span>
        </div>
      </div>
    </div>

    <!-- 表单 (只在编辑自己资料时显示) -->
    <van-form v-if="!isViewingOthers && isEditing" @submit="onSubmit" ref="formRef">
      <div class="form-box">
        <van-cell-group>
        <van-field
          v-if="!isViewingOthers"
          v-model="formData.username"
          name="username"
          label="用户名"
          placeholder="请输入用户名"
          readonly
        />

        <van-field
          v-model="formData.nickname"
          name="nickname"
          label="昵称"
          :placeholder="isViewingOthers ? '' : '请输入昵称'"
          :readonly="!isEditing"
          :rules="[{ required: true, message: '请输入昵称' }]"
        />

        <van-field
          v-if="!isViewingOthers"
          v-model="formData.phone"
          name="phone"
          label="手机号"
          placeholder="请输入手机号"
          readonly
        />

        <van-field
          v-model="formData.gender"
          name="gender"
          label="性别"
          readonly
          :is-link="isEditing && !isViewingOthers"
          :class="{ 'editable-field': isEditing && !isViewingOthers }"
          @click="isEditing && !isViewingOthers && (showGenderPicker = true)"
        >
          <template #input>
            {{ genderText }}
          </template>
        </van-field>

        <van-field
          name="birthday"
          label="生日"
          readonly
          :is-link="isEditing && !isViewingOthers"
          :class="{ 'editable-field': isEditing && !isViewingOthers }"
          @click="handleBirthdayClick"
        >
          <template #input>
            <input
              v-if="!isViewingOthers"
              ref="birthdayInput"
              type="date"
              v-model="formData.birthday"
              :disabled="!isEditing"
              style="position: absolute; opacity: 0; pointer-events: none; width: 0; height: 0"
            />
            {{ birthdayDisplayText || (isViewingOthers ? '' : '请选择生日') }}
          </template>
        </van-field>

        <van-field
          v-model="formData.job"
          name="job"
          label="职业"
          :placeholder="isViewingOthers ? '' : '请输入职业'"
          :readonly="!isEditing"
        />

        <van-field
          v-model="formData.description"
          name="description"
          label="个人简介"
          type="textarea"
          rows="2"
          :placeholder="isViewingOthers ? '' : '介绍一下自己吧'"
          maxlength="100"
          :show-word-limit="!isViewingOthers"
          :readonly="!isEditing"
        />
      </van-cell-group>
      </div>

      <!-- 编辑模式下的保存和取消按钮 -->
      <div v-if="isEditing" class="edit-actions">
        <van-button
          round
          type="primary"
          native-type="submit"
          :loading="submitting"
          :disabled="!hasChanges"
        >
          保存
        </van-button>
        <van-button
          round
          class="cancel-btn"
          @click="cancelEdit"
        >
          取消
        </van-button>
      </div>
    </van-form>

    <!-- 性别选择器 -->
    <van-popup v-model:show="showGenderPicker" position="bottom">
      <van-picker
        :columns="genderOptions"
        @confirm="onGenderConfirm"
        @cancel="showGenderPicker = false"
      />
    </van-popup>
  </div>
</template>

<script setup>
import { useRouter, useRoute } from 'vue-router'
import { showToast, showLoadingToast, closeToast, showConfirmDialog } from 'vant'
import { onMounted, ref, computed } from 'vue'
import { memberApi } from '@/api/user'
import { followApi, dialogueApi } from '@/api'
import { appBack } from '@/utils/navigation'
import { compressImage, validateUploadSize } from '@/utils/image'

const router = useRouter()
const route = useRoute()

// 是否为查看他人的资料
const isViewingOthers = computed(() => !!route.query.userId)
const targetUserId = computed(() => route.query.userId)

// 关注状态
const isFollowing = ref(false) // 我是否关注了对方
const isFan = ref(false) // 对方是否关注了我
const followLoading = ref(false)

// 关注按钮相关计算属性
const isMutual = computed(() => isFollowing.value && isFan.value) // 已互粉
const isFollowBack = computed(() => !isFollowing.value && isFan.value) // 需要回关

const followButtonText = computed(() => {
  if (isMutual.value) return '已互粉'
  if (isFollowing.value) return '已关注'
  if (isFollowBack.value) return '回关'
  return '关注'
})

const followButtonType = computed(() => {
  // 已关注或已互粉时使用默认样式
  return isFollowing.value ? 'default' : 'primary'
})

// 用户攻略列表已移除，统一跳转到攻略列表页查看
const defaultAvatar = 'https://fastly.jsdelivr.net/npm/@vant/assets/user-active.png'

const formData = ref({
  id: null,
  avatar: '',
  username: '',
  nickname: '',
  phone: '',
  gender: 0,
  birthday: '',
  job: '',
  description: '',
  likeCount: 0,
  strategyCount: 0,
  followCount: 0,
  fanCount: 0
})

// 原始数据用于比较和恢复
const originalFormData = ref({
  id: null,
  avatar: '',
  username: '',
  nickname: '',
  phone: '',
  gender: 0,
  birthday: '',
  job: '',
  description: ''
})

const isEditing = ref(false)
const submitting = ref(false)
const showGenderPicker = ref(false)
const avatarInput = ref(null)
const birthdayInput = ref(null)

const genderOptions = [
  { text: '保密', value: 0 },
  { text: '男', value: 1 },
  { text: '女', value: 2 }
]

const genderText = computed(() => {
  const option = genderOptions.find(item => item.value === formData.value.gender)
  return option?.text || '保密'
})

// 生日显示文本（年月日格式）
const birthdayDisplayText = computed(() => {
  if (!formData.value.birthday) return ''
  const parts = formData.value.birthday.split('-')
  if (parts.length === 3) {
    const [year, month, day] = parts
    return `${year}年${month}月${day}日`
  }
  return formData.value.birthday
})

// 检测数据是否发生变化
const hasChanges = computed(() => {
  const current = formData.value
  const original = originalFormData.value

  return (
    current.avatar !== original.avatar ||
    current.nickname !== original.nickname ||
    current.gender !== original.gender ||
    current.birthday !== original.birthday ||
    current.job !== original.job ||
    current.description !== original.description
  )
})

// 获取用户详细信息
const fetchUserDetail = async () => {
  try {
    let res

    if (isViewingOthers.value) {
      // 查看他人资料时始终拉取最新完整数据，失败时才回退到缓存
      try {
        res = await memberApi.getById(targetUserId.value)
      } catch (e) {
        const cachedData = sessionStorage.getItem('userDetailInfo')
        if (cachedData) {
          res = JSON.parse(cachedData)
        } else {
          throw e
        }
      }
      if (res) {
        sessionStorage.setItem('userDetailInfo', JSON.stringify(res))
      }
    } else {
      // 查看自己的资料
      res = await memberApi.getDetail()
    }

    if (res) {
      const newData = {
        id: res.id,
        avatar: res.avatar || '',
        username: res.username || '',
        nickname: res.nickname || '',
        phone: res.phone || '',
        gender: res.gender ?? 0,
        birthday: res.birthday || '',
        job: res.job || '',
        description: res.description || '',
        likeCount: res.likeCount || 0,
        strategyCount: res.strategyCount || 0,
        followCount: res.followCount || 0,
        fanCount: res.fanCount || 0
      }
      formData.value = { ...newData }
      originalFormData.value = { ...newData }
      // 设置关注状态
      isFollowing.value = res.followStatus || false
      isFan.value = res.fanStatus || false
    }
  } catch (error) {
    console.error('获取用户详情失败:', error)
    showToast('获取用户详情失败')
  }
}

// 关注/取消关注
const toggleFollow = async () => {
  if (!targetUserId.value) return

  try {
    followLoading.value = true
    await followApi.follow(targetUserId.value)
    isFollowing.value = !isFollowing.value
    showToast(isFollowing.value ? '关注成功' : '已取消关注')
  } catch (error) {
    console.error('关注操作失败:', error)
    showToast('操作失败，请重试')
  } finally {
    followLoading.value = false
  }
}

// 发消息
const handleMessage = async () => {
  // 使用 formData 中的 id（已从 API 获取）
  const userId = formData.value.id
  if (!userId) return
  try {
    // 调用新建对话接口
    await dialogueApi.addDialogue(userId)
    // 将用户信息存到 sessionStorage 供对话页面使用
    sessionStorage.setItem('chatUserInfo', JSON.stringify(formData.value))
    // 跳转到私聊对话页面
    router.push({ name: 'PrivateChat', params: { id: userId } })
  } catch (error) {
    console.error('发起对话失败:', error)
    showToast('发起对话失败')
  }
}

// 跳转到关注列表
const goToFollow = () => {
  // 查看他人资料时，跳转到该用户的关注列表
  if (isViewingOthers.value) {
    router.push({ name: 'FollowList', query: { targetId: targetUserId.value } })
  } else {
    // 查看自己资料时，跳转到自己的关注列表
    router.push({ name: 'FollowList' })
  }
}

// 跳转到粉丝列表
const goToFans = () => {
  // 查看他人资料时，跳转到该用户的粉丝列表
  if (isViewingOthers.value) {
    router.push({ name: 'FansList', query: { targetId: targetUserId.value } })
  } else {
    // 查看自己资料时，跳转到自己的粉丝列表
    router.push({ name: 'FansList' })
  }
}

// 跳转到攻略列表（查看他人时跳转到 TA 的攻略页）
const goToStrategies = () => {
  if (isViewingOthers.value) {
    router.push({ name: 'MyStrategies', query: { userId: targetUserId.value } })
  } else {
    router.push({ name: 'MyStrategies' })
  }
}

// 跳转到获赞列表
const goToLikes = () => {
  if (isViewingOthers.value) {
    showToast('仅支持查看自己的获赞')
    return
  }
  router.push({ name: 'MyLikes' })
}

onMounted(() => {
  fetchUserDetail()
})

const goBack = () => {
  if (isEditing.value && hasChanges.value) {
    showConfirmDialog({
      title: '提示',
      message: '您有未保存的修改，确定要离开吗？',
    })
      .then(() => {
        appBack('/user')
      })
      .catch(() => {
        // 用户取消
      })
  } else {
    appBack('/user')
  }
}

// 开始编辑
const startEdit = () => {
  originalFormData.value = { ...formData.value }
  isEditing.value = true
}

// 取消编辑
const cancelEdit = () => {
  if (hasChanges.value) {
    showConfirmDialog({
      title: '提示',
      message: '确定要放弃修改吗？',
    })
      .then(() => {
        formData.value = { ...originalFormData.value }
        isEditing.value = false
      })
      .catch(() => {
        // 用户取消
      })
  } else {
    isEditing.value = false
  }
}

const onAvatarClick = () => {
  avatarInput.value?.click()
}

const onAvatarChange = async (event) => {
  const file = event.target.files[0]
  if (!file) return

  // 验证文件类型
  if (!file.type.startsWith('image/')) {
    showToast('请选择图片文件')
    return
  }

  // 超大原图先拦截，避免解码占用过多内存
  if (file.size > 20 * 1024 * 1024) {
    showToast('图片大小不能超过20MB')
    return
  }

  try {
    showLoadingToast({ message: '上传中...', forbidClick: true, duration: 0 })

    // 压缩头像后再上传，避免原图过大导致慢或失败
    const compressed = await compressImage(file, {
      maxDimension: 800,
      maxSizeMB: 1,
      quality: 0.85
    })
    validateUploadSize(compressed, 10)

    const uploadFormData = new FormData()
    uploadFormData.append('file', compressed)

    const avatarUrl = await memberApi.uploadAvatar(uploadFormData)
    closeToast()

    if (avatarUrl) {
      formData.value.avatar = avatarUrl
      showToast({ type: 'success', message: '头像上传成功' })
    } else {
      showToast('头像上传失败')
    }
  } catch (error) {
    closeToast()
    console.error('头像上传失败:', error)
    showToast(error?.message || '头像上传失败')
  }

  // 清空input以便重复选择同一文件
  event.target.value = ''
}

const onGenderConfirm = ({ selectedOptions }) => {
  formData.value.gender = selectedOptions[0].value
  showGenderPicker.value = false
}

// 处理生日字段点击
const handleBirthdayClick = () => {
  if (isEditing.value && !isViewingOthers.value) {
    birthdayInput.value?.showPicker?.() || birthdayInput.value?.click()
  }
}

const onSubmit = async () => {
  if (!hasChanges.value) return

  try {
    submitting.value = true
    const updateData = {
      id: formData.value.id,
      nickname: formData.value.nickname,
      gender: formData.value.gender,
      birthday: formData.value.birthday || null,
      job: formData.value.job || null,
      description: formData.value.description || null
    }
    await memberApi.updateDetail(updateData)

    // 更新原始数据
    originalFormData.value = { ...formData.value }
    isEditing.value = false

    showToast({ type: 'success', message: '保存成功' })
  } catch (error) {
    console.error('保存失败:', error)
    showToast('保存失败')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.user-detail-page {
  position: relative;
  min-height: 100vh;
  background: var(--bg);
  padding-bottom: 28px;
}

/* 顶部渐变背景 */
.hero-bg {
  position: absolute;
  top: var(--van-nav-bar-height, 50px);
  left: 0;
  right: 0;
  height: 148px;
  background:
    radial-gradient(circle at 88% 10%, rgba(255, 255, 255, 0.24) 0%, transparent 40%),
    radial-gradient(circle at 6% 82%, rgba(255, 255, 255, 0.16) 0%, transparent 38%),
    linear-gradient(135deg, #ff8a4c 0%, #ff5a5f 48%, #ff3b6b 100%);
  border-radius: 0 0 28px 28px;
}

/* 用户信息卡片 */
.user-info-section {
  position: relative;
  z-index: 1;
  margin: 56px 14px 0;
  padding: 20px 18px 16px;
  background: var(--surface);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-card);
}

.header-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.header-actions {
  flex-shrink: 0;
  padding-top: 4px;
}

.avatar-wrapper {
  position: relative;
  width: 82px;
  height: 82px;
  border-radius: 50%;
  overflow: hidden;
  cursor: pointer;
  border: 3px solid #fff;
  background: linear-gradient(135deg, #ffe7df 0%, #ffeef3 100%);
  box-shadow: 0 6px 18px rgba(23, 24, 40, 0.14);
  flex-shrink: 0;
}

.avatar-wrapper img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.avatar-edit {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  background: rgba(0, 0, 0, 0.5);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 4px 0;
}

.action-buttons {
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 8px;
}

.action-buttons :deep(.van-button) {
  width: auto;
  min-width: 68px;
  height: 32px;
  padding: 0 12px;
  white-space: nowrap;
  flex-shrink: 0;
  border-radius: 16px;
  font-size: 13px;
}

.action-buttons :deep(.van-button__content) {
  white-space: nowrap;
  flex-wrap: nowrap;
}

.action-buttons .mutual {
  background: #ff69b4 !important;
  color: #fff !important;
  border-color: #ff69b4 !important;
}

.action-buttons .follow-back {
  background: #32cd32 !important;
  color: #fff !important;
  border-color: #32cd32 !important;
}

.action-buttons .follow-new {
  background: #1989fa !important;
  color: #fff !important;
  border-color: #1989fa !important;
}

.editing-tag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 5px 10px;
  font-size: 12px;
  color: var(--brand);
  background: var(--brand-soft);
  border-radius: 999px;
}

.user-info {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.nickname-row {
  display: flex;
  align-items: baseline;
  gap: 8px;
  margin-top: 14px;
}

.nickname {
  font-size: 20px;
  font-weight: 700;
  color: var(--ink-1);
  letter-spacing: 0.2px;
}

.username {
  font-size: 13px;
  color: var(--ink-3);
}

.detail-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.detail-chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 10px;
  font-size: 12px;
  color: var(--ink-2);
  background: #f5f6fa;
  border-radius: 999px;
}

.detail-chip .van-icon {
  font-size: 13px;
  color: var(--ink-3);
}

.detail-desc {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  min-height: 58px;
  padding: 10px 12px;
  font-size: 13px;
  line-height: 1.6;
  color: var(--ink-2);
  background: #f8f9fc;
  border-radius: 12px;
  word-break: break-word;
}

.detail-desc .desc-placeholder {
  color: var(--ink-4);
}

.detail-desc .desc-icon {
  margin-top: 3px;
  font-size: 14px;
  color: var(--brand);
  flex-shrink: 0;
}

.user-stats {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  margin-top: 6px;
  padding-top: 14px;
  border-top: 1px solid var(--line);
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  cursor: pointer;
  transition: opacity 0.15s ease;
}

.stat-item:active {
  opacity: 0.6;
}

.stat-value {
  font-size: 18px;
  font-weight: 800;
  color: var(--ink-1);
  font-family: var(--font-num);
  font-variant-numeric: tabular-nums;
  line-height: 1.25;
}

.stat-label {
  font-size: 12px;
  color: var(--ink-3);
}

/* 编辑表单 */
.form-box {
  position: relative;
  z-index: 1;
  margin: 12px 14px 0;
  border-radius: var(--radius-md);
  background: var(--surface);
  box-shadow: var(--shadow-card);
  overflow: hidden;
}

:deep(.van-cell-group) {
  margin: 0;
  background: var(--surface);
}

.form-box :deep(.van-field__label) {
  color: var(--ink-2);
  font-weight: 500;
}

.editable-field :deep(.van-field__control) {
  color: var(--ink-1);
}

.edit-actions {
  position: relative;
  z-index: 1;
  display: flex;
  gap: 12px;
  margin: 16px 14px 0;
}

.edit-actions :deep(.van-button) {
  flex: 1;
  height: 44px;
  font-weight: 600;
}

.edit-actions .cancel-btn {
  background: var(--surface);
  border-color: var(--line);
  color: var(--ink-2);
}

</style>
