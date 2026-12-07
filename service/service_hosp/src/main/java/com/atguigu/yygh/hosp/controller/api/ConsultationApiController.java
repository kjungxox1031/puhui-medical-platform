package com.atguigu.yygh.hosp.controller.api;

import com.atguigu.yygh.common.result.Result;
import com.atguigu.yygh.common.util.AuthContextHolder;
import com.atguigu.yygh.hosp.service.ConsultationService;
import com.atguigu.yygh.model.hosp.Consultation;
import com.atguigu.yygh.vo.hosp.ConsultationQueryVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

/**
 * @describe: 用户端在线问诊接口
 */
@Api(tags = "用户端在线问诊接口")
@RestController
@RequestMapping("/api/hosp/consultation")
public class ConsultationApiController {

    @Autowired
    private ConsultationService consultationService;

    @ApiOperation(value = "提交问诊单")
    @PostMapping("auth/save")
    public Result save(@RequestBody Consultation consultation, HttpServletRequest request) {
        Long userId = AuthContextHolder.getUserId(request);
        if (null == userId) {
            return Result.fail().message("请先登录");
        }
        consultationService.saveByUser(consultation, userId);
        return Result.ok();
    }

    @ApiOperation(value = "我的问诊列表")
    @GetMapping("auth/{page}/{limit}")
    public Result list(@PathVariable Integer page,
                       @PathVariable Integer limit,
                       ConsultationQueryVo consultationQueryVo,
                       HttpServletRequest request) {
        Long userId = AuthContextHolder.getUserId(request);
        if (null == userId) {
            return Result.fail().message("请先登录");
        }
        consultationQueryVo.setUserId(userId);
        Page<Consultation> pageModel = consultationService.selectPageByUser(page, limit, consultationQueryVo);
        return Result.ok(pageModel);
    }

    @ApiOperation(value = "问诊详情")
    @GetMapping("auth/get/{id}")
    public Result get(@ApiParam(name = "id", value = "问诊id", required = true)
                      @PathVariable String id,
                      HttpServletRequest request) {
        Long userId = AuthContextHolder.getUserId(request);
        if (null == userId) {
            return Result.fail().message("请先登录");
        }
        return Result.ok(consultationService.getByIdAndUser(id, userId));
    }

    @ApiOperation(value = "取消问诊")
    @GetMapping("auth/cancel/{id}")
    public Result cancel(@ApiParam(name = "id", value = "问诊id", required = true)
                         @PathVariable String id,
                         @RequestParam(required = false) String cancelReason,
                         HttpServletRequest request) {
        Long userId = AuthContextHolder.getUserId(request);
        if (null == userId) {
            return Result.fail().message("请先登录");
        }
        consultationService.cancelByUser(id, userId, cancelReason);
        return Result.ok();
    }
}