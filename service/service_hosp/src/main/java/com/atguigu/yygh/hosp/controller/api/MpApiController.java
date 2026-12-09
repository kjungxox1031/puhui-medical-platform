package com.atguigu.yygh.hosp.controller.api;

import com.atguigu.yygh.common.result.Result;
import com.atguigu.yygh.common.util.AuthContextHolder;
import com.atguigu.yygh.hosp.service.MpVisitService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

/**
 * 小程序端就诊接口：首页数据、预约挂号、门诊缴费、在线问诊
 */
@Api(tags = "小程序端-就诊服务", description = "小程序端就诊服务：就诊人、挂号记录、预约订单与问诊相关接口")
@RestController
@RequestMapping("/api")
public class MpApiController {

    @Autowired
    private MpVisitService mpVisitService;

    @ApiOperation(value = "小程序首页数据", notes = "返回就诊人信息、科室导航、医生推荐、就诊须知等首页展示数据；未登录也可访问，登录后按患者个性化展示")
    @GetMapping("init")
    public Result init(
            @ApiParam(name = "patient", value = "就诊人姓名，未登录时用于展示默认就诊人", required = false)
            @RequestParam(required = false) String patient,
            @ApiParam(name = "gender", value = "就诊人性别（1：男，2：女）", required = false)
            @RequestParam(required = false) String gender,
            @ApiParam(name = "age", value = "就诊人年龄", required = false)
            @RequestParam(required = false) String age,
            @ApiParam(name = "phone", value = "就诊人手机号", required = false)
            @RequestParam(required = false) String phone,
            HttpServletRequest request) {
        Map<String, String> patientInfo = new HashMap<>();
        patientInfo.put("gender", gender);
        patientInfo.put("age", age);
        patientInfo.put("phone", phone);
        return Result.ok(mpVisitService.init(getUserId(request), patient, patientInfo));
    }

    @ApiOperation(value = "预约挂号", notes = "需登录（未登录返回 401）。请求体需携带 patient（就诊人）、dept（科室）、doctor（医生）、slot_id（号源id）、period（就诊时段）；" +
            "号源约满、科室或医生不存在、同一科室重复预约时返回失败")
    @PostMapping("register")
    public Result register(@ApiParam(name = "params", value = "挂号参数：patient、dept、doctor、slot_id、period", required = true)
                           @RequestBody Map<String, String> params, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (null == userId) {
            return Result.build(401, "请先登录");
        }
        if (!mpVisitService.register(userId, params.get("patient"), params.get("dept"), params.get("doctor"),
                params.get("slot_id"), params.get("period"))) {
            return Result.fail().message("挂号失败：号源已约满、科室或医生不存在，或您已预约该科室，请勿重复挂号");
        }
        return Result.ok();
    }

    @ApiOperation(value = "智能分诊", notes = "根据患者输入的症状描述推荐科室，返回推荐科室列表与分诊建议；无需登录")
    @PostMapping("triage")
    public Result triage(@ApiParam(name = "params", value = "请求体需包含 symptom（症状描述）", required = true)
                         @RequestBody Map<String, String> params) {
        String symptom = params.get("symptom");
        if (StringUtils.isEmpty(symptom)) {
            return Result.fail().message("请先描述症状");
        }
        return Result.ok(mpVisitService.triage(symptom));
    }

    @ApiOperation(value = "号源查询", notes = "按科室名称或科室编码查询可预约号源，两者都不传时返回全部科室号源")
    @GetMapping("slots")
    public Result slots(
            @ApiParam(name = "dept", value = "科室名称", required = false)
            @RequestParam(required = false) String dept,
            @ApiParam(name = "depcode", value = "科室编号", required = false)
            @RequestParam(required = false) String depcode) {
        return Result.ok(mpVisitService.slots(dept, depcode));
    }

    @ApiOperation(value = "门诊缴费", notes = "需登录。请求体需携带 bill_id（缴费单id）与 pay_way（支付方式）；缴费单不存在或不属于当前患者时返回失败")
    @PostMapping("pay")
    public Result pay(@ApiParam(name = "params", value = "缴费参数：bill_id、pay_way", required = true)
                      @RequestBody Map<String, String> params, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (null == userId) {
            return Result.build(401, "请先登录");
        }
        if (mpVisitService.pay(userId, params.get("bill_id"), params.get("pay_way"))) {
            return Result.ok();
        }
        return Result.fail().message("缴费单不存在或无权缴费");
    }

    @ApiOperation(value = "在线问诊发送消息", notes = "需登录。请求体可传 text（文字）或 image（图片地址），至少传一项；" +
            "仅医生已接诊的问诊单可发消息，问诊已结束时需重新发起问诊")
    @PostMapping("consult/send")
    public Result sendConsult(@ApiParam(name = "params", value = "消息参数：patient、text、image、gender、age、phone", required = true)
                              @RequestBody Map<String, String> params, HttpServletRequest request) {
        Long userId = getUserId(request);
        if (null == userId) {
            return Result.build(401, "请先登录");
        }
        String text = params.get("text");
        String image = params.get("image");
        if (StringUtils.isEmpty(text) && StringUtils.isEmpty(image)) {
            return Result.fail().message("消息内容不能为空");
        }
        Map<String, String> patientInfo = new HashMap<>();
        patientInfo.put("gender", params.get("gender"));
        patientInfo.put("age", params.get("age"));
        patientInfo.put("phone", params.get("phone"));
        Map<String, Object> consult = mpVisitService.sendConsult(userId, params.get("patient"), text, image, patientInfo);
        if (null == consult) {
            return Result.fail().message("医生接诊后才能发送消息，如问诊已结束请重新发起在线问诊");
        }
        return Result.ok(consult);
    }

    private Long getUserId(HttpServletRequest request) {
        String token = request.getHeader("token");
        if (StringUtils.isEmpty(token)) {
            return null;
        }
        try {
            return AuthContextHolder.getUserId(request);
        } catch (Exception e) {
            return null;
        }
    }
}