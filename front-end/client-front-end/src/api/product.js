/**
 * 商品相关API
 */
import request from '@/utils/request'

const BASE_PATH = '/api/pms'

export const productApi = {
  /**
   * 根据ID列表批量查询商品基础信息
   * @param {Array<number>} ids - 商品ID列表
   */
  listBasicByIds(ids) {
    return request.get(`${BASE_PATH}/product/list-basic-by-ids`, null, {
      params: { ids }
    })
  },

  /**
   * 根据ID查询商品信息
   * @param {number} id - 商品ID
   */
  getById(id) {
    return request.get(`${BASE_PATH}/product/get-by-id/${id}`)
  },

  /**
   * 根据ID查询商品详情
   * @param {number} id - 商品ID
   */
  getDetailById(id) {
    return request.get(`${BASE_PATH}/product/get-detail-by-id/${id}`)
  },

  /**
   * 分页查询商品
   * @param {Object} params
   * @param {number} params.current - 当前页
   * @param {number} params.size - 每页数量
   * @param {string} params.productSn - 商品编号
   * @param {number} params.categoryId - 分类ID
   * @param {number} params.brandId - 品牌ID
   * @param {string} params.name - 商品名称
   * @param {number} params.status - 商品状态
   */
  page(params) {
    return request.get(`${BASE_PATH}/product/page`, { params })
  },

  /**
   * 商品推荐（个性化 + 每次刷新重新排序）
   * @param {Object} params
   * @param {number} params.current - 当前页
   * @param {number} params.size - 每页数量
   * @param {number} params.seed - 刷新随机种子（同一次刷新翻页时保持不变）
   * @param {number} params.categoryId - 分类ID（可选）
   * @param {number} params.brandId - 品牌ID（可选）
   */
  recommend(params) {
    return request.get(`${BASE_PATH}/product/recommend`, { params })
  },

  /**
   * 上传商品图片
   * @param {FormData} file - 图片文件
   */
  upload(file) {
    const formData = new FormData()
    formData.append('file', file)
    return request.post(`${BASE_PATH}/product/upload`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 60000
    })
  },

  /**
   * 删除商品图片
   * @param {string} url - 图片URL
   */
  removeFile(url) {
    return request.delete(`${BASE_PATH}/product/remove-file`, { params: { url } })
  },

  /**
   * 图片识图搜索商品
   * @param {Object} params
   * @param {File} params.file - 图片文件
   * @param {number} params.current - 当前页
   * @param {number} params.sort - 排序 0-按销量 1-按价格
   */
  pageByPhoto(params) {
    const formData = new FormData()
    formData.append('file', params.file)
    formData.append('current', params.current || 1)
    formData.append('sort', params.sort ?? 0)
    return request.post(`${BASE_PATH}/product/page-by-photo`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 60000
    })
  },

  /**
   * 查询专题商品
   * @param {Object} params
   * @param {number} params.current - 当前页
   * @param {number} params.categoryId - 分类ID
   * @param {number} params.subjectId - 主题ID
   */
  getSubjectProductByCategoryId(params) {
    return request.get(`${BASE_PATH}/product/page-subject-product-by-category-id`, { params })
  },

  /**
   * 查询秒杀商品
   * @param {Object} params
   * @param {number} params.current - 当前页
   * @param {number} params.flashId - 秒杀活动ID
   * @param {number} params.flashSessionId - 秒杀场次ID
   */
  pageByFlash(params) {
    return request.get(`${BASE_PATH}/product/page-by-flash`, { params })
  },

  /**
   * 查询商品浏览历史
   * @param {string} lastViewTime - 上次浏览时间
   */
  pageHistory(lastViewTime) {
    return request.get(`${BASE_PATH}/product/page-history`, { params: { lastViewTime } })
  },

  /**
   * 清空商品浏览历史
   */
  clearHistory() {
    return request.delete(`${BASE_PATH}/product/clear-history`)
  },

  /**
   * 查询商品收藏
   * @param {number} current - 当前页
   */
  pageFavorite(current = 1) {
    return request.get(`${BASE_PATH}/product/page-favorite`, { params: { current } })
  }
}

// 商品收藏API（双用接口：收藏/取消收藏）
const FAVORITE_PRODUCT_PATH = '/api/crm/favorite-product'

export const favoriteProductApi = {
  /**
   * 收藏/取消收藏商品
   * @param {number} id - 商品ID
   */
  toggle(id) {
    return request.post(`${FAVORITE_PRODUCT_PATH}/add/${id}`)
  }
}

export const productCommentApi = {
  /**
   * 添加商品评价
   * @param {Object} data
   * @param {number} data.productId - 商品ID
   * @param {string} data.skuValue - 商品规格值
   * @param {number} data.star - 商品评分 1-5
   * @param {string} data.content - 评价内容
   * @param {number} data.orderId - 订单ID
   */
  add(data) {
    return request.post(`${BASE_PATH}/product-comment/add`, data)
  },

  /**
   * 查询当前用户在某订单中已评价的商品ID列表
   * @param {number} orderId - 订单ID
   */
  getCommentedProductIds(orderId) {
    return request.get(`${BASE_PATH}/product-comment/commentedProductIds/${orderId}`)
  },

  /**
   * 根据商品id滚动分页查询商品评价
   * @param {Object} params
   * @param {number} params.productId - 商品ID
   * @param {number} params.lastCommentId - 上次最后一个评论ID
   */
  rollPageByProductId(params) {
    return request.get(`${BASE_PATH}/product-comment/rollPageByProductId`, { params })
  },

  /**
   * 获取商品评价评分
   * @param {number} productId - 商品ID
   */
  getCommentRating(productId) {
    return request.get(`${BASE_PATH}/product-comment/getCommentRating/${productId}`)
  }
}

export const productReplyApi = {
  /**
   * 滚动分页获取商品评价回复
   * @param {Object} params
   * @param {number} params.lastId - 上次最后一个回复ID
   * @param {number} productCommentId - 商品评价ID
   */
  rollPage(params, productCommentId) {
    return request.get(`${BASE_PATH}/product-reply/rollPage`, { params: { ...params, productCommentId } })
  }
}

export const categoryApi = {
  /**
   * 获取所有三级分类树
   */
  listTree() {
    return request.get(`${BASE_PATH}/category/list-tree`)
  },

  /**
   * 获取所有一级分类
   */
  listLevelOne() {
    return request.get(`${BASE_PATH}/category/list-level-one`)
  },

  /**
   * 根据一级ID获取二级分类
   * @param {number} oneId - 一级分类ID
   */
  listLevelTwo(oneId) {
    return request.get(`${BASE_PATH}/category/list-level-two-by-one-id`, { params: { oneId } })
  },

  /**
   * 根据二级ID获取三级分类
   * @param {number} twoId - 二级分类ID
   */
  listLevelThree(twoId) {
    return request.get(`${BASE_PATH}/category/list-level-three-by-two-id`, { params: { twoId } })
  },

  /**
   * 根据一级ID获取分类树
   * @param {number} oneId - 一级分类ID
   */
  getOneTreeByLevelOneId(oneId) {
    return request.get(`${BASE_PATH}/category/get-one-tree-by-level-one-id`, { params: { oneId } })
  },

  /**
   * 根据ID获取分类
   * @param {number} id - 分类ID
   */
  getById(id) {
    return request.get(`${BASE_PATH}/category/get-by-id/${id}`)
  },

  /**
   * 根据ID列表获取分类基础信息
   * @param {Array<number>} ids - 分类ID列表
   */
  listBasicByIds(ids) {
    return request.get(`${BASE_PATH}/category/list-basic-by-ids`, { params: { ids } })
  },

  /**
   * 根据品牌ID获取一级分类列表
   * @param {number} brandId - 品牌ID
   */
  listByBrandId(brandId) {
    return request.get(`${BASE_PATH}/category/list-by-brand-id/${brandId}`)
  }
}

export const brandApi = {
  /**
   * 根据分类ID获取品牌列表
   * @param {Object} params
   * @param {number} params.categoryId - 分类ID
   * @param {number} params.current - 当前页
   * @param {number} params.size - 每页数量
   */
  pageByCategoryId(params) {
    return request.get(`${BASE_PATH}/brand/page-by-category-id`, { params })
  },

  /**
   * 获取品牌列表
   * @param {Object} params
   * @param {number} params.current - 当前页
   * @param {number} params.size - 每页数量
   */
  list(params) {
    return request.get(`${BASE_PATH}/brand/list`, { params })
  },

  /**
   * 根据ID获取品牌
   * @param {number} id - 品牌ID
   */
  getById(id) {
    return request.get(`${BASE_PATH}/brand/get-by-id/${id}`)
  },

  /**
   * 获取用户关注的品牌列表
   * @param {number} lastBrandId - 上次最后一个品牌ID
   */
  followedList(lastBrandId) {
    return request.get(`${BASE_PATH}/brand/followed-list`, { params: { lastBrandId } })
  }
}

export const followBrandApi = {
  /**
   * 关注品牌
   * @param {number} brandId - 品牌ID
   */
  follow(brandId) {
    return request.post(`${BASE_PATH}/follow-brand/follow?brandId=${brandId}`)
  },

  /**
   * 取消关注品牌
   * @param {number} brandId - 品牌ID
   */
  unfollow(brandId) {
    return request.post(`${BASE_PATH}/follow-brand/unfollow?brandId=${brandId}`)
  },

  /**
   * 检查是否已关注品牌
   * @param {number} brandId - 品牌ID
   */
  checkFollow(brandId) {
    return request.get(`${BASE_PATH}/follow-brand/is-following`, { params: { brandId } })
  }
}

export const skuStockApi = {
  /**
   * 根据商品ID获取SKU列表
   * @param {number} productId - 商品ID
   */
  listByProductId(productId) {
    return request.get(`/api/pms/sku-stock/list-by-product-id/${productId}`)
  }
}

export const discussionApi = {
  /**
   * 滚动分页查询商品讨论
   * @param {Object} params
   * @param {number} params.current - 当前页
   * @param {number} params.productId - 商品ID
   */
  page(params) {
    return request.get(`${BASE_PATH}/discussion/page`, { params })
  },

  /**
   * 滚动分页查询商品讨论回复
   * @param {Object} params
   * @param {number} params.current - 当前页
   * @param {number} params.ownerId - 讨论ID
   */
  pageReply(params) {
    return request.get(`${BASE_PATH}/discussion/pageReply`, { params })
  },

  /**
   * 添加商品讨论
   * @param {Object} data
   * @param {number} data.productId - 商品ID
   * @param {string} data.content - 讨论内容
   * @param {number} data.level - 讨论层级 0-题主 1-回复
   * @param {number} data.ownerId - 层ID（回复时需要）
   */
  add(data) {
    return request.post(`${BASE_PATH}/discussion/add`, data)
  },

  /**
   * 删除商品讨论
   * @param {number} id - 讨论ID
   */
  removeById(id) {
    return request.delete(`${BASE_PATH}/discussion/remove-by-id/${id}`)
  }
}
