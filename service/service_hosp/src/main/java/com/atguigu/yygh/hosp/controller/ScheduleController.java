package com.atguigu.yygh.hosp.controller;

import com.atguigu.yygh.common.result.Result;
import com.atguigu.yygh.hosp.service.ScheduleService;
import com.atguigu.yygh.model.hosp.Schedule;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * @author : xsh
 * @create : 2021-04-04 - 20:01
 * @describe:
 */
@Api(tags = "运营后台-排班管理", description = "排班管理：按医院与科室查询排班规则与排班详情，用于挂号日历和号源展示")
@RestController
@RequestMapping("/admin/hosp/schedule")
public class ScheduleController {

    @Autowired
    private ScheduleService scheduleService;


    //根据医院编号 和 科室编号 ，查询排班规则数据
    @ApiOperation(value = "查询排班规则", notes = "按医院 + 科室查询未来可预约日期的排班规则，返回日期、星期、可用号源等，用于挂号页日历展示")
    @GetMapping("getScheduleRule/{page}/{limit}/{hoscode}/{depcode}")
    public Result getScheduleRule(@ApiParam(name = "page", value = "当前页码", required = true)
                                  @PathVariable long page,
                                  @ApiParam(name = "limit", value = "每页记录数", required = true)
                                  @PathVariable long limit,
                                  @ApiParam(name = "hoscode", value = "医院编号", required = true)
                                  @PathVariable String hoscode,
                                  @ApiParam(name = "depcode", value = "科室编号", required = true)
                                  @PathVariable String depcode) {
        Map<String,Object> map
                = scheduleService.getRuleSchedule(page,limit,hoscode,depcode);
        return Result.ok(map);
    }

    //根据医院编号 、科室编号和工作日期，查询排班详细信息
    @ApiOperation(value = "查询排班详情", notes = "按医院 + 科室 + 出诊日期查询当天全部排班，包含医生、职称、挂号费、剩余号源")
    @GetMapping("getScheduleDetail/{hoscode}/{depcode}/{workDate}")
    public Result getScheduleDetail(@ApiParam(name = "hoscode", value = "医院编号", required = true)
                                    @PathVariable String hoscode,
                                    @ApiParam(name = "depcode", value = "科室编号", required = true)
                                    @PathVariable String depcode,
                                    @ApiParam(name = "workDate", value = "出诊日期，格式 yyyy-MM-dd", required = true)
                                    @PathVariable String workDate) {
        List<Schedule> list = scheduleService.getDetailSchedule(hoscode,depcode,workDate);
        return Result.ok(list);
    }
}