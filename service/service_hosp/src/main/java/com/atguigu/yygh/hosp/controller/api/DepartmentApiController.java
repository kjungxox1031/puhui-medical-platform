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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * @describe: 用户端科室信息接口
 */
@Api(tags = "用户端科室信息接口")
@RestController
@RequestMapping("/api/hosp/department")
public class DepartmentApiController {

    @Autowired
    private DepartmentService departmentService;

    @ApiOperation(value = "科室导航")
    @GetMapping("nav/{hoscode}")
    public Result nav(
            @ApiParam(name = "hoscode", value = "医院code", required = true)
            @PathVariable String hoscode) {
        List<DepartmentNavVo> navList = departmentService.findDeptNav(hoscode);
        return Result.ok(navList);
    }

    @ApiOperation(value = "科室详情")
    @GetMapping("detail/{hoscode}/{depcode}")
    public Result detail(
            @ApiParam(name = "hoscode", value = "医院code", required = true)
            @PathVariable String hoscode,
            @ApiParam(name = "depcode", value = "科室code", required = true)
            @PathVariable String depcode) {
        return Result.ok(departmentService.getDepartment(hoscode, depcode));
    }

    @ApiOperation(value = "科室医生")
    @GetMapping("doctors/{hoscode}/{depcode}")
    public Result doctors(
            @ApiParam(name = "hoscode", value = "医院code", required = true)
            @PathVariable String hoscode,
            @ApiParam(name = "depcode", value = "科室code", required = true)
            @PathVariable String depcode) {
        List<Map<String, Object>> doctors = departmentService.findDoctors(hoscode, depcode);
        return Result.ok(doctors);
    }
}