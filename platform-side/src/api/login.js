import request from '@/utils/request'

export function login(username, password) {
  return request({
    url: '/api/user/admin/login',
    method: 'post',
    data: {
      username,
      password
    }
  })
}

export function getInfo(token) {
  return request({
    url: '/api/user/admin/info',
    method: 'get',
    params: { token }
  })
}

export function logout() {
  return request({
    url: '/api/user/admin/logout',
    method: 'post'
  })
}
