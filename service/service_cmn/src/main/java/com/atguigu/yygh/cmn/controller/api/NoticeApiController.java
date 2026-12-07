package com.atguigu.yygh.cmn.controller.api;

import com.atguigu.yygh.cmn.service.NoticeService;
import com.atguigu.yygh.common.result.Result;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author : xsh
 * @create : 2021-04-20 - 21:00
 * @describe: 用户端公告接口
 */
@Api(description = "用户端公告接口")
@RestController
@RequestMapping("/api/cmn/notice")
public class NoticeApiController {

    @Autowired
    private NoticeService noticeService;

    @ApiOperation(value = "根据公告类型查询已发布公告")
    @GetMapping("findByType/{type}")
    public Result findByType(
            @ApiParam(name = "type", value = "公告类型（1：平台公告 2：停诊公告）", required = true)
            @PathVariable Integer type) {
        return Result.ok(noticeService.findByType(type));
    }

    @ApiOperation(value = "查询公告详情")
    @GetMapping("get/{id}")
    public Result get(
            @ApiParam(name = "id", value = "公告id", required = true)
            @PathVariable Long id) {
        return Result.ok(noticeService.getNoticeDetail(id));
    }
}