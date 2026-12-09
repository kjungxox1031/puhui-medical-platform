<template>
  <el-menu class="navbar" mode="horizontal">
    <hamburger :toggle-click="toggleSideBar" :is-active="sidebar.opened" class="hamburger-container"/>
    <breadcrumb />
    <el-dropdown class="avatar-container" trigger="click">
      <div class="avatar-wrapper">
        <img :src="avatarUrl" class="user-avatar" @error="onAvatarError">
        <div class="user-meta">
          <span class="user-name">{{ identity.displayName }}</span>
          <el-tag :type="identity.tagType" size="mini" effect="plain" class="user-role">{{ identity.roleName }}</el-tag>
        </div>
        <i class="el-icon-caret-bottom"/>
      </div>
      <el-dropdown-menu slot="dropdown" class="user-dropdown">
        <el-dropdown-item>
          <span style="display:block;" @click="logout">退出登录</span>
        </el-dropdown-item>
      </el-dropdown-menu>
    </el-dropdown>
  </el-menu>
</template>

<script>
import { mapGetters } from 'vuex'
import Breadcrumb from '@/components/Breadcrumb'
import Hamburger from '@/components/Hamburger'
import defaultAvatar from '@/assets/default-avatar.svg'
import { getLoginIdentity } from '@/api/systemAdmin'

export default {
  components: {
    Breadcrumb,
    Hamburger
  },
  data() {
    return {
      defaultAvatar,
      avatarError: false
    }
  },
  computed: {
    ...mapGetters([
      'sidebar',
      'avatar',
      'name',
      'roles'
    ]),
    identity() {
      return getLoginIdentity(this.name, this.roles)
    },
    avatarUrl() {
      if (this.avatarError || !this.avatar) {
        return this.defaultAvatar
      }
      return this.avatar + '?imageView2/1/w/80/h/80'
    }
  },
  methods: {
    onAvatarError() {
      this.avatarError = true
    },
    toggleSideBar() {
      this.$store.dispatch('ToggleSideBar')
    },
    logout() {
      this.$store.dispatch('LogOut').then(() => {
        location.reload() // 为了重新实例化vue-router对象 避免bug
      })
    }
  }
}
</script>

<style rel="stylesheet/scss" lang="scss" scoped>
.navbar {
  height: 50px;
  line-height: 50px;
  border-radius: 0px !important;
  .hamburger-container {
    line-height: 58px;
    height: 50px;
    float: left;
    padding: 0 10px;
  }
  .screenfull {
    position: absolute;
    right: 90px;
    top: 16px;
    color: red;
  }
  .avatar-container {
    height: 50px;
    display: inline-block;
    position: absolute;
    right: 35px;
    .avatar-wrapper {
      cursor: pointer;
      margin-top: 5px;
      position: relative;
      line-height: initial;
      display: flex;
      align-items: center;
      padding-right: 16px;
      .user-avatar {
        width: 40px;
        height: 40px;
        border-radius: 10px;
        flex-shrink: 0;
      }
      .user-meta {
        display: flex;
        flex-direction: column;
        justify-content: center;
        margin-left: 10px;
        max-width: 140px;
        .user-name {
          font-size: 13px;
          color: #303133;
          line-height: 18px;
          white-space: nowrap;
          overflow: hidden;
          text-overflow: ellipsis;
        }
        .user-role {
          align-self: flex-start;
          height: 18px;
          line-height: 16px;
          padding: 0 6px;
          margin-top: 2px;
          font-size: 12px;
        }
      }
      .el-icon-caret-bottom {
        position: absolute;
        right: 0;
        top: 22px;
        font-size: 12px;
      }
    }
  }
  .user-dropdown {
    min-width: 120px;
  }
}
</style>