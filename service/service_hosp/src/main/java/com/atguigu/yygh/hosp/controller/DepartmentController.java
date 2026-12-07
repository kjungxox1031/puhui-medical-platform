package com.atguigu.yygh.hosp.controller;

import com.atguigu.yygh.common.result.Result;
import com.atguigu.yygh.hosp.service.DepartmentService;
import com.atguigu.yygh.model.hosp.Department;
import com.atguigu.yygh.vo.hosp.DepartmentQueryVo;
import com.atguigu.yygh.vo.hosp.DepartmentVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * @author : xsh
 * @create : 2021-04-04 - 19:13
 * @describe:
 */
@Api(tags = "医院科室接口")
@RestController
@RequestMapping("/admin/hosp/department")
public class DepartmentController {

    @Autowired
    private DepartmentService departmentService;

    //根据医院编号，查询医院所有科室列表
    @ApiOperation(value = "查询医院所有科室列表")
    @GetMapping("getDeptList/{hoscode}")
    public Result getDeptList(@PathVariable String hoscode) {
        List<DepartmentVo> list = departmentService.findDeptTree(hoscode);
        return Result.ok(list);
    }

    @ApiOperation(value = "分页查询科室信息")
    @GetMapping("list/{page}/{limit}")
    public Result list(@PathVariable Integer page,
                       @PathVariable Integer limit,
                       DepartmentQueryVo departmentQueryVo) {
        Page<Department> pageModel = departmentService.selectPage(page, limit, departmentQueryVo);
        return Result.ok(pageModel);
    }

    @ApiOperation(value = "查询科室详情")
    @GetMapping("get/{hoscode}/{depcode}")
    public Result get(@PathVariable String hoscode, @PathVariable String depcode) {
        return Result.ok(departmentService.getDepartment(hoscode, depcode));
    }

    @ApiOperation(value = "修改科室信息")
    @PostMapping("update")
    public Result update(@RequestBody Department department) {
        departmentService.updateDepartment(department);
        return Result.ok();
    }

    @ApiOperation(value = "查询科室医生")
    @GetMapping("doctors/{hoscode}/{depcode}")
    public Result doctors(@PathVariable String hoscode, @PathVariable String depcode) {
        List<Map<String, Object>> doctors = departmentService.findDoctors(hoscode, depcode);
        return Result.ok(doctors);
    }
}