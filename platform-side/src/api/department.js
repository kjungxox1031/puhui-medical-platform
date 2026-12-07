import request from '@/utils/request'

export default {

  // 分页查询科室信息
  getPageList(page, limit, searchObj) {
    return request({
      url: `/admin/hosp/department/list/${page}/${limit}`,
      method: 'get',
      params: searchObj
    })
  },

  // 查询科室详情
  get(hoscode, depcode) {
    return request({
      url: `/admin/hosp/department/get/${hoscode}/${depcode}`,
      method: 'get'
    })
  },

  // 修改科室信息
  update(department) {
    return request({
      url: `/admin/hosp/department/update`,
      method: 'post',
      data: department
    })
  },

  // 查询科室医生
  getDoctors(hoscode, depcode) {
    return request({
      url: `/admin/hosp/department/doctors/${hoscode}/${depcode}`,
      method: 'get'
    })
  },

  // 查询医院科室树
  getDeptTree(hoscode) {
    return request({
      url: `/admin/hosp/department/getDeptList/${hoscode}`,
      method: 'get'
    })
  }
}
