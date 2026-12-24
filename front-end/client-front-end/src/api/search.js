/**
 * 搜索相关API
 */
import request from '@/utils/request'

const SEARCH_PATH = '/api/search'

// 搜索历史
export const searchHistoryApi = {
  /**
   * 获取搜索历史列表
   */
  getSearchHistoryList() {
    return request.get(`${SEARCH_PATH}/search-history/list`)
  },

  /**
   * 清空搜索历史
   */
  clearSearchHistory() {
    return request.delete(`${SEARCH_PATH}/search-history/clear`)
  },

  /**
   * 添加搜索历史
   * @param {string} keyword - 搜索关键词
   */
  addSearchHistory(keyword) {
    return request.post(`${SEARCH_PATH}/search-history/add`, null, {
      params: { keyword }
    })
  },

  /**
   * 获取热门搜索
   */
  getHotSearchList() {
    return request.get(`${SEARCH_PATH}/search-history/hot`)
  }
}

// ES商品搜索
export const esProductApi = {
  /**
   * 联想搜索（下拉列表）
   * @param {string} keyword - 搜索关键词
   */
  listAssociation(keyword) {
    return request.get(`${SEARCH_PATH}/es-product/list-association`, {
      params: { keyword }
    })
  },

  /**
   * 综合搜索
   * @param {Object} params
   * @param {string} params.keyword - 搜索关键词
   * @param {number} params.current - 当前页
   * @param {number} params.size - 每页数量
   */
  integrativeSearch(params) {
    return request.get(`${SEARCH_PATH}/es-product/integrative-search`, { params })
  }
}

// ES攻略搜索
export const esStrategyApi = {
  /**
   * 攻略搜索
   * @param {Object} params
   * @param {string} params.keyword - 搜索关键词
   * @param {number} params.current - 当前页
   * @param {number} params.size - 每页数量
   */
  search(params) {
    return request.get(`${SEARCH_PATH}/es-strategy/search`, { params })
  }
}

// ES用户搜索
export const esMemberApi = {
  /**
   * 用户搜索
   * @param {Object} params
   * @param {string} params.keyword - 搜索关键词
   * @param {number} params.current - 当前页
   * @param {number} params.size - 每页数量
   */
  search(params) {
    return request.get(`${SEARCH_PATH}/es-member/search`, { params })
  }
}

export default {
  searchHistoryApi,
  esProductApi,
  esStrategyApi,
  esMemberApi
}
