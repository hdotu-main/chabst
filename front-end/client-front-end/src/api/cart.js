/**
 * 购物车相关API
 */
import request from '@/utils/request'

const OMS_PATH = '/api/oms'

export const cartApi = {
  /**
   * 查询购物车列表
   */
  listMine() {
    return request.get(`${OMS_PATH}/cart/list-mine`)
  },

  /**
   * 添加商品到购物车
   * @param {Object} data
   * @param {number} data.productId - 商品ID
   * @param {number} data.skuId - SKU ID
   * @param {string} data.specs - 规格
   * @param {number} data.quantity - 数量
   */
  add(data) {
    return request.post(`${OMS_PATH}/cart/add`, data)
  },

  /**
   * 更新购物车商品数量
   * @param {number} cartId - 购物车ID
   * @param {number} quantity - 数量
   */
  updateQuantity(cartId, quantity) {
    return request.put(`${OMS_PATH}/cart/update-quantity`, null, {
      params: { cartId, quantity }
    })
  },

  /**
   * 更新购物车商品规格
   * @param {Object} data
   * @param {number} data.id - 购物车ID
   * @param {number} data.skuId - 新SKU ID
   * @param {string} data.specs - 新规格
   */
  updateSpecs(data) {
    return request.put(`${OMS_PATH}/cart/update-specs`, data)
  },

  /**
   * 删除购物车商品
   * @param {number} id - 购物车ID
   */
  removeById(id) {
    return request.delete(`${OMS_PATH}/cart/remove-by-id/${id}`)
  },

  /**
   * 批量删除购物车商品
   * @param {number[]} ids - 购物车ID数组
   */
  removeByIds(ids) {
    return request.delete(`${OMS_PATH}/cart/remove-by-ids`, { data: ids })
  },

  /**
   * 清空购物车
   */
  clear() {
    return request.delete(`${OMS_PATH}/cart/clear`)
  }
}
