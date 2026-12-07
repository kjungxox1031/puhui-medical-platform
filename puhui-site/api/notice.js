import request from '@/utils/request'

const api_name = `/api/cmn/notice`

export default {

  //根据公告类型查询已发布公告（1：平台公告 2：停诊公告）
  findByType(type) {
    return request({
      url: `${api_name}/findByType/${type}`,
      method: 'get'
    })
  },

  //公告详情
  get(id) {
    return request({
      url: `${api_name}/get/${id}`,
      method: 'get'
    })
  }
}
