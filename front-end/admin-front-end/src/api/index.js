import request from '@/utils/request'

const C = '/api/crm'
const P = '/api/pms'
const O = '/api/oms'
const S = '/api/sms'
const SE = '/api/search'
const A = '/api/ai'

const uploadConfig = { headers: { 'Content-Type': 'multipart/form-data' }, timeout: 60000 }

export const adminApi = {
  captcha: () => request.get(`${C}/admin/captcha`, { silent: true }),
  login: (data) => request.post(`${C}/admin/login`, data, { silent: true }),
  logout: () => request.post(`${C}/admin/logout`),
  current: () => request.get(`${C}/admin/current`),
  page: (params) => request.get(`${C}/admin/page`, { params }),
  add: (data) => request.post(`${C}/admin/add`, data),
  update: (data) => request.put(`${C}/admin/update`, data),
  remove: (id) => request.delete(`${C}/admin/delete/${id}`),
  changePassword: (data) => request.post(`${C}/admin/change-password`, data),
  resetPassword: (id, newPassword) => request.post(`${C}/admin/reset-password/${id}`, null, { params: { newPassword } })
}

export const memberApi = {
  listAll: () => request.get(`${C}/member/list-all`),
  getOne: (id) => request.get(`${C}/member/get-one-by-id/${id}`),
  updatePoints: (id, points) => request.put(`${C}/member/update-points`, null, { params: { id, points } }),
  addPoints: (id, points) => request.put(`${C}/member/add-points`, null, { params: { id, points } })
}

export const strategyApi = {
  page: (params) => request.get(`${C}/strategy/admin/page`, { params }),
  audit: (id, status, violationReason) => request.put(`${C}/strategy/admin/audit`, null, { params: { id, status, violationReason } }),
  remove: (ids) => request.delete(`${C}/strategy/admin/remove`, { data: ids }),
  detail: (id) => request.get(`${C}/strategy/get-one/${id}`)
}

export const productApi = {
  page: (params) => request.get(`${P}/product/page`, { params }),
  detail: (id) => request.get(`${P}/product/get-detail-by-id/${id}`),
  save: (data) => request.post(`${P}/product/save`, data),
  update: (data) => request.put(`${P}/product/update-by-id`, data),
  remove: (ids) => request.delete(`${P}/product/remove-batch-by-ids`, { data: ids }),
  toggleStatus: (ids) => request.put(`${P}/product/update-batch-status`, ids),
  toggleNew: (ids) => request.put(`${P}/product/update-batch-new-status`, ids),
  toggleRecommend: (ids) => request.put(`${P}/product/update-batch-recommend-status`, ids),
  togglePreview: (ids) => request.put(`${P}/product/update-batch-preview-status`, ids),
  upload: (file) => {
    const fd = new FormData()
    fd.append('file', file)
    return request.post(`${P}/product/upload`, fd, uploadConfig)
  },
  removeFile: (url) => request.delete(`${P}/product/remove-file`, { params: { url } })
}

export const categoryApi = {
  tree: () => request.get(`${P}/category/list-tree`),
  page: (params) => request.get(`${P}/category/page`, { params }),
  save: (data) => request.post(`${P}/category/save`, data),
  update: (data) => request.put(`${P}/category/update-by-id`, data),
  remove: (ids) => request.delete(`${P}/category/remove-batch-by-ids`, { data: ids }),
  toggleStatus: (ids) => request.put(`${P}/category/update-batch-status`, ids),
  toggleNav: (ids) => request.put(`${P}/category/update-batch-navigation`, ids),
  uploadIcon: (file) => {
    const fd = new FormData()
    fd.append('file', file)
    return request.post(`${P}/category/upload-icon`, fd, uploadConfig)
  }
}

export const brandApi = {
  page: (params) => request.get(`${P}/brand/page`, { params }),
  list: () => request.get(`${P}/brand/list`, { params: { current: 1, size: 100 } }),
  detail: (id) => request.get(`${P}/brand/get-by-id/${id}`),
  save: (data) => request.post(`${P}/brand/save`, data),
  update: (data) => request.put(`${P}/brand/update-by-id`, data),
  remove: (ids) => request.delete(`${P}/brand/remove-batch-by-ids`, { data: ids }),
  toggleStatus: (ids) => request.put(`${P}/brand/update-batch-status`, ids),
  uploadLogo: (file) => {
    const fd = new FormData()
    fd.append('file', file)
    return request.post(`${P}/brand/upload-logo`, fd, uploadConfig)
  }
}

export const subjectApi = {
  page: (params) => request.get(`${P}/subject/page`, { params }),
  save: (data) => request.post(`${P}/subject/save`, data),
  update: (data) => request.put(`${P}/subject/update-by-id`, data),
  remove: (ids) => request.delete(`${P}/subject/remove-batch-by-ids`, { data: ids }),
  toggleLoad: (id) => request.put(`${P}/subject/load-or-unload/${id}`),
  productIds: (id) => request.get(`${P}/subject-product-relation/list-product-ids-by-subject-id/${id}`),
  saveRelations: (list) => request.post(`${P}/subject-product-relation/save-batch`, list),
  removeRelations: (productIds) => request.delete(`${P}/subject-product-relation/remove-batch-by-product-ids`, { data: productIds })
}

export const attributeApi = {
  page: (params) => request.get(`${P}/attribute/page`, { params }),
  groups: () => request.get(`${P}/attribute-group/list-with-attribute`),
  save: (data) => request.post(`${P}/attribute/save`, data),
  update: (data) => request.put(`${P}/attribute/update-by-id`, data),
  remove: (ids) => request.delete(`${P}/attribute/remove-batch-by-ids`, { data: ids })
}

export const skuApi = {
  list: (productId) => request.get(`${P}/sku-stock/list-by-product-id`, { params: { productId } }),
  saveBatch: (list) => request.post(`${P}/sku-stock/save-batch`, list),
  updateBatch: (list) => request.put(`${P}/sku-stock/update-batch`, list),
  removeByProducts: (productIds) => request.delete(`${P}/sku-stock/remove-batch-by-product-ids`, { data: productIds })
}

export const discussionApi = {
  page: (params) => request.get(`${P}/discussion/page`, { params }),
  remove: (id) => request.delete(`${P}/discussion/remove-by-id/${id}`)
}

export const orderApi = {
  page: (params) => request.get(`${O}/order/admin-page`, { params }),
  stats: () => request.get(`${O}/order/count-stats`),
  detail: (id) => request.get(`${O}/order/get-by-id/${id}`),
  update: (data) => request.put(`${O}/order/update`, data),
  delivery: (list) => request.post(`${O}/order/delivery-batch`, list),
  close: (ids) => request.put(`${O}/order/close-batch`, ids),
  remove: (ids) => request.delete(`${O}/order/remove-by-id-batch`, { data: ids })
}

export const orderReturnApi = {
  page: (params) => request.get(`${O}/order-return/page`, { params }),
  approve: (orderReturnId) => request.post(`${O}/order-return/approve`, null, { params: { orderReturnId } }),
  reject: (orderReturnId, rejectReason) => request.post(`${O}/order-return/reject`, null, { params: { orderReturnId, rejectReason } }),
  updateStatus: (data) => request.put(`${O}/order-return/update-status`, data),
  remove: (ids) => request.delete(`${O}/order-return/remove-batch`, { data: ids })
}

export const freightApi = {
  page: (params) => request.get(`${O}/freight/page`, { params }),
  save: (data) => request.post(`${O}/freight/save`, data),
  update: (data) => request.put(`${O}/freight/update`, data),
  remove: (id) => request.delete(`${O}/freight/remove/${id}`),
  updateStatus: (id, status) => request.put(`${O}/freight/update-status/${id}`, null, { params: { status } })
}

export const originApi = {
  list: () => request.get(`${O}/origin/list`),
  save: (data) => request.post(`${O}/origin/addOrModify`, null, { params: data }),
  remove: (id) => request.delete(`${O}/origin/remove-by-id`, { params: { id } })
}

export const couponApi = {
  page: (params) => request.get(`${S}/coupon/page`, { params }),
  save: (data) => request.post(`${S}/coupon/save`, data),
  update: (data) => request.put(`${S}/coupon/update-by-id`, data),
  remove: (ids) => request.delete(`${S}/coupon/remove-batch-by-ids`, { data: ids })
}

export const flashApi = {
  promotionPage: (params) => request.get(`${S}/flash-promotion/page`, { params }),
  promotionSave: (data) => request.post(`${S}/flash-promotion/save`, data),
  promotionUpdate: (data) => request.put(`${S}/flash-promotion/update-by-id`, data),
  promotionRemove: (ids) => request.delete(`${S}/flash-promotion/remove-batch-by-ids`, { data: ids }),
  promotionToggle: (ids) => request.put(`${S}/flash-promotion/update-batch-status-by-ids`, ids),
  sessionList: () => request.get(`${S}/flash-promotion-session/list`),
  sessionSave: (data) => request.post(`${S}/flash-promotion-session/save`, data),
  sessionUpdate: (data) => request.put(`${S}/flash-promotion-session/update-by-id`, data),
  sessionRemove: (id) => request.delete(`${S}/flash-promotion-session/remove-by-id`, { params: { id } }),
  sessionToggle: (ids) => request.put(`${S}/flash-promotion-session/update-batch-status-by-ids`, ids),
  relationPage: (params) => request.get(`${S}/flash-product-relation/page`, { params }),
  relationSave: (list) => request.post(`${S}/flash-product-relation/save-batch`, list),
  relationUpdate: (data) => request.put(`${S}/flash-product-relation/update-by-id`, data),
  relationRemove: (ids) => request.delete(`${S}/flash-product-relation/remove-batch-by-ids`, { data: ids })
}

export const promotionApi = {
  fullReductionList: (productId) => request.get(`${S}/full-reduction/list-by-product-id`, { params: { productId } }),
  fullReductionSave: (list) => request.post(`${S}/full-reduction/save-batch`, list),
  fullReductionRemove: (productIds) => request.delete(`${S}/full-reduction/remove-batch-by-product-ids`, { data: productIds }),
  ladderList: (productId) => request.get(`${S}/ladder/list-by-product-id`, { params: { productId } }),
  ladderSave: (list) => request.post(`${S}/ladder/save-batch`, list),
  ladderRemove: (productIds) => request.delete(`${S}/ladder/remove-batch-by-product-ids`, { data: productIds })
}

export const pointsApi = {
  list: () => request.get(`${S}/points-setting/list`),
  save: (data) => request.post(`${S}/points-setting/save`, data),
  update: (data) => request.post(`${S}/points-setting/update-by-id`, data),
  remove: (id) => request.delete(`${S}/points-setting/remove-by-id/${id}`)
}

export const searchApi = {
  esProductImport: () => request.post(`${SE}/es-product/import`),
  esProductClear: () => request.delete(`${SE}/es-product/remove-all`),
  esStrategyImport: () => request.post(`${SE}/es-strategy/import`),
  esStrategyClear: () => request.delete(`${SE}/es-strategy/remove-all`),
  esMemberImport: () => request.post(`${SE}/es-member/import`),
  esMemberClear: () => request.delete(`${SE}/es-member/remove-all`),
  knowledgeSync: () => request.post(`${A}/ai-customer-service/knowledge/sync`)
}
