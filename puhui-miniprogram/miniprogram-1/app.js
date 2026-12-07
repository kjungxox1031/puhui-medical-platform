App({
  globalData: {
    baseUrl: 'http://101.43.3.130:8090',
    mpOpenId: '',
    loginMode: ''
  },
  onLaunch() {
    this.silentLogin();
  },
  silentLogin(cb) {
    wx.login({
      success: (res) => {
        if (!res.code) return;
        wx.request({
          url: `${this.globalData.baseUrl}/api/mp/login`,
          method: 'POST',
          header: { 'Content-Type': 'application/json' },
          data: { code: res.code },
          success: (resp) => {
            if (resp.data && resp.data.openid) {
              this.globalData.mpOpenId = resp.data.openid;
              this.globalData.loginMode = resp.data.mode;
              if (cb) cb(resp.data);
            }
          },
          fail: (err) => {
            wx.showToast({
              title: '请求被拦截，请点右上角···打开调试',
              icon: 'none',
              duration: 3000
            });
            if (cb) cb({ openid: '请求失败: ' + err.errMsg, mode: 'error' });
          }
        });
      }
    });
  }
});