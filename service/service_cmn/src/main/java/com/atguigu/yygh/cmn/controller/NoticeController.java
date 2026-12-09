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
@Api(tags = "运营后台-公告管理", description = "公告管理：公告的分页查询、详情查看、发布与删除")
@RestController
@RequestMapping("/admin/cmn/notice")
public class NoticeController {

    @Autowired
    private NoticeService noticeService;

    @ApiOperation(value = "分页查询公告列表", notes = "支持按公告标题、类型、发布状态、时间范围筛选，按创建时间倒序")
    @GetMapping("list/{page}/{limit}")
    public Result list(
            @ApiParam(name = "page", value = "当前页码", required = true)
            @PathVariable Long page,
            @ApiParam(name = "limit", value = "每页记录数", required = true)
            @PathVariable Long limit,
            @ApiParam(name = "noticeQueryVo", value = "查询条件（title、type、status）", required = false)
                    NoticeQueryVo noticeQueryVo) {
        Page<Notice> pageParam = new Page<>(page, limit);
        IPage<Notice> pageModel = noticeService.selectPage(pageParam, noticeQueryVo);
        return Result.ok(pageModel);
    }

    @ApiOperation(value = "新增公告", notes = "公告默认保存为未发布状态，需调用「发布/取消发布」接口后才在患者端展示")
    @PostMapping("save")
    public Result save(@ApiParam(name = "notice", value = "公告信息（标题、类型、正文等）", required = true)
                       @RequestBody Notice notice) {
        noticeService.save(notice);
        return Result.ok();
    }

    @ApiOperation(value = "修改公告", notes = "按主键更新公告内容；已发布的公告修改后立即对患者端生效")
    @PutMapping("update")
    public Result update(@ApiParam(name = "notice", value = "公告信息，需携带主键 id", required = true)
                         @RequestBody Notice notice) {
        noticeService.updateById(notice);
        return Result.ok();
    }

    @ApiOperation(value = "删除公告", notes = "按主键删除，删除后患者端不再展示")
    @DeleteMapping("remove/{id}")
    public Result remove(
            @ApiParam(name = "id", value = "公告id", required = true)
            @PathVariable Long id) {
        noticeService.removeById(id);
        return Result.ok();
    }

    @ApiOperation(value = "发布/取消发布公告", notes = "status 传 1 发布、传 0 取消发布；发布后患者端按类型可见，取消发布立即下架")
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

    @ApiOperation(value = "查询公告详情", notes = "按公告id返回完整内容，用于编辑回显与预览")
    @GetMapping("get/{id}")
    public Result get(
            @ApiParam(name = "id", value = "公告id", required = true)
            @PathVariable Long id) {
        return Result.ok(noticeService.getNoticeDetail(id));
    }
}