package com.atguigu.yygh.user.controller;

import com.alibaba.fastjson.JSONObject;
import com.atguigu.yygh.common.result.Result;
import com.atguigu.yygh.common.util.JwtHelper;
import com.atguigu.yygh.model.user.UserInfo;
import com.atguigu.yygh.user.service.UserInfoService;
import com.atguigu.yygh.user.utils.ConstantPropertiesUtil;
import com.atguigu.yygh.user.utils.HttpClientUtils;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 小程序端登录接口：手机号验证码登录、微信一键授权登录
 */
@Slf4j
@Api(tags = "小程序端-登录", description = "小程序登录：手机号验证码登录与微信授权手机号一键登录")
@RestController
@RequestMapping("/api/login")
public class MpLoginApiController {

    private static final String MOCK_OPENID = "mock_miniapp_openid";

    private static final String MOCK_CODE_PREFIX = "MOCK";

    private static final int CONNECT_TIMEOUT_MS = 3000;

    private static final int READ_TIMEOUT_MS = 5000;

    @Autowired
    private UserInfoService userInfoService;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @Value("${wx.miniapp.mock-fallback:true}")
    private boolean mockFallback;

    @Value("${wx.miniapp.mock:false}")
    private boolean mockMode;

    /**
     * 手机号验证码登录：验证码由 service-msm 下发并写入 Redis
     */
    @ApiOperation(value = "手机号验证码登录", notes = "请求体传 phone 与 sms_code（也兼容 code）；验证码由短信服务下发并存入 Redis，校验通过即删除；" +
            "手机号首次登录自动注册，账号被锁定返回 400；成功返回 user_id、token 与脱敏手机号")
    @PostMapping("phone")
    public Result phoneLogin(@ApiParam(name = "params", value = "登录参数：phone（手机号）、sms_code（短信验证码）", required = true)
                             @RequestBody Map<String, String> params) {
        String phone = params.get("phone");
        String smsCode = params.get("sms_code");
        if (StringUtils.isEmpty(smsCode)) {
            smsCode = params.get("code");
        }
        if (StringUtils.isEmpty(phone) || StringUtils.isEmpty(smsCode)) {
            return Result.build(400, "手机号或验证码不能为空");
        }
        String cacheCode = redisTemplate.opsForValue().get(phone);
        if (StringUtils.isEmpty(cacheCode) || !smsCode.equals(cacheCode)) {
            return Result.build(400, "验证码错误或已过期");
        }
        redisTemplate.delete(phone);

        UserInfo userInfo = userInfoService.getOne(new QueryWrapper<UserInfo>().eq("phone", phone));
        if (null == userInfo) {
            userInfo = new UserInfo();
            userInfo.setPhone(phone);
            userInfo.setNickName("手机用户" + phone.substring(phone.length() - 4));
            userInfo.setStatus(1);
            userInfoService.save(userInfo);
        }
        if (null != userInfo.getStatus() && 0 == userInfo.getStatus()) {
            return Result.build(400, "账号已被锁定");
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("user_id", userInfo.getId());
        data.put("name", displayName(userInfo));
        data.put("token", JwtHelper.createToken(userInfo.getId(), displayName(userInfo)));
        data.put("login_type", "phone");
        data.put("phone", phone);
        data.put("masked_phone", maskPhone(phone));
        return Result.ok(data);
    }

    /**
     * 微信一键授权登录：使用 wx.login 的 code 换取 openid
     */
    @ApiOperation(value = "微信一键授权登录", notes = "请求体传 code（wx.login 返回的临时凭证）与可选 nickname；平台用 code 换取 openid 并建立账号；" +
            "未配置小程序密钥或调用微信接口失败时会降级为固定 mock openid（便于本地联调）")
    @PostMapping("wechat")
    public Result wechatLogin(@ApiParam(name = "params", value = "登录参数：code（微信登录凭证）、nickname（昵称，可选）", required = true)
                              @RequestBody Map<String, String> params) {
        String code = params.get("code");
        String nickname = params.get("nickname");
        if (StringUtils.isEmpty(code)) {
            return Result.build(400, "缺少微信登录凭证 code");
        }
        String openid = resolveOpenid(code);
        if (StringUtils.isEmpty(openid)) {
            return Result.build(400, "微信登录失败，请稍后重试");
        }

        UserInfo userInfo = userInfoService.getByOpenid(openid);
        if (null == userInfo) {
            userInfo = new UserInfo();
            userInfo.setOpenid(openid);
            userInfo.setNickName(StringUtils.isEmpty(nickname) ? "微信患者" : nickname);
            userInfo.setStatus(1);
            userInfoService.save(userInfo);
        } else if (!StringUtils.isEmpty(nickname) && StringUtils.isEmpty(userInfo.getNickName())) {
            userInfo.setNickName(nickname);
            userInfoService.updateById(userInfo);
        }
        if (null != userInfo.getStatus() && 0 == userInfo.getStatus()) {
            return Result.build(400, "账号已被锁定");
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("user_id", userInfo.getId());
        data.put("name", displayName(userInfo));
        data.put("nickname", StringUtils.isEmpty(userInfo.getNickName()) ? "微信患者" : userInfo.getNickName());
        data.put("token", JwtHelper.createToken(userInfo.getId(), displayName(userInfo)));
        data.put("login_type", "wechat");
        data.put("openid", openid);
        return Result.ok(data);
    }

    /**
     * 换取 openid：优先调用微信 code2session，未配置、超时或调用失败时按配置降级为固定 mock openid
     */
    private String resolveOpenid(String code) {
        if (mockMode || code.startsWith(MOCK_CODE_PREFIX)) {
            log.info("小程序登录使用 mock 模式，code={}", code);
            return mockOpenid();
        }
        if (StringUtils.isEmpty(ConstantPropertiesUtil.WX_MINIAPP_APP_ID)
                || StringUtils.isEmpty(ConstantPropertiesUtil.WX_MINIAPP_APP_SECRET)) {
            log.warn("未配置小程序 app_id / app_secret，微信登录降级为 mock openid");
            return mockOpenid();
        }
        String url = String.format(
                "https://api.weixin.qq.com/sns/jscode2session?appid=%s&secret=%s&js_code=%s&grant_type=authorization_code",
                ConstantPropertiesUtil.WX_MINIAPP_APP_ID,
                ConstantPropertiesUtil.WX_MINIAPP_APP_SECRET,
                code);
        try {
            String result = HttpClientUtils.get(url, "UTF-8", CONNECT_TIMEOUT_MS, READ_TIMEOUT_MS);
            log.info("小程序 code2session 结果 = {}", result);
            JSONObject json = JSONObject.parseObject(result);
            Integer errcode = json.getInteger("errcode");
            String openid = json.getString("openid");
            if ((errcode == null || 0 == errcode) && !StringUtils.isEmpty(openid)) {
                return openid;
            }
            log.warn("小程序登录失败：{} {}", errcode, json.getString("errmsg"));
        } catch (Exception e) {
            log.warn("调用小程序 code2session 异常：{}", e.getMessage());
        }
        if (!mockFallback) {
            return null;
        }
        log.warn("微信登录降级为 mock openid（wx.miniapp.mock-fallback=true）");
        return mockOpenid();
    }

    private String mockOpenid() {
        return MOCK_OPENID;
    }

    private String displayName(UserInfo userInfo) {
        if (!StringUtils.isEmpty(userInfo.getName())) {
            return userInfo.getName();
        }
        if (!StringUtils.isEmpty(userInfo.getNickName())) {
            return userInfo.getNickName();
        }
        if (!StringUtils.isEmpty(userInfo.getPhone())) {
            return userInfo.getPhone();
        }
        return "微信患者";
    }

    private String maskPhone(String phone) {
        if (StringUtils.isEmpty(phone) || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}