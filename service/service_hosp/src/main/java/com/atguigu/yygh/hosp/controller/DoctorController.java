package com.atguigu.yygh.hosp.controller;

import com.atguigu.yygh.common.result.Result;
import com.atguigu.yygh.hosp.service.DoctorService;
import com.atguigu.yygh.model.hosp.Doctor;
import com.atguigu.yygh.vo.hosp.DoctorQueryVo;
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
@Api(tags = "医院医生接口")
@RestController
@RequestMapping("/admin/hosp/doctor")
public class DoctorController {

    @Autowired
    private DoctorService doctorService;

    @ApiOperation(value = "分页查询医生信息")
    @GetMapping("list/{page}/{limit}")
    public Result list(@PathVariable Integer page,
                       @PathVariable Integer limit,
                       DoctorQueryVo doctorQueryVo) {
        Page<Doctor> pageModel = doctorService.selectPage(page, limit, doctorQueryVo);
        return Result.ok(pageModel);
    }

    @ApiOperation(value = "查询医生详情")
    @GetMapping("get/{id}")
    public Result get(@PathVariable String id) {
        return Result.ok(doctorService.getById(id));
    }

    @ApiOperation(value = "新增医生")
    @PostMapping("save")
    public Result save(@RequestBody Doctor doctor) {
        boolean success = doctorService.save(doctor);
        if (!success) {
            return Result.fail().message("该科室下已存在同名医生");
        }
        return Result.ok();
    }

    @ApiOperation(value = "修改医生信息")
    @PostMapping("update")
    public Result update(@RequestBody Doctor doctor) {
        doctorService.update(doctor);
        return Result.ok();
    }

    @ApiOperation(value = "修改医生状态")
    @GetMapping("updateStatus/{id}/{status}")
    public Result updateStatus(@PathVariable String id, @PathVariable Integer status) {
        doctorService.updateStatus(id, status);
        return Result.ok();
    }

    @ApiOperation(value = "删除医生")
    @DeleteMapping("remove/{id}")
    public Result remove(@PathVariable String id) {
        doctorService.removeById(id);
        return Result.ok();
    }

    @ApiOperation(value = "查询科室医生列表")
    @GetMapping("deptList/{hoscode}/{depcode}")
    public Result deptList(@PathVariable String hoscode, @PathVariable String depcode) {
        return Result.ok(doctorService.findByDept(hoscode, depcode));
    }
}