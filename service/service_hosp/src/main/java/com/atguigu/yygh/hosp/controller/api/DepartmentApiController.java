package com.atguigu.yygh.hosp.controller.api;

import com.atguigu.yygh.common.result.Result;
import com.atguigu.yygh.hosp.service.DepartmentService;
import com.atguigu.yygh.vo.hosp.DepartmentNavVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * @describe: 用户端科室信息接口
 */
@Api(tags = "用户端-科室与医生查询", description = "患者端科室导航、科室详情与科室下医生列表查询")
@RestController
@RequestMapping("/api/hosp/department")
public class DepartmentApiController {

    @Autowired
    private DepartmentService departmentService;

    @ApiOperation(value = "科室导航", notes = "按医院编号返回大科室 + 子科室的导航结构，供患者端科室分类入口使用")
    @GetMapping("nav/{hoscode}")
    public Result nav(
            @ApiParam(name = "hoscode", value = "医院编号，如 10000_0", required = true)
            @PathVariable String hoscode) {
        List<DepartmentNavVo> navList = departmentService.findDeptNav(hoscode);
        return Result.ok(navList);
    }

    @ApiOperation(value = "科室详情", notes = "按医院编号 + 科室编号查询科室简介、地址、电话、特色等")
    @GetMapping("detail/{hoscode}/{depcode}")
    public Result detail(
            @ApiParam(name = "hoscode", value = "医院编号", required = true)
            @PathVariable String hoscode,
            @ApiParam(name = "depcode", value = "科室编号", required = true)
            @PathVariable String depcode) {
        return Result.ok(departmentService.getDepartment(hoscode, depcode));
    }

    @ApiOperation(value = "科室医生列表", notes = "按医院 + 科室查询该科室出诊医生，返回姓名、职称、擅长、头像，用于科室主页")
    @GetMapping("doctors/{hoscode}/{depcode}")
    public Result doctors(
            @ApiParam(name = "hoscode", value = "医院编号", required = true)
            @PathVariable String hoscode,
            @ApiParam(name = "depcode", value = "科室编号", required = true)
            @PathVariable String depcode) {
        List<Map<String, Object>> doctors = departmentService.findDoctors(hoscode, depcode);
        return Result.ok(doctors);
    }

    @ApiOperation(value = "医院医生搜索", notes = "按医院查询医生；depcode 可按科室过滤，keyword 可匹配医生姓名、科室名称或擅长方向")
    @GetMapping("doctor/list/{hoscode}")
    public Result doctorList(
            @ApiParam(name = "hoscode", value = "医院编号", required = true)
            @PathVariable String hoscode,
            @ApiParam(name = "depcode", value = "科室编号，不传则查询全院医生", required = false)
            @RequestParam(required = false) String depcode,
            @ApiParam(name = "keyword", value = "搜索关键词（医生姓名/科室名称/擅长方向）", required = false)
            @RequestParam(required = false) String keyword) {
        return Result.ok(departmentService.findDoctorList(hoscode, depcode, keyword));
    }
}