/**
 * 攻略相关API
 */
import request from '@/utils/request'

const STRATEGY_PATH = '/api/crm/strategy'

export const strategyApi = {
  /**
   * 根据商品ID滚动分页查询攻略
   * @param {number} productId - 商品ID
   * @param {number} lastStrategyId - 上一次查询的最后一条攻略id
   */
  rollPageByProductId(productId, lastStrategyId = null) {
    return request.get(`${STRATEGY_PATH}/rollPageByProductId`, {
      params: { productId, lastStrategyId }
    })
  },

  /**
   * 获取攻略详情
   * @param {number} strategyId - 攻略ID
   */
  getDetail(strategyId) {
    return request.get(`${STRATEGY_PATH}/getDetail`, {
      params: { strategyId }
    })
  },

  /**
   * 获取推荐攻略
   * @param {number} lastStrategyId - 上一次搜索的最后一条攻略id
   */
  rollPageRecommend(lastStrategyId = null) {
    return request.get(`${STRATEGY_PATH}/recommend`, {
      params: { lastStrategyId }
    })
  },

  /**
   * 根据分类ID滚动分页查询攻略
   * @param {number} categoryId - 分类ID
   * @param {number} lastStrategyId - 上一次查询的最后一条攻略id
   */
  rollPageByCategoryId(categoryId, lastStrategyId = null) {
    return request.get(`${STRATEGY_PATH}/rollPageByCategoryId`, {
      params: { categoryId, lastStrategyId }
    })
  },

  /**
   * 分页查询用户关注的攻略
   * @param {number} current - 当前页
   */
  pageFollow(current = 1) {
    return request.get(`${STRATEGY_PATH}/page-follow`, {
      params: { current }
    })
  },

  /**
   * 根据用户ID滚动分页查询攻略
   * @param {number} memberId - 用户ID
   * @param {string} lastCreateTime - 上一次查询的最后一条攻略的创建时间
   */
  rollPageByUserId(memberId, lastCreateTime = null) {
    const params = { memberId }
    if (lastCreateTime) {
      params.lastCreateTime = lastCreateTime
    }
    return request.get(`${STRATEGY_PATH}/rollPageByMemberId`, { params })
  },

  /**
   * 滚动分页查询我发布的攻略
   * @param {Object} params
   * @param {string} params.sortType - 排序方式：time-按时间，like-按点赞
   * @param {string} [params.order] - 排序方向：desc-倒序，asc-正序
   * @param {string} [params.lastCreateTime] - 上一页最后一条的创建时间
   * @param {number} [params.lastLikeCount] - 上一页最后一条的点赞数
   * @param {number} [params.lastId] - 上一页最后一条的攻略ID
   */
  rollPageMine({ sortType = 'time', order = 'desc', lastCreateTime = null, lastLikeCount = null, lastId = null, memberId = null } = {}) {
    const params = { sortType, order }
    if (lastCreateTime) params.lastCreateTime = lastCreateTime
    if (lastLikeCount !== null && lastLikeCount !== undefined) params.lastLikeCount = lastLikeCount
    if (lastId !== null && lastId !== undefined) params.lastId = lastId
    if (memberId !== null && memberId !== undefined) params.memberId = memberId
    return request.get(`${STRATEGY_PATH}/rollPageMine`, { params })
  },

  /**
   * 添加攻略（创建草稿）
   */
  add() {
    return request.post(`${STRATEGY_PATH}/add`)
  },

  /**
   * 上传攻略图片
   * @param {File} file - 图片文件
   * @param {number} strategyId - 攻略ID
   */
  uploadPicture(file, strategyId) {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('strategyId', strategyId)
    return request.post(`${STRATEGY_PATH}/uploadPicture`, formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      },
      timeout: 60000
    })
  },

  /**
   * 根据已上传图片推荐话题（耗时操作，不阻塞上传）
   * @param {number} pictureId - 图片ID
   */
  getPictureTopics(pictureId) {
    return request.get(`${STRATEGY_PATH}/recommendTopics`, {
      params: { pictureId },
      timeout: 60000,
      silent: true
    })
  },

  /**
   * 删除图片
   * @param {string} url - 图片URL
   * @param {number} strategyId - 攻略ID
   */
  deletePicture(url, strategyId) {
    return request.delete(`${STRATEGY_PATH}/deletePicture`, {
      params: { url, strategyId }
    })
  },

  /**
   * 发布攻略
   * @param {number} strategyId - 攻略ID
   */
  publish(strategyId) {
    return request.post(`${STRATEGY_PATH}/publish`, null, {
      params: { strategyId }
    })
  },

  /**
   * 查询攻略审核状态（仅作者本人）
   * @param {number} strategyId - 攻略ID
   */
  getAuditStatus(strategyId) {
    return request.get(`${STRATEGY_PATH}/auditStatus`, {
      params: { strategyId }
    })
  },

  /**
   * 更新攻略
   * @param {Object} strategyDTO - 攻略数据
   */
  update(strategyDTO) {
    return request.put(`${STRATEGY_PATH}/update`, strategyDTO)
  },

  /**
   * 删除攻略
   * @param {number} strategyId - 攻略ID
   */
  removeById(strategyId) {
    return request.delete(`${STRATEGY_PATH}/removeById`, {
      params: { strategyId }
    })
  },

  /**
   * 批量删除攻略
   * @param {number[]} strategyIds - 攻略ID数组
   */
  removeByIds(strategyIds) {
    return request.delete(`${STRATEGY_PATH}/removeByIds`, {
      data: strategyIds
    })
  },

  /**
   * 初始化收件箱
   */
  initReceiver() {
    return request.post(`${STRATEGY_PATH}/initReceiver`, {}, {
      skipAuthRedirect: true // 401时不跳转登录页面
    })
  },

  /**
   * 获取收藏的攻略列表（滚动分页）
   * @param {string} lastTime - 上一次查询的最后一条攻略的收藏时间
   */
  rollPageFavorite(lastTime = null) {
    return request.get(`${STRATEGY_PATH}/rollPageFavorite`, {
      params: { lastTime }
    })
  },

  /**
   * 获取攻略浏览历史（滚动分页）
   * @param {number} lastTime - 上一次查询的最后一条攻略的时间
   */
  rollPageHistory(lastTime = null) {
    return request.get(`${STRATEGY_PATH}/rollPageHistory`, {
      params: { lastTime }
    })
  },

  /**
   * 清空攻略浏览历史
   */
  clearHistory() {
    return request.delete(`${STRATEGY_PATH}/clearHistory`)
  }
}

// 关注API
const FOLLOW_PATH = '/api/crm/follow'

export const followApi = {
  /**
   * 关注用户
   * @param {number} followId - 被关注的用户ID
   */
  follow(followId) {
    return request.post(`${FOLLOW_PATH}`, null, {
      params: { followId }
    })
  }
}

// 收藏API
const FAVORITE_PATH = '/api/crm/favorite-strategy'

export const favoriteStrategyApi = {
  /**
   * 收藏攻略
   * @param {number} strategyId - 攻略ID
   */
  favorite(strategyId) {
    return request.post(`${FAVORITE_PATH}`, null, {
      params: { strategyId }
    })
  }
}

// 点赞API
const LIKE_PATH = '/api/crm/message'

export const likeApi = {
  /**
   * 点赞/取消点赞（双用接口）
   * @param {number} id - 攻略/评论/回复ID
   * @param {number} targetId - 作者用户ID
   * @param {number} likeType - 点赞类型：1-攻略 2-评论 3-回复
   * @param {number} categoryId - 分类ID（仅攻略需要）
   */
  like(id, targetId, likeType, categoryId = null) {
    const data = {
      id,
      likeType,
      targetId
    }
    if (categoryId !== null) {
      data.categoryId = categoryId
    }
    return request.put(`${LIKE_PATH}/like`, data)
  }
}

const COMMENT_PATH = '/api/crm/strategy-comment'

export const strategyCommentApi = {
  /**
   * 添加评论
   * @param {Object} data - 评论数据
   * @param {number} data.strategyId - 攻略ID
   * @param {string} data.content - 评论内容
   * @param {number} data.replyCommentId - 回复的评论ID（可选）
   * @param {number} data.replyMemberId - 回复的用户ID（可选）
   */
  add(data) {
    return request.post(COMMENT_PATH, data)
  },

  /**
   * 删除评论
   * @param {number} id - 评论ID
   */
  delete(id) {
    return request.delete(`${COMMENT_PATH}/${id}`)
  },

  /**
   * 滚动分页查询评论
   * @param {Object} params
   * @param {number} params.strategyId - 攻略ID
   * @param {number} params.lastCommentId - 上一次查询的最后一条评论ID
   */
  rollPage(params) {
    return request.get(COMMENT_PATH + '/rollPage', { params })
  }
}

// 回复API
const REPLY_PATH = '/api/crm/strategy-reply'

export const strategyReplyApi = {
  /**
   * 添加回复
   * @param {Object} data - 回复数据
   */
  add(data) {
    return request.post(`${REPLY_PATH}/add`, data)
  },

  /**
   * 删除回复
   * @param {number} id - 回复ID
   */
  delete(id) {
    return request.delete(`${REPLY_PATH}/${id}`)
  },

  /**
   * 分页查询回复
   * @param {number} commentId - 评论ID
   * @param {number} current - 页码，默认1
   */
  page(commentId, current = 1) {
    return request.get(`${REPLY_PATH}/page`, {
      params: { commentId, current }
    })
  }
}

export default {
  strategyApi,
  strategyCommentApi,
  strategyReplyApi,
  likeApi
}
