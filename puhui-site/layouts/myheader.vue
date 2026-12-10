<template>
  <div class="header-container">
    <div class="wrapper">
      <!-- logo -->
      <div class="left-wrapper v-link selected" @click="goHome">
        <img style="width: 28px; height: 28px" src="~/assets/images/logo.png">
        <span class="text">普惠医疗挂号平台</span>
      </div>
      <!-- 搜索框 -->
      <div class="search-wrapper">
        <div class="hospital-search animation-show">
          <el-autocomplete
            class="search-input small"
            prefix-icon="el-icon-search"
            v-model="state"
            :fetch-suggestions="querySearchAsync"
            placeholder="请输入新闻、医生、科室等关键词"
            @select="handleSelect"
            @keyup.enter.native="searchHospital"
          >
            <span slot="suffix" class="search-btn v-link highlight clickable selected"
                  @click="searchHospital">搜索 </span>
          </el-autocomplete>
        </div>
      </div>
      <!-- 右侧 -->
      <div class="right-wrapper">
        <span v-if="name == ''" class="v-link clickable" @click="showLogin()" id="loginDialog">登录/注册</span>

        <el-dropdown v-if="name != ''" @command="loginMenu">
              <span class="el-dropdown-link">
                {{ name }}<i class="el-icon-arrow-down el-icon--right"></i>
              </span>
          <el-dropdown-menu class="user-name-wrapper" slot="dropdown">
            <el-dropdown-item command="/user">实名认证</el-dropdown-item>
            <el-dropdown-item command="/order">挂号订单</el-dropdown-item>
            <el-dropdown-item command="/patient">就诊人管理</el-dropdown-item>
            <el-dropdown-item command="/logout" divided>退出登录</el-dropdown-item>
          </el-dropdown-menu>
        </el-dropdown>
      </div>
    </div>
    <!-- 登录弹出层 -->
    <el-dialog :visible.sync="dialogUserFormVisible" style="text-align: left;" top="50px" :append-to-body="true"
               custom-class="legacy-app" width="960px" @close="closeDialog()">
      <div class="container">

        <!-- 手机登录 #start -->
        <div class="operate-view" v-if="dialogAtrr.showLoginType === 'phone'">
          <div class="wrapper" style="width: 100%">
            <div class="mobile-wrapper" style="position: static;width: 70%">
              <span class="title">{{ dialogAtrr.labelTips }}</span>
              <el-form>
                <el-form-item>
                  <el-input v-model="dialogAtrr.inputValue" :placeholder="dialogAtrr.placeholder"
                            :maxlength="dialogAtrr.maxlength" class="input v-input">
                    <span slot="suffix" class="sendText v-link"
                          v-if="dialogAtrr.second > 0">{{ dialogAtrr.second }}s </span>
                    <span slot="suffix" class="sendText v-link highlight clickable selected"
                          v-if="dialogAtrr.second == 0" @click="getCodeFun()">重新发送 </span>
                  </el-input>
                </el-form-item>
              </el-form>
              <div class="send-button v-button" @click="btnClick()"> {{ dialogAtrr.loginBtn }}</div>
            </div>
            <div class="bottom">
              <div class="wechat-wrapper" @click="weixinLogin()"><span
                class="iconfont icon">&#xe63c;</span></div>
              <span class="third-text"> 微信扫码登录 </span>
            </div>
          </div>
        </div>
        <!-- 手机登录 #end -->

        <!-- 微信登录 #start -->
        <div class="operate-view" v-if="dialogAtrr.showLoginType === 'weixin'">
          <div class="wrapper wechat" style="height: 400px">
            <div>
              <div id="weixinLogin"></div>
            </div>
            <div class="bottom wechat" style="margin-top: -80px;">
              <div class="phone-container">
                <div class="phone-wrapper" @click="phoneLogin()"><span
                  class="iconfont icon"></span></div>
                <span class="third-text"> 手机短信验证码登录 </span></div>
            </div>
          </div>
        </div>
        <!-- 微信登录 #end -->

        <div class="info-wrapper">
          <div class="code-wrapper">
            <div class="wechat-code-wrapper">
              <img :src="qrImg" class="code-img" alt="公众号二维码">
              <div class="code-text"><span class="iconfont icon"></span>微信扫一扫关注</div>
              <div class="code-text">“快速预约挂号”</div>
            </div>
          </div>
          <div class="slogan">
            <div>普惠医疗官方指定平台</div>
            <div>快速挂号 安全放心</div>
          </div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>
<script>
  import cookie from 'js-cookie'
  import Vue from 'vue'

  import userInfoApi from '@/api/userInfo'
  import smsApi from '@/api/msm'
  import hospitalApi from '@/api/hosp'
  import weixinApi from '@/api/weixin'

  const defaultDialogAtrr = {
    showLoginType: 'phone', // 控制手机登录与微信登录切换

    labelTips: '手机号码', // 输入框提示

    inputValue: '', // 输入框绑定对象
    placeholder: '请输入您的手机号', // 输入框placeholder
    maxlength: 11, // 输入框长度控制

    loginBtn: '获取验证码', // 登录按钮或获取验证码按钮文本

    sending: true,      // 是否可以发送验证码
    second: -1,        // 倒计时间  second>0 : 显示倒计时 second=0 ：重新发送 second=-1 ：什么都不显示
    clearSmsTime: null  // 倒计时定时任务引用 关闭登录层清除定时任务
  }
  export default {
    data() {
      return {
        userInfo: {
          phone: '',
          code: '',
          openid: ''
        },
        state: '',
        qrImg: '/qrcode.png',
        dialogUserFormVisible: false,
        // 弹出层相关属性
        dialogAtrr: {...defaultDialogAtrr},

        name: '' // 用户登录显示的名称
      }
    },

    created() {
      this.showInfo()
    },
    mounted() {
      // 注册全局登录事件对象
      window.loginEvent = new Vue();
      // 监听登录事件
      loginEvent.$on('loginDialogEvent', function () {
        document.getElementById("loginDialog").click();
      })
      // 触发事件，显示登录层：loginEvent.$emit('loginDialogEvent')
      //初始化微信js 生成登录二维码
      const script = document.createElement('script')
      script.type = 'text/javascript'
      script.src = 'https://res.wx.qq.com/connect/zh_CN/htmledition/js/wxLogin.js'
      document.body.appendChild(script)

      // 微信登录回调处理
      let self = this;
      window["loginCallback"] = (name, token, openid) => {
        self.loginCallback(name, token, openid);
      }
    },
    methods: {
      // 绑定登录或获取验证码按钮
      btnClick() {
        // 判断是获取验证码还是登录
        if (this.dialogAtrr.loginBtn == '获取验证码') {
          this.userInfo.phone = this.dialogAtrr.inputValue

          // 获取验证码
          this.getCodeFun()
        } else {
          // 登录
          this.login()
        }
      },

      // 绑定登录，点击显示登录层
      showLogin() {
        this.dialogUserFormVisible = true

        // 初始化登录层相关参数
        this.dialogAtrr = {...defaultDialogAtrr}
      },

      // 登录
      login() {
        this.userInfo.code = this.dialogAtrr.inputValue

        if (this.dialogAtrr.loginBtn == '正在提交...') {
          this.$message.error('重复提交')
          return;
        }
        if (this.userInfo.code == '') {
          this.$message.error('验证码必须输入')
          return;
        }
        if (this.userInfo.code.length != 6) {
          this.$message.error('验证码格式不正确')
          return;
        }
        this.dialogAtrr.loginBtn = '正在提交...'
        userInfoApi.login(this.userInfo).then(response => {
          console.log(response.data)
          // 登录成功 设置cookie
          this.setCookies(response.data.name, response.data.token)
        }).catch(e => {
          this.dialogAtrr.loginBtn = '马上登录'
        })
      },
      //输入医院名称时异步查询候选医院，必须回调cb否则下拉框一直loading
      querySearchAsync(queryString, cb) {
        if (!queryString) {
          cb([])
          return
        }
        hospitalApi.getByHosname(queryString).then(response => {
          let list = response.data || []
          for (let i = 0, len = list.length; i < len; i++) {
            list[i].value = list[i].hosname
          }
          cb(list)
        }).catch(() => cb([]))
      },

      //点击搜索，跳转首页并按医院名称过滤医院列表
      searchHospital() {
        if (!this.state) {
          this.$message.error('请输入医院名称')
          return
        }
        window.location.href = '/portal?hosname=' + encodeURIComponent(this.state)
      },
      goHome() {
        window.location.href = '/portal'
      },
      setCookies(name, token) {
        cookie.set('token', token)
        cookie.set('name', name)
        window.location.reload()
      },

      // 获取验证码
      getCodeFun() {
        if (!(/^1[3-9]\d{9}$/.test(this.userInfo.phone))) {
          this.$message.error('手机号码不正确')
          return;
        }

        // 初始化验证码相关属性
        this.dialogAtrr.inputValue = ''
        this.dialogAtrr.placeholder = '请输入验证码'
        this.dialogAtrr.maxlength = 6
        this.dialogAtrr.loginBtn = '马上登录'

        // 控制重复发送
        if (!this.dialogAtrr.sending) return;

        // 发送短信验证码
        this.timeDown();
        this.dialogAtrr.sending = false;
        smsApi.sendCode(this.userInfo.phone).then(response => {
          this.timeDown();
          // 测试环境模拟短信会把验证码直接返回，便于联调；真实短信通道 data 为空，不会弹提示
          if (response && response.data) {
            this.$message.success('测试环境验证码：' + response.data)
          }
        }).catch(e => {
          this.$message.error('发送失败，重新发送')
          // 发送失败，回到重新获取验证码界面，保留已输入的手机号
          this.dialogAtrr = {...defaultDialogAtrr, inputValue: this.userInfo.phone}
        })
      },

      // 倒计时
      timeDown() {
        if (this.clearSmsTime) {
          clearInterval(this.clearSmsTime);
        }
        this.dialogAtrr.second = 60;

        this.dialogAtrr.labelTips = '验证码已发送至' + this.userInfo.phone
        this.clearSmsTime = setInterval(() => {
          --this.dialogAtrr.second;
          if (this.dialogAtrr.second < 1) {
            clearInterval(this.clearSmsTime);
            this.dialogAtrr.sending = true;
            this.dialogAtrr.second = 0;
          }
        }, 1000);
      },

      // 关闭登录层
      closeDialog() {
        if (this.clearSmsTime) {
          clearInterval(this.clearSmsTime);
        }
      },

      showInfo() {
        let token = cookie.get('token')
        if (token) {
          this.name = cookie.get('name')
          console.log(this.name)
        }
      },

      loginMenu(command) {
        if ('/logout' == command) {
          cookie.set('name', '')
          cookie.set('token', '')

          //跳转页面
          window.location.href = '/portal'
        } else {
          window.location.href = command
        }
      },

      handleSelect(item) {
        window.location.href = '/hospital/' + item.hoscode
      },

      weixinLogin() {
        this.dialogAtrr = {...defaultDialogAtrr, showLoginType: 'weixin'}
        this.dialogUserFormVisible = true
        this.renderWxQr()
      },

      // 渲染微信登录二维码
      renderWxQr(retry) {
        retry = retry || 0
        this.$nextTick(() => {
          const container = document.getElementById('weixinLogin')
          if (!container) {
            if (retry < 20) {
              setTimeout(() => this.renderWxQr(retry + 1), 150)
            }
            return
          }
          container.innerHTML = ''
          weixinApi.getLoginParam().then(response => {
            this.createWxLogin(response.data, 0)
          }).catch(() => {
            this.$message.error('获取微信登录参数失败，请确认后台服务已启动')
          })
        })
      },

      createWxLogin(data, retry) {
        if (typeof window.WxLogin === 'undefined') {
          if (retry < 20) {
            setTimeout(() => this.createWxLogin(data, retry + 1), 200)
          } else {
            this.$message.error('微信登录组件加载失败，请检查网络后重试')
          }
          return
        }
        new window.WxLogin({
          self_redirect: true,
          id: 'weixinLogin', // 需要显示微信登录二维码的容器id
          appid: data.appid, // 网站应用appid
          scope: data.scope, // 网页默认即可
          redirect_uri: data.redirectUri, // 授权成功后回调的url
          state: data.state, // 可设置为简单的随机数加session用来校验
          style: 'black', // 提供"black"、"white"可选。二维码的样式
          href: '' // 外部css文件url，需要https
        })
      },

      phoneLogin() {
        this.dialogAtrr.showLoginType = 'phone'
        this.showLogin()
      },
      loginCallback(name, token, openid) {
        // 打开手机登录层，绑定手机号，该逻辑与手机登录一致
        //如果openid不等于空，执行绑定手机号；Openid为空则不绑定手机号
        if (openid != '') {
          this.userInfo.openid = openid
          this.showLogin()
        } else {
          this.setCookies(name, token)
        }
      }
    }
  }
</script>

<style scoped>
  .header-container .wrapper .left-wrapper {
    cursor: pointer;
    transition: opacity .2s;
  }

  .header-container .wrapper .left-wrapper:hover {
    opacity: .8;
  }

  .header-container .wrapper .left-wrapper .text:hover {
    color: #0a6f66;
  }

  .info-wrapper .code-wrapper .wechat-code-wrapper {
    margin-left: 0;
  }

  .info-wrapper .code-wrapper {
    justify-content: center;
  }

  .info-wrapper .slogan {
    align-self: center;
    margin-top: 46px;
  }

  .info-wrapper .code-wrapper .code-img {
    border: 1px solid #f0f5f3;
    border-radius: 4px;
    padding: 6px;
    background: #fff;
  }
</style>
