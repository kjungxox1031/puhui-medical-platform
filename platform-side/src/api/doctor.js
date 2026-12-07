import request from '@/utils/request'

export default {

  // 分页查询医生信息
  getPageList(page, limit, searchObj) {
    return request({
      url: `/admin/hosp/doctor/list/${page}/${limit}`,
      method: 'get',
      params: searchObj
    })
  },

  // 查询医生详情
  getById(id) {
    return request({
      url: `/admin/hosp/doctor/get/${id}`,
      method: 'get'
    })
  },

  // 新增医生
  save(doctor) {
    return request({
      url: `/admin/hosp/doctor/save`,
      method: 'post',
      data: doctor
    })
  },

  // 修改医生信息
  update(doctor) {
    return request({
      url: `/admin/hosp/doctor/update`,
      method: 'post',
      data: doctor
    })
  },

  // 修改医生状态
  updateStatus(id, status) {
    return request({
      url: `/admin/hosp/doctor/updateStatus/${id}/${status}`,
      method: 'get'
    })
  },

  // 删除医生
  remove(id) {
    return request({
      url: `/admin/hosp/doctor/remove/${id}`,
      method: 'delete'
    })
  },

  // 查询科室医生列表
  getDeptDoctors(hoscode, depcode) {
    return request({
      url: `/admin/hosp/doctor/deptList/${hoscode}/${depcode}`,
      method: 'get'
    })
  }
}
