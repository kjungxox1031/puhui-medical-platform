import axios from 'axios'
import {MessageBox, Message} from 'element-ui'
import cookie from 'js-cookie'

// 创建axios实例
// baseURL 留空表示同源：请求 /api/xxx 由 Nginx 反代到网关
const service = axios.create({
  baseURL: '',
  timeout: 15000 // 请求超时时间
})
// http request 拦截器
service.interceptors.request.use(
  config => {
    //判断cookie是否有token值
    if (cookie.get('token')) {
      //token值放到cookie里面
      config.headers['token'] = cookie.get('token')
    }
    return config
  },
  err => {
    return Promise.reject(err)
  })
// http response 拦截器
service.interceptors.response.use(
  response => {
    //状态码是208
    if (response.data.code === 208) {
      //弹出登录输入框
      loginEvent.$emit('loginDialogEvent')
      return
    } else {
      if (response.data.code !== 200) {
        Message({
          message: response.data.message,
          type: 'error',
          duration: 5 * 1000
        })
        return Promise.reject(response.data)
      } else {
        return response.data
      }
    }
  },
  error => {
    if (error.response) {
      return Promise.reject(error.response.data || error.response)
    }
    Message({
      message: '无法连接服务器 ' + (error.config ? error.config.baseURL : '') + '，请检查网关是否启动',
      type: 'error',
      duration: 5 * 1000
    })
    return Promise.reject(error)
  })
export default service
