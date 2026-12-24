/**
 * 优惠券相关API
 */
import request from '@/utils/request'

const COUPON_PATH = '/api/sms/coupon'
const COUPON_RELATION_PATH = '/api/sms/coupon-member-relation'

export const couponApi = {
  /**
   * 获取用户的优惠券列表
   */
  listWholeByUserId() {
    return request.get(`${COUPON_PATH}/list-whole-by-user-id`)
  },

  /**
   * 根据id获取优惠券详情
   * @param {number} id - 优惠券ID
   */
  getDetailById(id) {
    return request.get(`${COUPON_PATH}/get-detail-by-id/${id}`)
  },

  /**
   * 查询我的优惠券（含已过期）
   */
  listMine() {
    return request.get(`${COUPON_RELATION_PATH}/list-mine`)
  },

  /**
   * 查询领券中心可领取的优惠券列表
   */
  listClaimable() {
    return request.get(`${COUPON_RELATION_PATH}/claimable`)
  },

  /**
   * 领取指定优惠券
   * @param {number} couponId - 优惠券ID
   */
  collect(couponId) {
    return request.post(`${COUPON_RELATION_PATH}/collect/${couponId}`)
  }
}
