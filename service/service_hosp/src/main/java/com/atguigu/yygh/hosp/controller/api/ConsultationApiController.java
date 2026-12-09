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
@Api(tags = "用户端-在线问诊", description = "患者发起在线问诊、查询问诊记录、查看问诊详情与取消问诊")
@RestController
@RequestMapping("/api/hosp/consultation")
public class ConsultationApiController {

    @Autowired
    private ConsultationService consultationService;

    @ApiOperation(value = "提交问诊单", notes = "需登录（请求头携带 token）。提交后进入待接诊状态，医生接诊前可取消并全额退款")
    @PostMapping("auth/save")
    public Result save(@ApiParam(name = "consultation", value = "问诊单信息（医生、科室、症状描述、图片等）", required = true)
                       @RequestBody Consultation consultation, HttpServletRequest request) {
        Long userId = AuthContextHolder.getUserId(request);
        if (null == userId) {
            return Result.fail().message("请先登录");
        }
        consultationService.saveByUser(consultation, userId);
        return Result.ok();
    }

    @ApiOperation(value = "我的问诊列表", notes = "需登录。按当前登录患者过滤，支持按状态筛选，用于「我的问诊」页面")
    @GetMapping("auth/{page}/{limit}")
    public Result list(@ApiParam(name = "page", value = "当前页码", required = true)
                       @PathVariable Integer page,
                       @ApiParam(name = "limit", value = "每页记录数", required = true)
                       @PathVariable Integer limit,
                       @ApiParam(name = "consultationQueryVo", value = "查询条件（状态等）", required = false)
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

    @ApiOperation(value = "问诊详情", notes = "需登录。仅返回属于当前登录患者的问诊单，含医生回复与聊天记录")
    @GetMapping("auth/get/{id}")
    public Result get(@ApiParam(name = "id", value = "问诊单id", required = true)
                      @PathVariable String id,
                      HttpServletRequest request) {
        Long userId = AuthContextHolder.getUserId(request);
        if (null == userId) {
            return Result.fail().message("请先登录");
        }
        return Result.ok(consultationService.getByIdAndUser(id, userId));
    }

    @ApiOperation(value = "取消问诊", notes = "需登录。仅待接诊（状态 0）可取消，取消后触发退款；已接诊需等待完成或 3 天有效期到期自动关闭")
    @GetMapping("auth/cancel/{id}")
    public Result cancel(@ApiParam(name = "id", value = "问诊单id", required = true)
                         @PathVariable String id,
                         @ApiParam(name = "cancelReason", value = "取消原因", required = false)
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