package com.atguigu.yygh.user.controller;

import com.atguigu.yygh.common.result.Result;
import com.atguigu.yygh.common.util.AuthContextHolder;
import com.atguigu.yygh.model.user.Patient;
import com.atguigu.yygh.user.service.PatientService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * @author : xsh
 * @create : 2021-04-13 - 3:10
 * @describe:
 */
//就诊人管理接口
@Api(tags = "用户端-就诊人管理", description = "就诊人管理：就诊人的新增、修改、删除与列表查询，以及内部服务调用的就诊人详情接口")
@RestController
@RequestMapping("/api/user/patient")
public class PatientApiController {
    @Autowired
    private PatientService patientService;
    //获取就诊人列表
    @ApiOperation(value = "查询就诊人列表", notes = "需登录。返回当前账号下全部就诊人（本人及家庭成员），用于挂号时选择就诊人")
    @GetMapping("auth/findAll")
    public Result findAll(HttpServletRequest request) {
        //获取当前登录用户id
        Long userId = AuthContextHolder.getUserId(request);
        List<Patient> list = patientService.findAllUserId(userId);
        return Result.ok(list);
    }
    //添加就诊人
    @ApiOperation(value = "新增就诊人", notes = "需登录。同一账号下证件号不允许重复添加；一个账号最多可添加若干就诊人，新增后可用于预约挂号")
    @PostMapping("auth/save")
    public Result savePatient(@ApiParam(name = "patient", value = "就诊人信息（姓名、证件号、性别、出生日期、手机号、与本人关系等）", required = true)
                              @RequestBody Patient patient,HttpServletRequest request) {
        //获取当前登录用户id
        Long userId = AuthContextHolder.getUserId(request);
        patient.setUserId(userId);
        patientService.save(patient);
        return Result.ok();
    }
    //根据id获取就诊人信息
    @ApiOperation(value = "查询就诊人详情", notes = "按就诊人id查询，用于编辑回显与下单前信息确认")
    @GetMapping("auth/get/{id}")
    public Result getPatient(@ApiParam(name = "id", value = "就诊人id", required = true)
                             @PathVariable Long id) {
        Patient patient = patientService.getPatientId(id);
        return Result.ok(patient);
    }
    //修改就诊人
    @ApiOperation(value = "修改就诊人", notes = "按主键更新就诊人信息，需携带完整对象；已产生的历史订单不受影响")
    @PostMapping("auth/update")
    public Result updatePatient(@ApiParam(name = "patient", value = "就诊人信息，需携带主键 id", required = true)
                                @RequestBody Patient patient) {
        patientService.updateById(patient);
        return Result.ok();
    }
    //删除就诊人
    @ApiOperation(value = "删除就诊人", notes = "按主键删除，删除后该就诊人历史订单仍保留，但不可再用于新的预约")
    @DeleteMapping("auth/remove/{id}")
    public Result removePatient(@ApiParam(name = "id", value = "就诊人id", required = true)
                                @PathVariable Long id) {
        patientService.removeById(id);
        return Result.ok();
    }

    @ApiOperation(value = "查询就诊人（服务内部调用）", notes = "供订单服务下单时获取就诊人信息使用；直接返回 Patient 对象，不经 Result 包装")
    @GetMapping("inner/get/{id}")
    public Patient getPatientOrder(
            @ApiParam(name = "id", value = "就诊人id", required = true)
            @PathVariable("id") Long id) {
        return patientService.getById(id);
    }
}