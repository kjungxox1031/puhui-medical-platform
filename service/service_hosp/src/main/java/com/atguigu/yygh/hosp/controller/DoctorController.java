package com.atguigu.yygh.hosp.controller;

import com.atguigu.yygh.common.result.Result;
import com.atguigu.yygh.hosp.service.DoctorService;
import com.atguigu.yygh.model.hosp.Doctor;
import com.atguigu.yygh.vo.hosp.DoctorQueryVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

/**
 * @author : xsh
 * @create : 2021-04-04 - 19:13
 * @describe:
 */
@Api(tags = "运营后台-医生管理", description = "医生管理：分页查询、详情查看、新增修改、出诊状态控制与删除")
@RestController
@RequestMapping("/admin/hosp/doctor")
public class DoctorController {

    @Autowired
    private DoctorService doctorService;

    @ApiOperation(value = "分页查询医生列表", notes = "支持按医院编号、科室编号、医生姓名、职称筛选")
    @GetMapping("list/{page}/{limit}")
    public Result list(@ApiParam(name = "page", value = "当前页码", required = true)
                       @PathVariable Integer page,
                       @ApiParam(name = "limit", value = "每页记录数", required = true)
                       @PathVariable Integer limit,
                       @ApiParam(name = "doctorQueryVo", value = "查询条件（hoscode、depcode、docname、title）", required = false)
                       DoctorQueryVo doctorQueryVo) {
        Page<Doctor> pageModel = doctorService.selectPage(page, limit, doctorQueryVo);
        return Result.ok(pageModel);
    }

    @ApiOperation(value = "查询医生详情", notes = "按医生主键查询，返回职称、擅长、简介、头像等完整信息")
    @GetMapping("get/{id}")
    public Result get(@ApiParam(name = "id", value = "医生id", required = true)
                      @PathVariable String id) {
        return Result.ok(doctorService.getById(id));
    }

    @ApiOperation(value = "新增医生", notes = "同一科室下医生姓名不允许重复，重复时返回失败提示「该科室下已存在同名医生」")
    @PostMapping("save")
    public Result save(@ApiParam(name = "doctor", value = "医生信息（hoscode、depcode、docname、title、skill 等）", required = true)
                       @RequestBody Doctor doctor) {
        boolean success = doctorService.save(doctor);
        if (!success) {
            return Result.fail().message("该科室下已存在同名医生");
        }
        return Result.ok();
    }

    @ApiOperation(value = "修改医生信息", notes = "更新医生职称、擅长、简介、头像等；所属医院与科室不建议变更")
    @PostMapping("update")
    public Result update(@ApiParam(name = "doctor", value = "医生信息，需携带主键 id", required = true)
                         @RequestBody Doctor doctor) {
        doctorService.update(doctor);
        return Result.ok();
    }

    @ApiOperation(value = "修改医生出诊状态", notes = "status 传 1 正常出诊、传 0 停诊；停诊后该医生不再出现在挂号可选列表中")
    @GetMapping("updateStatus/{id}/{status}")
    public Result updateStatus(@ApiParam(name = "id", value = "医生id", required = true)
                               @PathVariable String id,
                               @ApiParam(name = "status", value = "状态（1：出诊 0：停诊）", required = true)
                               @PathVariable Integer status) {
        doctorService.updateStatus(id, status);
        return Result.ok();
    }

    @ApiOperation(value = "删除医生", notes = "按主键删除；已产生排班或订单的医生建议改为停诊而非删除")
    @DeleteMapping("remove/{id}")
    public Result remove(@ApiParam(name = "id", value = "医生id", required = true)
                         @PathVariable String id) {
        doctorService.removeById(id);
        return Result.ok();
    }

    @ApiOperation(value = "查询科室医生列表", notes = "按医院编号 + 科室编号返回该科室全部医生，不分页")
    @GetMapping("deptList/{hoscode}/{depcode}")
    public Result deptList(@ApiParam(name = "hoscode", value = "医院编号", required = true)
                           @PathVariable String hoscode,
                           @ApiParam(name = "depcode", value = "科室编号", required = true)
                           @PathVariable String depcode) {
        return Result.ok(doctorService.findByDept(hoscode, depcode));
    }
}