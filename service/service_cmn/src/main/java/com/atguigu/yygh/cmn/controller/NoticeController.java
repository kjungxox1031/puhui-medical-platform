package com.atguigu.yygh.cmn.controller;

import com.atguigu.yygh.cmn.service.NoticeService;
import com.atguigu.yygh.common.result.Result;
import com.atguigu.yygh.common.result.ResultCodeEnum;
import com.atguigu.yygh.model.cmn.Notice;
import com.atguigu.yygh.vo.cmn.NoticeQueryVo;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * @author : xsh
 * @create : 2021-04-20 - 21:00
 * @describe: 公告管理接口
 */
@Api(description = "公告管理接口")
@RestController
@RequestMapping("/admin/cmn/notice")
public class NoticeController {

    @Autowired
    private NoticeService noticeService;

    @ApiOperation(value = "获取公告分页列表")
    @GetMapping("list/{page}/{limit}")
    public Result list(
            @ApiParam(name = "page", value = "当前页码", required = true)
            @PathVariable Long page,
            @ApiParam(name = "limit", value = "每页记录数", required = true)
            @PathVariable Long limit,
            @ApiParam(name = "noticeQueryVo", value = "查询对象", required = false)
                    NoticeQueryVo noticeQueryVo) {
        Page<Notice> pageParam = new Page<>(page, limit);
        IPage<Notice> pageModel = noticeService.selectPage(pageParam, noticeQueryVo);
        return Result.ok(pageModel);
    }

    @ApiOperation(value = "新增公告")
    @PostMapping("save")
    public Result save(@RequestBody Notice notice) {
        noticeService.save(notice);
        return Result.ok();
    }

    @ApiOperation(value = "修改公告")
    @PutMapping("update")
    public Result update(@RequestBody Notice notice) {
        noticeService.updateById(notice);
        return Result.ok();
    }

    @ApiOperation(value = "删除公告")
    @DeleteMapping("remove/{id}")
    public Result remove(
            @ApiParam(name = "id", value = "公告id", required = true)
            @PathVariable Long id) {
        noticeService.removeById(id);
        return Result.ok();
    }

    @ApiOperation(value = "发布/取消发布公告")
    @GetMapping("publish/{id}/{status}")
    public Result publish(
            @ApiParam(name = "id", value = "公告id", required = true)
            @PathVariable Long id,
            @ApiParam(name = "status", value = "状态（0：未发布 1：已发布）", required = true)
            @PathVariable Integer status) {
        Notice notice = noticeService.getById(id);
        if (notice == null) {
            return Result.build(ResultCodeEnum.FAIL.getCode(), "公告不存在");
        }
        notice.setStatus(status);
        noticeService.updateById(notice);
        return Result.ok();
    }

    @ApiOperation(value = "获取公告详情")
    @GetMapping("get/{id}")
    public Result get(
            @ApiParam(name = "id", value = "公告id", required = true)
            @PathVariable Long id) {
        return Result.ok(noticeService.getNoticeDetail(id));
    }
}