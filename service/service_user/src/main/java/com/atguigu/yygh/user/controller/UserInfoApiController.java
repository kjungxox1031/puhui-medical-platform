package com.atguigu.yygh.user.controller;

import com.atguigu.yygh.common.result.Result;
import com.atguigu.yygh.common.util.AuthContextHolder;
import com.atguigu.yygh.model.user.UserInfo;
import com.atguigu.yygh.user.service.UserInfoService;
import com.atguigu.yygh.vo.user.LoginVo;
import com.atguigu.yygh.vo.user.UserAuthVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

/**
 * @author : xsh
 * @create : 2021-04-05 - 22:15
 * @describe:
 */
@Api(tags = "用户端-账号与实名认证", description = "用户端账号相关接口：获取登录用户信息、提交实名认证、查询实名认证状态")
@RestController
@RequestMapping("/api/user")
public class UserInfoApiController {

    @Autowired
    private UserInfoService userInfoService;

    @ApiOperation(value = "手机号登录", notes = "传入手机号 + 短信验证码；首次登录自动注册账号。登录成功后返回 token，后续请求需在请求头携带 token")
    @PostMapping("login")
    public Result login(@ApiParam(name = "loginVo", value = "登录参数（phone：手机号，code：短信验证码）", required = true)
                        @RequestBody LoginVo loginVo, HttpServletRequest request) {
        //loginVo.setIp(IpUtil.getIpAddr(request));
        Map<String, Object> info = userInfoService.loginUser(loginVo);
        return Result.ok(info);
    }


    //用户认证接口
    @ApiOperation(value = "提交实名认证", notes = "需登录。提交姓名与证件号后进入待审核状态，审核通过前无法预约挂号；重复提交会覆盖上一次待审数据")
    @PostMapping("auth/userAuth")
    public Result userAuth(@ApiParam(name = "userAuthVo", value = "认证信息（name：姓名，certificatesType：证件类型，certificatesNo：证件号）", required = true)
                           @RequestBody UserAuthVo userAuthVo, HttpServletRequest request) {
        //传递两个参数，第一个参数用户id，第二个参数认证数据vo对象
        userInfoService.userAuth(AuthContextHolder.getUserId(request),userAuthVo);
        return Result.ok();
    }

    //获取用户id信息接口
    @ApiOperation(value = "查询当前用户信息", notes = "需登录。按请求头 token 解析出用户id并返回用户基本信息与实名认证状态，用于个人中心展示")
    @GetMapping("auth/getUserInfo")
    public Result getUserInfo(HttpServletRequest request) {
        Long userId = AuthContextHolder.getUserId(request);
        UserInfo userInfo = userInfoService.getById(userId);
        return Result.ok(userInfo);
    }
}