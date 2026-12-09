const ADMIN_KEY = 'puhui_admin_accounts'
const ROLE_KEY = 'puhui_admin_roles'

const HOSPITAL_OPTIONS = [
  '全部医院',
  '北京协和医院',
  '中国人民解放军总医院(301医院)',
  '北京大学第一医院',
  '北京大学人民医院',
  '北京大学第三医院',
  '中国医学科学院肿瘤医院',
  '中国医学科学院阜外医院',
  '北京市海淀区同步中医骨科医院',
  '民航总医院',
  '北京中医医院顺义医院'
]

const MENU_TREE = [
  {
    id: 'dashboard',
    label: '运营看板',
    children: [
      { id: 'dashboard:index', label: '运营看板' },
      { id: 'dashboard:statistics', label: '预约统计' }
    ]
  },
  {
    id: 'order',
    label: '预约挂号管理',
    children: [
      { id: 'order:orderInfo:list', label: '预约挂号列表' }
    ]
  },
  {
    id: 'doctor',
    label: '医生管理',
    children: [
      { id: 'doctor:list', label: '医生列表' }
    ]
  },
  {
    id: 'consultation',
    label: '在线问诊管理',
    children: [
      { id: 'consultation:list', label: '问诊记录列表' }
    ]
  },
  {
    id: 'user',
    label: '用户管理',
    children: [
      { id: 'user:userInfo:list', label: '用户列表' },
      { id: 'user:userInfo:authList', label: '认证审批列表' }
    ]
  },
  {
    id: 'hospSet',
    label: '医院设置管理',
    children: [
      { id: 'hospSet:list', label: '医院设置列表' },
      { id: 'hospSet:hosp:list', label: '医院列表' },
      { id: 'hospSet:hosp:department', label: '科室信息' }
    ]
  },
  {
    id: 'cmn',
    label: '数据管理',
    children: [
      { id: 'cmn:list', label: '数据字典' },
      { id: 'cmn:notice:list', label: '公告管理' }
    ]
  },
  {
    id: 'system',
    label: '系统管理',
    children: [
      { id: 'system:admin:list', label: '管理员列表' },
      { id: 'system:role:list', label: '角色管理' }
    ]
  }
]

const DEFAULT_ROLES = [
  {
    id: 'R001',
    roleName: '超级管理员',
    roleCode: 'SUPER_ADMIN',
    dataScope: '全部数据',
    status: 1,
    remark: '平台内置角色，拥有全部菜单与数据权限',
    createTime: '2024-01-01 09:00:00',
    permissions: ['dashboard', 'order', 'doctor', 'consultation', 'user', 'hospSet', 'cmn', 'system']
  },
  {
    id: 'R002',
    roleName: '医院管理员',
    roleCode: 'HOSP_ADMIN',
    dataScope: '本医院数据',
    status: 1,
    remark: '负责本院挂号、医生、排班等业务管理',
    createTime: '2024-03-12 10:20:00',
    permissions: ['dashboard', 'order', 'doctor', 'consultation', 'hospSet']
  },
  {
    id: 'R003',
    roleName: '挂号员',
    roleCode: 'REGISTRAR',
    dataScope: '本医院数据',
    status: 1,
    remark: '负责窗口挂号、退号、号源核对',
    createTime: '2024-05-08 14:35:00',
    permissions: ['order', 'user']
  },
  {
    id: 'R004',
    roleName: '医生',
    roleCode: 'DOCTOR',
    dataScope: '本人数据',
    status: 1,
    remark: '查看本人排班与问诊记录',
    createTime: '2024-06-18 16:10:00',
    permissions: ['consultation', 'doctor']
  },
  {
    id: 'R005',
    roleName: '财务人员',
    roleCode: 'FINANCE',
    dataScope: '本医院数据',
    status: 1,
    remark: '核对预约缴费与退费流水',
    createTime: '2024-08-20 11:05:00',
    permissions: ['dashboard', 'order']
  }
]

const DEFAULT_ADMINS = [
  {
    id: 'A001',
    username: 'admin',
    realName: '平台管理员',
    password: '123456',
    roleCode: 'SUPER_ADMIN',
    roleName: '超级管理员',
    hospital: '全部医院',
    phone: '13800000001',
    status: 1,
    lastLoginTime: '2026-12-08 09:12:30',
    createTime: '2024-01-01 09:00:00',
    remark: '平台内置账号，不可删除'
  },
  {
    id: 'A002',
    username: 'xiehe_admin',
    realName: '王建国',
    password: '123456',
    roleCode: 'HOSP_ADMIN',
    roleName: '医院管理员',
    hospital: '北京协和医院',
    phone: '13800000002',
    status: 1,
    lastLoginTime: '2026-12-07 17:40:12',
    createTime: '2024-03-12 10:30:00',
    remark: '协和医院业务负责人'
  },
  {
    id: 'A003',
    username: 'xiehe_reg01',
    realName: '李静',
    password: '123456',
    roleCode: 'REGISTRAR',
    roleName: '挂号员',
    hospital: '北京协和医院',
    phone: '13800000003',
    status: 1,
    lastLoginTime: '2026-12-08 08:05:44',
    createTime: '2024-05-08 14:40:00',
    remark: '门诊一层挂号窗口'
  },
  {
    id: 'A004',
    username: 'xiehe_reg02',
    realName: '赵鹏',
    password: '123456',
    roleCode: 'REGISTRAR',
    roleName: '挂号员',
    hospital: '北京协和医院',
    phone: '13800000004',
    status: 1,
    lastLoginTime: '2026-12-06 15:22:10',
    createTime: '2024-05-08 14:45:00',
    remark: '门诊二层挂号窗口'
  },
  {
    id: 'A005',
    username: '301_admin',
    realName: '陈志强',
    password: '123456',
    roleCode: 'HOSP_ADMIN',
    roleName: '医院管理员',
    hospital: '中国人民解放军总医院(301医院)',
    phone: '13800000005',
    status: 1,
    lastLoginTime: '2026-12-05 09:33:27',
    createTime: '2024-04-02 09:15:00',
    remark: '301医院业务负责人'
  },
  {
    id: 'A006',
    username: 'doctor_zhang',
    realName: '张海涛',
    password: '123456',
    roleCode: 'DOCTOR',
    roleName: '医生',
    hospital: '北京大学第一医院',
    phone: '13800000006',
    status: 1,
    lastLoginTime: '2026-12-08 07:50:08',
    createTime: '2024-06-18 16:15:00',
    remark: '心内科门诊医生'
  },
  {
    id: 'A007',
    username: 'finance_01',
    realName: '孙丽娜',
    password: '123456',
    roleCode: 'FINANCE',
    roleName: '财务人员',
    hospital: '北京大学人民医院',
    phone: '13800000007',
    status: 1,
    lastLoginTime: '2026-12-04 18:10:02',
    createTime: '2024-08-20 11:10:00',
    remark: '负责退费核对'
  },
  {
    id: 'A008',
    username: 'fuwai_reg',
    realName: '周晓峰',
    password: '123456',
    roleCode: 'REGISTRAR',
    roleName: '挂号员',
    hospital: '中国医学科学院阜外医院',
    phone: '13800000008',
    status: 0,
    lastLoginTime: '2026-09-30 10:41:15',
    createTime: '2024-09-10 08:40:00',
    remark: '已调岗，账号停用'
  }
]

const STATUS_TEXT = {
  1: '启用',
  0: '停用'
}

const ROLE_TAG_TYPE = {
  SUPER_ADMIN: 'danger',
  HOSP_ADMIN: 'warning',
  REGISTRAR: '',
  DOCTOR: 'success',
  FINANCE: 'info'
}

const ROLE_FALLBACK = {
  admin: { roleName: '超级管理员', roleCode: 'SUPER_ADMIN' },
  editor: { roleName: '运营专员', roleCode: 'EDITOR' }
}

/**
 * 解析当前登录人的身份信息：真实姓名、角色名称、角色标识
 * 优先匹配管理员账号库，未匹配到则按登录返回的角色兜底
 */
export function getLoginIdentity(username, roles) {
  const admins = read(ADMIN_KEY, DEFAULT_ADMINS)
  const matched = admins.find(item => item.username === username)
  if (matched) {
    return {
      username: matched.username,
      displayName: matched.realName || matched.username,
      roleName: matched.roleName || '普通用户',
      roleCode: matched.roleCode,
      hospital: matched.hospital || '',
      tagType: ROLE_TAG_TYPE[matched.roleCode] || 'info'
    }
  }
  const roleCode = (roles && roles.length > 0 ? roles[0] : '') || ''
  const fallback = ROLE_FALLBACK[roleCode] || { roleName: '平台用户', roleCode: roleCode.toUpperCase() }
  return {
    username: username || '未登录',
    displayName: username || '未登录',
    roleName: fallback.roleName,
    roleCode: fallback.roleCode,
    hospital: '',
    tagType: ROLE_TAG_TYPE[fallback.roleCode] || 'info'
  }
}

function read(key, defaults) {
  const text = window.localStorage.getItem(key)
  if (!text) {
    window.localStorage.setItem(key, JSON.stringify(defaults))
    return JSON.parse(JSON.stringify(defaults))
  }
  try {
    return JSON.parse(text)
  } catch (e) {
    window.localStorage.setItem(key, JSON.stringify(defaults))
    return JSON.parse(JSON.stringify(defaults))
  }
}

function write(key, value) {
  window.localStorage.setItem(key, JSON.stringify(value))
}

function now() {
  const date = new Date()
  const pad = num => (num < 10 ? '0' + num : '' + num)
  return date.getFullYear() + '-' + pad(date.getMonth() + 1) + '-' + pad(date.getDate()) +
    ' ' + pad(date.getHours()) + ':' + pad(date.getMinutes()) + ':' + pad(date.getSeconds())
}

function nextId(list, prefix) {
  let max = 0
  list.forEach(item => {
    const num = parseInt(('' + item.id).replace(prefix, ''), 10)
    if (!isNaN(num) && num > max) {
      max = num
    }
  })
  const next = max + 1
  let text = '' + next
  while (text.length < 3) {
    text = '0' + text
  }
  return prefix + text
}

function success(data) {
  return new Promise(resolve => {
    setTimeout(() => {
      resolve({ code: 200, message: '成功', data: data })
    }, 200)
  })
}

function fail(message) {
  return new Promise((resolve, reject) => {
    setTimeout(() => {
      reject({ code: 500, message: message })
    }, 200)
  })
}

function pageOf(list, page, limit) {
  const start = (page - 1) * limit
  return {
    records: list.slice(start, start + limit),
    total: list.length,
    size: limit,
    current: page,
    pages: Math.ceil(list.length / limit)
  }
}

function matchKeyword(admin, keyword) {
  if (!keyword) {
    return true
  }
  const text = keyword.trim()
  return admin.username.indexOf(text) > -1 ||
    admin.realName.indexOf(text) > -1 ||
    admin.phone.indexOf(text) > -1
}

export default {

  getHospitalOptions() {
    return success(HOSPITAL_OPTIONS)
  },

  getMenuTree() {
    return success(MENU_TREE)
  },

  getRoleOptions() {
    const roles = read(ROLE_KEY, DEFAULT_ROLES)
    return success(roles.map(item => ({
      roleCode: item.roleCode,
      roleName: item.roleName,
      status: item.status
    })))
  },

  getPageList(page, limit, searchObj) {
    const admins = read(ADMIN_KEY, DEFAULT_ADMINS)
    const keyword = searchObj.keyword
    const roleCode = searchObj.roleCode
    const status = searchObj.status
    const filtered = admins.filter(item => {
      let matched = matchKeyword(item, keyword)
      if (matched && roleCode) {
        matched = item.roleCode === roleCode
      }
      if (matched && status !== undefined && status !== null && status !== '') {
        matched = item.status === status
      }
      return matched
    })
    filtered.forEach(item => {
      item.statusString = STATUS_TEXT[item.status]
    })
    return success(pageOf(filtered, page, limit))
  },

  saveAdmin(admin) {
    const admins = read(ADMIN_KEY, DEFAULT_ADMINS)
    const exists = admins.some(item => item.username === admin.username)
    if (exists) {
      return fail('登录账号「' + admin.username + '」已存在')
    }
    const roles = read(ROLE_KEY, DEFAULT_ROLES)
    const role = roles.find(item => item.roleCode === admin.roleCode)
    const target = Object.assign({}, admin, {
      id: nextId(admins, 'A'),
      roleName: role ? role.roleName : '',
      password: admin.password || '123456',
      lastLoginTime: '从未登录',
      createTime: now()
    })
    admins.push(target)
    write(ADMIN_KEY, admins)
    return success(target)
  },

  updateAdmin(admin) {
    const admins = read(ADMIN_KEY, DEFAULT_ADMINS)
    const roles = read(ROLE_KEY, DEFAULT_ROLES)
    const role = roles.find(item => item.roleCode === admin.roleCode)
    const index = admins.findIndex(item => item.id === admin.id)
    if (index === -1) {
      return fail('账号不存在')
    }
    admins[index] = Object.assign({}, admins[index], admin, {
      roleName: role ? role.roleName : admins[index].roleName
    })
    write(ADMIN_KEY, admins)
    return success(admins[index])
  },

  deleteAdmin(id) {
    const admins = read(ADMIN_KEY, DEFAULT_ADMINS)
    const index = admins.findIndex(item => item.id === id)
    if (index === -1) {
      return fail('账号不存在')
    }
    if (admins[index].username === 'admin') {
      return fail('平台内置超级管理员账号不允许删除')
    }
    admins.splice(index, 1)
    write(ADMIN_KEY, admins)
    return success(true)
  },

  resetPassword(id) {
    const admins = read(ADMIN_KEY, DEFAULT_ADMINS)
    const index = admins.findIndex(item => item.id === id)
    if (index === -1) {
      return fail('账号不存在')
    }
    admins[index].password = '123456'
    write(ADMIN_KEY, admins)
    return success(true)
  },

  lock(id, status) {
    const admins = read(ADMIN_KEY, DEFAULT_ADMINS)
    const index = admins.findIndex(item => item.id === id)
    if (index === -1) {
      return fail('账号不存在')
    }
    if (admins[index].username === 'admin' && status === 0) {
      return fail('平台内置超级管理员账号不允许停用')
    }
    admins[index].status = status
    write(ADMIN_KEY, admins)
    return success(true)
  },

  getRolePageList(page, limit, searchObj) {
    const roles = read(ROLE_KEY, DEFAULT_ROLES)
    const keyword = searchObj.keyword
    const filtered = roles.filter(item => {
      if (!keyword) {
        return true
      }
      const text = keyword.trim()
      return item.roleName.indexOf(text) > -1 || item.roleCode.indexOf(text) > -1
    })
    filtered.forEach(item => {
      item.statusString = STATUS_TEXT[item.status]
    })
    return success(pageOf(filtered, page, limit))
  },

  saveRole(role) {
    const roles = read(ROLE_KEY, DEFAULT_ROLES)
    const exists = roles.some(item => item.roleCode === role.roleCode)
    if (exists) {
      return fail('角色标识「' + role.roleCode + '」已存在')
    }
    const target = Object.assign({}, role, {
      id: nextId(roles, 'R'),
      status: role.status === undefined ? 1 : role.status,
      createTime: now()
    })
    roles.push(target)
    write(ROLE_KEY, roles)
    return success(target)
  },

  updateRole(role) {
    const roles = read(ROLE_KEY, DEFAULT_ROLES)
    const index = roles.findIndex(item => item.id === role.id)
    if (index === -1) {
      return fail('角色不存在')
    }
    roles[index] = Object.assign({}, roles[index], role)
    write(ROLE_KEY, roles)
    return success(roles[index])
  },

  deleteRole(id) {
    const roles = read(ROLE_KEY, DEFAULT_ROLES)
    const index = roles.findIndex(item => item.id === id)
    if (index === -1) {
      return fail('角色不存在')
    }
    if (roles[index].roleCode === 'SUPER_ADMIN') {
      return fail('超级管理员角色不允许删除')
    }
    const admins = read(ADMIN_KEY, DEFAULT_ADMINS)
    const used = admins.some(item => item.roleCode === roles[index].roleCode)
    if (used) {
      return fail('该角色下存在管理员账号，请先调整账号角色')
    }
    roles.splice(index, 1)
    write(ROLE_KEY, roles)
    return success(true)
  },

  lockRole(id, status) {
    const roles = read(ROLE_KEY, DEFAULT_ROLES)
    const index = roles.findIndex(item => item.id === id)
    if (index === -1) {
      return fail('角色不存在')
    }
    if (roles[index].roleCode === 'SUPER_ADMIN' && status === 0) {
      return fail('超级管理员角色不允许停用')
    }
    roles[index].status = status
    write(ROLE_KEY, roles)
    return success(true)
  }
}
