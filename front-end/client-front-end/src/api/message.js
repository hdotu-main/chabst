/**
 * 消息相关API
 */
import request from '@/utils/request'

// 消息模块
const MESSAGE_PATH = '/api/crm/message'

export const messageApi = {
  /**
   * 获取我的通知（点赞/收藏）
   * @param {number} lastTime - 上次查询的最后一条消息的时间戳
   */
  getMyLike(lastTime = null) {
    return request.get(`${MESSAGE_PATH}/getMyMessage`, {
      params: { lastTime }
    })
  },

  /**
   * 获取我的回复
   * @param {number} lastTime - 上次查询的最后一条回复的时间戳
   */
  getMyReply(lastTime = null) {
    return request.get(`${MESSAGE_PATH}/getMyReply`, {
      params: { lastTime }
    })
  },

  /**
   * 标记已读
   * @param {number} type - 类型：1-通知，2-回复，3-讨论
   */
  confirm(type) {
    return request.post(`${MESSAGE_PATH}/confirm`, null, {
      params: { type }
    })
  }
}

// 私聊对话模块
const DIALOGUE_PATH = '/api/crm/dialogue'

export const dialogueApi = {
  /**
   * 滚动分页查询对话
   * @param {number} lastDialogueId - 上一次查询的最后一条对话id
   */
  rollPageDialogue(lastDialogueId = null) {
    return request.get(`${DIALOGUE_PATH}/rollPageDialogue`, {
      params: { lastDialogueId }
    })
  },

  /**
   * 按聊天对象用户id查询单个会话
   * @param {number} targetId - 聊天对象用户id
   */
  getDialogue(targetId) {
    return request.get(`${DIALOGUE_PATH}/getDialogue`, {
      params: { targetId }
    })
  },

  /**
   * 新建对话
   * @param {number} targetId - 聊天对象用户id
   */
  addDialogue(targetId) {
    return request.post(`${DIALOGUE_PATH}/addDialogue`, null, {
      params: { targetId }
    })
  }
}

// 私聊内容模块
const CHAT_PATH = '/api/crm/chat'

export const chatApi = {
  /**
   * 滚动分页查询对话记录
   * @param {number} targetId - 聊天对象用户id
   * @param {number} lastId - 上次查询的最后一条消息id
   */
  rollPageHistory(targetId, lastId = null) {
    return request.get(`${CHAT_PATH}/rollPageHistory`, {
      params: { targetId, lastId }
    })
  },

  /**
   * 发送消息
   * @param {Object} data
   * @param {number} data.targetId - 目标用户id
   * @param {string} data.content - 消息内容
   */
  send(data) {
    return request.post(`${CHAT_PATH}/send`, data)
  },

  /**
   * 标记已读
   * @param {number} targetId - 聊天对象用户id
   */
  confirm(targetId) {
    return request.post(`${CHAT_PATH}/confirm`, null, {
      params: { targetId }
    })
  },

  /**
   * 撤回消息
   * @param {number} targetId - 聊天对象用户id
   * @param {number} number - 倒数第几条消息
   */
  withdraw(targetId, number) {
    return request.put(`${CHAT_PATH}/withdraw`, null, {
      params: { targetId, number }
    })
  }
}

export default {
  messageApi,
  dialogueApi,
  chatApi
}
