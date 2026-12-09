package com.atguigu.yygh.user.controller;

import com.alibaba.fastjson.JSONObject;
import com.atguigu.yygh.common.exception.YyghException;
import com.atguigu.yygh.common.result.Result;
import com.atguigu.yygh.common.result.ResultCodeEnum;
import com.atguigu.yygh.common.util.JwtHelper;
import com.atguigu.yygh.model.user.UserInfo;
import com.atguigu.yygh.user.service.UserInfoService;
import com.atguigu.yygh.user.utils.ConstantPropertiesUtil;
import com.atguigu.yygh.user.utils.HttpClientUtils;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 微信小程序登录
 */
@Slf4j
@Api(tags = "小程序端-微信登录（旧版）", description = "旧版小程序登录：用 wx.login 返回的 code 换取 openid，并在首次登录时绑定手机号")
@RestController
@RequestMapping("/api/ucenter/wx/miniapp")
public class MiniAppApiController {

    @Autowired
    private UserInfoService userInfoService;

    /**
     * 小程序端 wx.login() 拿到 code 后调用，换取 openid 并签发 token
     */
    @ApiOperation(value = "小程序 code 换 openid 登录", notes = "请求体传 code（wx.login 返回的临时凭证）；平台调用微信 jscode2session 换取 openid 并建立账号，" +
            "成功返回 name、token 与 openid（未绑定手机号时返回 openid 供前端跳转绑定，已绑定返回空串）；" +
            "未配置小程序密钥或微信接口报错时抛出参数/取令牌异常")
    @PostMapping("login")
    public Result login(@ApiParam(name = "params", value = "登录参数：code（微信登录凭证）", required = true)
                        @RequestBody Map<String, String> params) {
        String code = params.get("code");
        if (StringUtils.isEmpty(code)) {
            throw new YyghException(ResultCodeEnum.PARAM_ERROR);
        }
        if (StringUtils.isEmpty(ConstantPropertiesUtil.WX_MINIAPP_APP_ID)
                || StringUtils.isEmpty(ConstantPropertiesUtil.WX_MINIAPP_APP_SECRET)) {
            throw new YyghException("未配置小程序 app_id / app_secret", ResultCodeEnum.PARAM_ERROR.getCode());
        }

        String url = String.format(
                "https://api.weixin.qq.com/sns/jscode2session?appid=%s&secret=%s&js_code=%s&grant_type=authorization_code",
                ConstantPropertiesUtil.WX_MINIAPP_APP_ID,
                ConstantPropertiesUtil.WX_MINIAPP_APP_SECRET,
                code);

        String result;
        try {
            result = HttpClientUtils.get(url);
        } catch (Exception e) {
            log.error("调用小程序 code2session 失败", e);
            throw new YyghException(ResultCodeEnum.FETCH_ACCESSTOKEN_FAILD);
        }
        log.info("小程序 code2session 结果 = {}", result);

        JSONObject json = JSONObject.parseObject(result);
        Integer errcode = json.getInteger("errcode");
        if (errcode != null && errcode != 0) {
            log.error("小程序登录失败：{} {}", errcode, json.getString("errmsg"));
            throw new YyghException(ResultCodeEnum.FETCH_ACCESSTOKEN_FAILD);
        }
        String openid = json.getString("openid");
        if (StringUtils.isEmpty(openid)) {
            throw new YyghException(ResultCodeEnum.FETCH_ACCESSTOKEN_FAILD);
        }

        UserInfo userInfo = userInfoService.getByOpenid(openid);
        if (userInfo == null) {
            userInfo = new UserInfo();
            userInfo.setOpenid(openid);
            userInfo.setNickName("");
            userInfo.setStatus(1);
            userInfoService.save(userInfo);
        }
        if (userInfo.getStatus() != null && userInfo.getStatus() == 0) {
            throw new YyghException(ResultCodeEnum.LOGIN_DISABLED_ERROR);
        }

        Map<String, Object> map = new HashMap<>();
        String name = userInfo.getName();
        if (StringUtils.isEmpty(name)) {
            name = userInfo.getNickName();
        }
        if (StringUtils.isEmpty(name)) {
            name = userInfo.getPhone();
        }
        map.put("name", name);
        // 手机号为空时返回 openid，前端据此跳转绑定手机号；已绑定则返回空串
        if (StringUtils.isEmpty(userInfo.getPhone())) {
            map.put("openid", userInfo.getOpenid());
        } else {
            map.put("openid", "");
        }
        map.put("token", JwtHelper.createToken(userInfo.getId(), name));
        return Result.ok(map);
    }
}