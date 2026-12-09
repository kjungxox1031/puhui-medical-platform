package com.atguigu.yygh.user.controller;

import com.atguigu.yygh.common.result.Result;
import com.atguigu.yygh.model.user.UserInfo;
import com.atguigu.yygh.user.service.UserInfoService;
import com.atguigu.yygh.vo.user.UserInfoQueryVo;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * @author : xsh
 * @create : 2021-04-13 - 22:10
 * @describe:
 */
@Api(tags = "运营后台-用户管理", description = "运营后台用户管理：用户分页查询、详情查看、账号锁定与实名认证审核")
@RestController
@RequestMapping("/admin/user")
public class UserController {

    @Autowired
    private UserInfoService userInfoService;

    //用户列表（条件查询带分页）
    @ApiOperation(value = "分页查询用户列表", notes = "支持按手机号、姓名、认证状态、注册时间范围筛选；返回用户基本信息与实名认证状态")
    @GetMapping("{page}/{limit}")
    public Result list(@ApiParam(name = "page", value = "当前页码", required = true)
                       @PathVariable Long page,
                       @ApiParam(name = "limit", value = "每页记录数", required = true)
                       @PathVariable Long limit,
                       @ApiParam(name = "userInfoQueryVo", value = "查询条件（phone、name、authStatus、注册时间范围）", required = false)
                       UserInfoQueryVo userInfoQueryVo) {
        Page<UserInfo> pageParam = new Page<>(page,limit);
        IPage<UserInfo> pageModel =
                userInfoService.selectPage(pageParam,userInfoQueryVo);
        return Result.ok(pageModel);
    }

    @ApiOperation(value = "锁定/解锁用户", notes = "status 传 1 锁定、传 0 解锁；锁定后该用户无法登录与下单，用于处理恶意刷单账号")
    @GetMapping("lock/{userId}/{status}")
    public Result lock(
            @ApiParam(name = "userId", value = "用户id", required = true)
            @PathVariable("userId") Long userId,
            @ApiParam(name = "status", value = "状态（1：锁定 0：解锁）", required = true)
            @PathVariable("status") Integer status){
        userInfoService.lock(userId, status);
        return Result.ok();
    }

    //用户详情
    @ApiOperation(value = "查询用户详情", notes = "返回用户基本信息、实名认证信息与就诊人列表，用于后台用户详情页")
    @GetMapping("show/{userId}")
    public Result show(@ApiParam(name = "userId", value = "用户id", required = true)
                       @PathVariable Long userId) {
        Map<String,Object> map = userInfoService.show(userId);
        return Result.ok(map);
    }

    //认证审批
    @ApiOperation(value = "审核实名认证", notes = "authStatus 传 2 通过、传 3 驳回；通过后用户方可预约挂号，审核结果会写入认证流水")
    @GetMapping("approval/{userId}/{authStatus}")
    public Result approval(@ApiParam(name = "userId", value = "用户id", required = true)
                           @PathVariable Long userId,
                           @ApiParam(name = "authStatus", value = "认证状态（2：认证通过 3：认证驳回）", required = true)
                           @PathVariable Integer authStatus) {
        userInfoService.approval(userId,authStatus);
        return Result.ok();
    }

    //认证审批流水记录
    @ApiOperation(value = "查询认证审批流水", notes = "按用户id返回历次实名认证的提交时间、审核结果与审核意见，便于追溯")
    @GetMapping("authLog/{userId}")
    public Result authLog(@ApiParam(name = "userId", value = "用户id", required = true)
                          @PathVariable Long userId) {
        return Result.ok(userInfoService.authLogList(userId));
    }
}