/**
 * 运费模板相关API
 */
import request from '@/utils/request'

const OMS_PATH = '/api/oms'

export const freightApi = {
  /**
   * 根据id查询运费模板详情
   * @param {number} id - 运费模板ID
   */
  getById(id) {
    return request.get(`${OMS_PATH}/freight/get-by-id/${id}`)
  },

  /**
   * 根据ids批量查询运费模板
   * @param {number[]} ids - 运费模板ID列表
   */
  listByIds(ids) {
    return request.get(`${OMS_PATH}/freight/list-by-ids`, { params: { ids: ids.join(',') } })
  }
}
