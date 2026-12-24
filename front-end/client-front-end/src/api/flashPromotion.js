/**
 * 秒杀活动相关API
 */
import request from '@/utils/request'

const FLASH_PROMOTION_PATH = '/api/sms/flash-promotion'
const SESSION_PATH = '/api/sms/flash-promotion-session'

export const flashPromotionApi = {
  /**
   * 获取当前秒杀活动
   */
  getCurrentFlash() {
    return request.get(`${FLASH_PROMOTION_PATH}/get-current-flash`)
  },

  /**
   * 根据ID查询秒杀活动
   * @param {number} id - 秒杀活动ID
   */
  getById(id) {
    return request.get(`${FLASH_PROMOTION_PATH}/get-by-id/${id}`)
  },

  /**
   * 获取全部秒杀场次
   */
  listSessions() {
    return request.get(`${SESSION_PATH}/list`)
  }
}
