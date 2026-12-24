/**
 * 专题相关API
 */
import request from '@/utils/request'

const SUBJECT_PATH = '/api/pms/subject'
const PRODUCT_PATH = '/api/pms/product'

export const subjectApi = {
  /**
   * 获取当前专题
   */
  getCurrentSubject() {
    return request.get(`${SUBJECT_PATH}/get-current-subject`)
  },

  /**
   * 根据id获取专题
   * @param {number} id - 专题ID
   */
  getById(id) {
    return request.get(`${SUBJECT_PATH}/get-by-id/${id}`)
  },

  /**
   * 获取专题商品（按分类ID）
   * @param {number} current - 当前页码
   * @param {number} categoryId - 分类ID
   * @param {number} subjectId - 专题ID
   */
  getSubjectProductByCategoryId(current, categoryId, subjectId) {
    return request.get(`${PRODUCT_PATH}/page-subject-product-by-category-id`, {
      params: { current, categoryId, subjectId }
    })
  }
}
