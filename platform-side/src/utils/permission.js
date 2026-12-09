import store from '@/store'
import { getLoginIdentity } from '@/api/systemAdmin'

const STATUS_EDIT_ROLES = ['SUPER_ADMIN', 'HOSP_ADMIN']

export function hasStatusPermission() {
  const identity = getLoginIdentity(store.getters.name, store.getters.roles)
  return STATUS_EDIT_ROLES.indexOf(identity.roleCode) > -1
}

export default {
  hasStatusPermission
}
