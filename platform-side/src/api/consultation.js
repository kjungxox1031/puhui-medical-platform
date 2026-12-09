import request from '@/utils/request'

export default {

  // 分页查询问诊记录
  getPageList(page, limit, searchObj) {
    return request({
      url: `/admin/hosp/consultation/list/${page}/${limit}`,
      method: 'get',
      params: searchObj
    })
  },

  // 查询问诊详情
  getById(id) {
    return request({
      url: `/admin/hosp/consultation/get/${id}`,
      method: 'get'
    })
  },

  // 新增问诊单
  save(consultation) {
    return request({
      url: `/admin/hosp/consultation/save`,
      method: 'post',
      data: consultation
    })
  },

  // 医生回复问诊
  reply(id, reply) {
    return request({
      url: `/admin/hosp/consultation/reply`,
      method: 'post',
      params: { id, reply }
    })
  },

  // 接诊
  accept(id) {
    return request({
      url: `/admin/hosp/consultation/accept/${id}`,
      method: 'get'
    })
  },

  // 待接诊数量
  pendingCount() {
    return request({
      url: `/admin/hosp/consultation/pendingCount`,
      method: 'get'
    })
  },

  // 完成问诊
  complete(id) {
    return request({
      url: `/admin/hosp/consultation/complete/${id}`,
      method: 'get'
    })
  },

  // 取消问诊
  cancel(id, cancelReason) {
    return request({
      url: `/admin/hosp/consultation/cancel`,
      method: 'post',
      params: { id, cancelReason }
    })
  },

  // 删除问诊记录
  remove(id) {
    return request({
      url: `/admin/hosp/consultation/remove/${id}`,
      method: 'delete'
    })
  }
}
