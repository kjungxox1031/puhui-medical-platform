import request from '@/utils/request'

const api_name = '/admin/cmn/notice'

export default {

  // 公告分页列表
  getPageList(page, limit, searchObj) {
    return request({
      url: `${api_name}/list/${page}/${limit}`,
      method: 'get',
      params: searchObj
    })
  },

  // 新增公告
  save(notice) {
    return request({
      url: `${api_name}/save`,
      method: 'post',
      data: notice
    })
  },

  // 修改公告
  update(notice) {
    return request({
      url: `${api_name}/update`,
      method: 'put',
      data: notice
    })
  },

  // 删除公告
  remove(id) {
    return request({
      url: `${api_name}/remove/${id}`,
      method: 'delete'
    })
  },

  // 发布/取消发布
  publish(id, status) {
    return request({
      url: `${api_name}/publish/${id}/${status}`,
      method: 'get'
    })
  },

  // 公告详情
  get(id) {
    return request({
      url: `${api_name}/get/${id}`,
      method: 'get'
    })
  }
}
