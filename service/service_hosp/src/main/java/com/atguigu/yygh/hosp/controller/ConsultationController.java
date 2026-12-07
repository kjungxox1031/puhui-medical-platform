package com.atguigu.yygh.hosp.controller;

import com.atguigu.yygh.common.result.Result;
import com.atguigu.yygh.hosp.service.ConsultationService;
import com.atguigu.yygh.model.hosp.Consultation;
import com.atguigu.yygh.vo.hosp.ConsultationQueryVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

/**
 * @author : xsh
 * @create : 2021-04-04 - 19:13
 * @describe:
 */
@Api(tags = "在线问诊接口")
@RestController
@RequestMapping("/admin/hosp/consultation")
public class ConsultationController {

    @Autowired
    private ConsultationService consultationService;

    @ApiOperation(value = "分页查询问诊记录")
    @GetMapping("list/{page}/{limit}")
    public Result list(@PathVariable Integer page,
                       @PathVariable Integer limit,
                       ConsultationQueryVo consultationQueryVo) {
        Page<Consultation> pageModel = consultationService.selectPage(page, limit, consultationQueryVo);
        return Result.ok(pageModel);
    }

    @ApiOperation(value = "查询问诊详情")
    @GetMapping("get/{id}")
    public Result get(@PathVariable String id) {
        return Result.ok(consultationService.getById(id));
    }

    @ApiOperation(value = "新增问诊单")
    @PostMapping("save")
    public Result save(@RequestBody Consultation consultation) {
        consultationService.save(consultation);
        return Result.ok();
    }

    @ApiOperation(value = "医生回复问诊")
    @PostMapping("reply")
    public Result reply(@RequestParam String id, @RequestParam String reply) {
        consultationService.reply(id, reply);
        return Result.ok();
    }

    @ApiOperation(value = "完成问诊")
    @GetMapping("complete/{id}")
    public Result complete(@PathVariable String id) {
        consultationService.complete(id);
        return Result.ok();
    }

    @ApiOperation(value = "取消问诊")
    @PostMapping("cancel")
    public Result cancel(@RequestParam String id, @RequestParam(required = false) String cancelReason) {
        consultationService.cancel(id, cancelReason);
        return Result.ok();
    }

    @ApiOperation(value = "删除问诊记录")
    @DeleteMapping("remove/{id}")
    public Result remove(@PathVariable String id) {
        consultationService.removeById(id);
        return Result.ok();
    }
}