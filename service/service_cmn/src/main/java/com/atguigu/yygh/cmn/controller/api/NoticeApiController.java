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
@Api(tags = "用户端-公告查询", description = "患者端公告查询：获取首页展示的公告列表与公告详情")
@RestController
@RequestMapping("/api/cmn/notice")
public class NoticeApiController {

    @Autowired
    private NoticeService noticeService;

    @ApiOperation(value = "按类型查询已发布公告", notes = "仅返回已发布状态（status=1）的公告，按发布时间倒序；用于患者端首页通知与停诊提示")
    @GetMapping("findByType/{type}")
    public Result findByType(
            @ApiParam(name = "type", value = "公告类型（1：平台公告 2：停诊公告）", required = true)
            @PathVariable Integer type) {
        return Result.ok(noticeService.findByType(type));
    }

    @ApiOperation(value = "查询公告详情", notes = "按公告id返回标题、正文、发布时间等完整内容")
    @GetMapping("get/{id}")
    public Result get(
            @ApiParam(name = "id", value = "公告id", required = true)
            @PathVariable Long id) {
        return Result.ok(noticeService.getNoticeDetail(id));
    }
}