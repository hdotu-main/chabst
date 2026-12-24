/**
 * 订单相关API
 */
import request from '@/utils/request'

const OMS_PATH = '/api/oms'
const PMS_PATH = '/api/pms'

export const orderApi = {
  /**
   * 获取确认订单信息
   * 单独购买：post({ skuId, skuCode, productId, specs, quantity }, { params: { flashPromotionId, flashPromotionSessionId } })
   * 购物车购买：post(null, { params: { cartIds: [...] } })
   * @param {Object} data - 请求体(CartDTO)
   * @param {Object} config - axios配置
   */
  getConfirmOrder(data, config) {
    return request.post(`${OMS_PATH}/order/get-confirm-order`, data, config)
  },

  /**
   * 生成订单
   * @param {Object} data
   * @param {number} data.userAddressId - 收货地址ID
   * @param {number} data.couponId - 优惠券ID
   * @param {number} data.useIntegration - 使用积分
   * @param {Array<number>} data.cartIds - 购物车ID列表
   * @param {number} data.skuId - SKU ID
   * @param {string} data.specs - 规格
   * @param {number} data.quantity - 数量
   */
  generateOrder(data) {
    return request.post(`${OMS_PATH}/order/genereate-order`, data)
  },

  /**
   * 取消订单
   * @param {number} id - 订单ID
   */
  cancelOrder(id) {
    return request.put(`${OMS_PATH}/order/cancel-order/${id}`)
  },

  /**
   * 查询用户订单列表
   * @param {Object} params
   * @param {number} params.current - 当前页
   * @param {number} params.status - 订单状态
   */
  pageByStatus(params) {
    return request.get(`${OMS_PATH}/order/page-by-status`, { params })
  },

  /**
   * 统计当前用户各状态订单数量（待付款/待发货/已发货）
   */
  getStatusCount() {
    return request.get(`${OMS_PATH}/order/status-count`)
  },

  /**
   * 根据ID查询订单详情
   * @param {number} id - 订单ID
   */
  getById(id) {
    return request.get(`${OMS_PATH}/order/get-by-id/${id}`)
  },

  /**
   * 查询订单物流信息
   * @param {number} id - 订单ID
   */
  getLogistics(id) {
    return request.get(`${OMS_PATH}/order/logistics/${id}`)
  },

  /**
   * 确认收货
   * @param {number} id - 订单ID
   */
  confirmReceived(id) {
    return request.put(`${OMS_PATH}/order/confirm-received`, null, {
      params: { id }
    })
  },

  /**
   * 删除订单
   * @param {number} id - 订单ID
   */
  removeById(id) {
    return request.delete(`${OMS_PATH}/order/remove-by-id/${id}`)
  },

  /**
   * 申请退货
   * @param {Object} data - 退货信息
   */
  returnItem(data) {
    return request.post(`${OMS_PATH}/order-return/return`, data)
  },

  /**
   * 上传退货证据图片
   * @param {File} file - 图片文件
   */
  uploadReturnProof(file) {
    const formData = new FormData()
    formData.append('file', file)
    return request.post(`${OMS_PATH}/order-return/upload`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 60000
    })
  },

  /**
   * 删除退货证据图片
   * @param {string} url - 图片URL
   */
  removeReturnProof(url) {
    return request.delete(`${OMS_PATH}/order-return/remove-file`, {
      params: { url }
    })
  },

  /**
   * 获取退货列表
   * @param {Object} params
   * @param {number} params.current - 当前页
   * @param {number} params.status - 状态（可选，0-待处理 1-退货中 2-已完成 3-已拒绝）
   */
  getReturnList(params) {
    return request.get(`${OMS_PATH}/order-return/my-page`, { params })
  },

  /**
   * 获取用户已拥有的SKU列表
   */
  getMyOwnedSkus() {
    return request.get(`${OMS_PATH}/order/my-owned-skus`)
  }
}

// 支付API（OMS服务）
export const paymentApi = {
  /**
   * 创建支付单
   * @param {Object} data
   * @param {number} data.orderId - 订单ID
   * @param {number} data.payType - 支付方式（1-支付宝 2-微信）
   * @param {string} data.scene - 支付终端（MOBILE/PC）
   */
  create(data) {
    return request.post(`${OMS_PATH}/payment/create`, data)
  },

  /**
   * 查询支付状态（待支付时会主动向支付渠道查询）
   * @param {number} orderId - 订单ID
   * @param {number} payType - 支付方式（可选）
   */
  status(orderId, payType) {
    return request.get(`${OMS_PATH}/payment/status/${orderId}`, {
      params: payType ? { payType } : {}
    })
  }
}

// SKU库存API（PMS服务）
export const skuStockApi = {
  /**
   * 根据商品ID查询库存
   * @param {number} productId - 商品ID
   */
  listByProductId(productId) {
    return request.get(`${PMS_PATH}/sku-stock/list-by-product-id`, { params: { productId } })
  },

  /**
   * 判断商品库存
   * @param {Object} params
   */
  judgeStock(params) {
    return request.get(`${PMS_PATH}/sku-stock/judge-stock`, { params })
  },

  /**
   * 根据ID查询库存
   * @param {number} id - SKU库存ID
   */
  getById(id) {
    return request.get(`${PMS_PATH}/sku-stock/get-by-id`, { params: { id } })
  }
}
