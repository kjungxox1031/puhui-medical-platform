package com.atguigu.yygh.hosp.controller;

import com.atguigu.yygh.common.result.Result;
import com.atguigu.yygh.hosp.service.DepartmentService;
import com.atguigu.yygh.model.hosp.Department;
import com.atguigu.yygh.vo.hosp.DepartmentQueryVo;
import com.atguigu.yygh.vo.hosp.DepartmentVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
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
@Api(tags = "运营后台-科室管理", description = "科室管理：分页查询、详情查看、新增修改、删除以及科室树构建")
@RestController
@RequestMapping("/admin/hosp/department")
public class DepartmentController {

    @Autowired
    private DepartmentService departmentService;

    //根据医院编号，查询医院所有科室列表
    @ApiOperation(value = "查询医院科室树", notes = "按大科室分组返回两级科室树，用于患者端科室导航与挂号选科")
    @GetMapping("getDeptList/{hoscode}")
    public Result getDeptList(@ApiParam(name = "hoscode", value = "医院编号，如 10000_0", required = true)
                              @PathVariable String hoscode) {
        List<DepartmentVo> list = departmentService.findDeptTree(hoscode);
        return Result.ok(list);
    }

    @ApiOperation(value = "分页查询科室列表", notes = "支持按医院编号、科室编号、科室名称筛选；返回平铺的分页数据")
    @GetMapping("list/{page}/{limit}")
    public Result list(@ApiParam(name = "page", value = "当前页码", required = true)
                       @PathVariable Integer page,
                       @ApiParam(name = "limit", value = "每页记录数", required = true)
                       @PathVariable Integer limit,
                       @ApiParam(name = "departmentQueryVo", value = "查询条件（hoscode、depcode、depname）", required = false)
                       DepartmentQueryVo departmentQueryVo) {
        Page<Department> pageModel = departmentService.selectPage(page, limit, departmentQueryVo);
        return Result.ok(pageModel);
    }

    @ApiOperation(value = "查询科室详情", notes = "按医院编号 + 科室编号定位唯一科室，返回科室简介、地址、电话等信息")
    @GetMapping("get/{hoscode}/{depcode}")
    public Result get(@ApiParam(name = "hoscode", value = "医院编号", required = true)
                      @PathVariable String hoscode,
                      @ApiParam(name = "depcode", value = "科室编号", required = true)
                      @PathVariable String depcode) {
        return Result.ok(departmentService.getDepartment(hoscode, depcode));
    }

    @ApiOperation(value = "修改科室信息", notes = "更新科室名称、简介、地址、电话、特色、排序等；科室编号由医院上传时确定")
    @PostMapping("update")
    public Result update(@ApiParam(name = "department", value = "科室信息，需携带 hoscode 与 depcode", required = true)
                         @RequestBody Department department) {
        departmentService.updateDepartment(department);
        return Result.ok();
    }

    @ApiOperation(value = "查询科室下的医生", notes = "按医院编号 + 科室编号查询该科室出诊医生列表，用于挂号时选择医生")
    @GetMapping("doctors/{hoscode}/{depcode}")
    public Result doctors(@ApiParam(name = "hoscode", value = "医院编号", required = true)
                          @PathVariable String hoscode,
                          @ApiParam(name = "depcode", value = "科室编号", required = true)
                          @PathVariable String depcode) {
        List<Map<String, Object>> doctors = departmentService.findDoctors(hoscode, depcode);
        return Result.ok(doctors);
    }
}