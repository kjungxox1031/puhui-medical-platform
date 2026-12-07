import request from '@/utils/request'

const api_name = `/api/hosp/department`

export default {

  //科室导航
  getNav(hoscode) {
    return request({
      url: `${api_name}/nav/${hoscode}`,
      method: 'get'
    })
  },

  //科室详情
  getDetail(hoscode, depcode) {
    return request({
      url: `${api_name}/detail/${hoscode}/${depcode}`,
      method: 'get'
    })
  },

  //科室医生
  getDoctors(hoscode, depcode) {
    return request({
      url: `${api_name}/doctors/${hoscode}/${depcode}`,
      method: 'get'
    })
  }
}
