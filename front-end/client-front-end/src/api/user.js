/**
 * 用户相关API
 */
import request from '@/utils/request'

const AUTH_PATH = '/api/crm/auth'

export const userApi = {
  /**
   * 获取用户信息
   * @param {number} id - 用户ID
   */
  getById(id) {
    return request.get(`${AUTH_PATH}/get-by-id/${id}`)
  },

  /**
   * 获取图形验证码
   */
  getCaptcha() {
    return request.get(`${AUTH_PATH}/captcha`)
  },

  /**
   * 发送短信验证码
   * @param {Object} data
   * @param {string} data.phone - 手机号
   * @param {string} data.captcha - 图形验证码(4位)
   * @param {string} data.secret - 鉴权密钥
   */
  getCode(data) {
    return request.post(`${AUTH_PATH}/code`, data)
  },

  /**
   * 用户注册
   * @param {Object} data
   * @param {string} data.username - 用户名(4-16位)
   * @param {string} data.phone - 手机号
   * @param {string} data.password - 密码(8-16位)
   * @param {string} data.code - 短信验证码(6位)
   */
  register(data) {
    return request.post(`${AUTH_PATH}/register`, data)
  },

  /**
   * 用户登录
   * @param {Object} data
   * @param {string} data.username - 用户名或手机号
   * @param {string} data.password - 密码
   * @param {string} data.captcha - 图形验证码(4位)
   * @param {string} data.secret - 鉴权密钥
   */
  login(data) {
    return request.post(`${AUTH_PATH}/login`, data)
  },

  /**
   * 退出登录（单点登录：服务端注销当前会话）
   */
  logout() {
    return request.post(`${AUTH_PATH}/logout`, {}, { skipAuthRedirect: true })
  },

  /**
   * 找回密码
   * @param {Object} data
   * @param {string} data.phone - 手机号
   * @param {string} data.captcha - 图形验证码(4位)
   * @param {string} data.secret - 鉴权密钥
   */
  findPassword(data) {
    return request.post(`${AUTH_PATH}/findPassword`, data)
  },

  /**
   * 重置密码
   * @param {Object} data
   * @param {string} data.phone - 手机号
   * @param {string} data.password - 新密码(8-16位)
   * @param {string} data.code - 短信验证码(6位)
   */
  resetPassword(data) {
    return request.put(`${AUTH_PATH}/resetPassword`, data)
  }
}

const CRM_PATH = '/api/crm'

export const userAddressApi = {
  /**
   * 获取用户地址列表
   * @param {number} userId - 用户ID
   */
  listByUserId(userId) {
    return request.get(`${CRM_PATH}/user-address/list-by-user-id`, { params: { userId } })
  },

  /**
   * 根据ID获取地址
   * @param {number} id - 地址ID
   */
  getById(id) {
    return request.get(`${CRM_PATH}/user-address/get-by-id`, { params: { id } })
  },

  /**
   * 添加地址
   * @param {Object} data
   */
  add(data) {
    return request.post(`${CRM_PATH}/user-address/add`, data)
  },

  /**
   * 更新地址
   * @param {Object} data
   */
  update(data) {
    return request.put(`${CRM_PATH}/user-address/update`, data)
  },

  /**
   * 删除地址
   * @param {number} id - 地址ID
   */
  delete(id) {
    return request.delete(`${CRM_PATH}/user-address/delete/${id}`)
  }
}

// 合并并发的 basic 请求：同一时刻有多个调用方时只发出一次请求
let basicRequest = null
// 合并并发的未读数请求
let unreadRequest = null

export const memberApi = {
  /**
   * 获取当前用户基本信息
   */
  getBasic() {
    if (!basicRequest) {
      basicRequest = request
        .get(`${CRM_PATH}/member/basic`)
        .finally(() => {
          basicRequest = null
        })
    }
    return basicRequest
  },

  /**
   * 获取当前用户未读消息数
   */
  getUnread() {
    if (!unreadRequest) {
      unreadRequest = request
        .get(`${CRM_PATH}/member/unread`)
        .finally(() => {
          unreadRequest = null
        })
    }
    return unreadRequest
  },

  /**
   * 获取当前用户详细信息
   */
  getDetail() {
    return request.get(`${CRM_PATH}/member/detail`)
  },

  /**
   * 更新用户详情
   * @param {Object} data
   */
  updateDetail(data) {
    return request.put(`${CRM_PATH}/member/update`, data)
  },

  /**
   * 上传头像
   * @param {FormData} formData - 包含file字段的FormData
   */
  uploadAvatar(formData) {
    return request.post(`${CRM_PATH}/member/uploadAvatar`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 60000
    })
  },

  /**
   * 获取用户关注列表
   * @param {number} current - 页码
   * @param {number} targetId - 目标用户ID
   */
  getFollow(current, targetId) {
    return request.get(`${CRM_PATH}/member/getFollow`, {
      params: { current, targetId }
    })
  },

  /**
   * 获取用户粉丝列表
   * @param {number} current - 页码
   * @param {number} targetId - 目标用户ID
   */
  getFans(current, targetId) {
    return request.get(`${CRM_PATH}/member/getFans`, {
      params: { current, targetId }
    })
  },

  /**
   * 根据ID获取会员
   * @param {number} id - 用户ID
   */
  getById(id) {
    return request.get(`${CRM_PATH}/member/get-by-id/${id}`)
  }
}
