package com.atguigu.yygh.hosp.controller.api;

import com.atguigu.yygh.common.result.Result;
import com.atguigu.yygh.hosp.service.DepartmentService;
import com.atguigu.yygh.hosp.service.HospitalService;
import com.atguigu.yygh.hosp.service.HospitalSetService;
import com.atguigu.yygh.hosp.service.ScheduleService;
import com.atguigu.yygh.model.hosp.Hospital;
import com.atguigu.yygh.vo.hosp.HospitalQueryVo;
import com.atguigu.yygh.vo.hosp.ScheduleOrderVo;
import com.atguigu.yygh.vo.order.SignInfoVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author : xsh
 * @create : 2021-04-05 - 18:57
 * @describe:
 */
@Api(tags = "用户端-医院与挂号查询", description = "患者端查询医院列表、医院详情、科室列表与排班号源，并提供内部服务调用的医院信息接口")
@RestController
@RequestMapping("/api/hosp/hospital")
public class HospApiController {

    @Autowired
    private HospitalService hospitalService;
    @Autowired
    private DepartmentService departmentService;
    @Autowired
    private ScheduleService scheduleService;
    @Autowired
    private HospitalSetService hospitalSetService;

    @ApiOperation(value = "分页查询医院列表", notes = "患者端首页医院列表，支持按医院名称、等级、省市区筛选；正常应只返回已上线医院，当前代码未启用状态过滤")
    @GetMapping("findHospList/{page}/{limit}")
    public Result findHospList(
            @ApiParam(name = "page", value = "当前页码，从 1 开始", required = true)
            @PathVariable Integer page,
            @ApiParam(name = "limit", value = "每页记录数", required = true)
            @PathVariable Integer limit,
            @ApiParam(name = "hospitalQueryVo", value = "查询条件（hosname、hostype、provinceCode、cityCode、districtCode）", required = false)
            HospitalQueryVo hospitalQueryVo) {
        //显示上线的医院
        //hospitalQueryVo.setStatus(1);
        Page<Hospital> pageModel = hospitalService.selectPage(page, limit, hospitalQueryVo);
        return Result.ok(pageModel);
    }

    @ApiOperation(value = "按医院名称搜索医院", notes = "支持名称模糊匹配，返回匹配到的医院列表（不分页），用于搜索框联想")
    @GetMapping("findByHosname/{hosname}")
    public Result findByHosname(
            @ApiParam(name = "hosname", value = "医院名称（支持模糊匹配）", required = true)
            @PathVariable String hosname) {
        return Result.ok(hospitalService.findByHosname(hosname));
    }

    @ApiOperation(value = "查询医院科室树", notes = "按医院编号返回两级科室树（大科室 → 子科室），用于挂号页科室导航")
    @GetMapping("department/{hoscode}")
    public Result index(
            @ApiParam(name = "hoscode", value = "医院编号，如 10000_0", required = true)
            @PathVariable String hoscode) {
        return Result.ok(departmentService.findDeptTree(hoscode));
    }

    @ApiOperation(value = "查询医院详情", notes = "返回医院基本信息、预约规则、交通地址等，用于医院主页展示")
    @GetMapping("findHospDetail/{hoscode}")
    public Result item(
            @ApiParam(name = "hoscode", value = "医院编号，如 10000_0", required = true)
            @PathVariable String hoscode) {
        return Result.ok(hospitalService.item(hoscode));
    }

    @ApiOperation(value = "查询可预约排班日历", notes = "按医院 + 科室查询可预约日期的号源汇总，返回日期、星期、剩余号源、状态，用于挂号页日历")
    @GetMapping("auth/getBookingScheduleRule/{page}/{limit}/{hoscode}/{depcode}")
    public Result getBookingSchedule(
            @ApiParam(name = "page", value = "当前页码", required = true)
            @PathVariable Integer page,
            @ApiParam(name = "limit", value = "每页记录数", required = true)
            @PathVariable Integer limit,
            @ApiParam(name = "hoscode", value = "医院编号", required = true)
            @PathVariable String hoscode,
            @ApiParam(name = "depcode", value = "科室编号", required = true)
            @PathVariable String depcode) {
        return Result.ok(scheduleService.getBookingScheduleRule(page, limit, hoscode, depcode));
    }

    @ApiOperation(value = "查询某日排班列表", notes = "按医院 + 科室 + 日期返回当天各医生的排班，含挂号费、剩余号源；剩余号源为 0 时前端置灰不可选")
    @GetMapping("auth/findScheduleList/{hoscode}/{depcode}/{workDate}")
    public Result findScheduleList(
            @ApiParam(name = "hoscode", value = "医院编号", required = true)
            @PathVariable String hoscode,
            @ApiParam(name = "depcode", value = "科室编号", required = true)
            @PathVariable String depcode,
            @ApiParam(name = "workDate", value = "出诊日期，格式 yyyy-MM-dd", required = true)
            @PathVariable String workDate) {
        return Result.ok(scheduleService.getDetailSchedule(hoscode, depcode, workDate));
    }

    @ApiOperation(value = "查询排班详情", notes = "按排班id查询单条排班，用于确认挂号页展示与提交前的数据校验")
    @GetMapping("getSchedule/{scheduleId}")
    public Result getSchedule(
            @ApiParam(name = "scheduleId", value = "排班id（MongoDB ObjectId）", required = true)
            @PathVariable String scheduleId) {
        return Result.ok(scheduleService.getById(scheduleId));
    }

    @ApiOperation(value = "查询下单所需排班信息（服务内部调用）", notes = "供订单服务下单前校验使用，返回排班号源、挂号费、医院编号等；直接返回对象，不经 Result 包装")
    @GetMapping("inner/getScheduleOrderVo/{scheduleId}")
    public ScheduleOrderVo getScheduleOrderVo(
            @ApiParam(name = "scheduleId", value = "排班id（MongoDB ObjectId）", required = true)
            @PathVariable("scheduleId") String scheduleId) {
        return scheduleService.getScheduleOrderVo(scheduleId);
    }

    @ApiOperation(value = "查询医院签名信息（服务内部调用）", notes = "供订单服务在向医院下单时签名使用，返回医院编号与 signKey；直接返回对象，不经 Result 包装")
    @GetMapping("inner/getSignInfoVo/{hoscode}")
    public SignInfoVo getSignInfoVo(
            @ApiParam(name = "hoscode", value = "医院编号", required = true)
            @PathVariable("hoscode") String hoscode) {
        return hospitalSetService.getSignInfoVo(hoscode);
    }
}