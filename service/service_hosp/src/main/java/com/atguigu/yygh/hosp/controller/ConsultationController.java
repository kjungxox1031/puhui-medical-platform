package com.atguigu.yygh.hosp.controller;

import com.atguigu.yygh.common.result.Result;
import com.atguigu.yygh.hosp.service.ConsultationService;
import com.atguigu.yygh.model.hosp.Consultation;
import com.atguigu.yygh.vo.hosp.ConsultationQueryVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

/**
 * @author : xsh
 * @create : 2021-04-04 - 19:13
 * @describe:
 */
@Api(tags = "运营后台-在线问诊管理", description = "在线问诊管理：问诊单的分页查询、详情查看、接诊、取消与删除")
@RestController
@RequestMapping("/admin/hosp/consultation")
public class ConsultationController {

    @Autowired
    private ConsultationService consultationService;

    @ApiOperation(value = "分页查询问诊记录", notes = "支持按患者姓名、医生姓名、问诊状态、提交时间范围筛选，用于医生工作台待办列表")
    @GetMapping("list/{page}/{limit}")
    public Result list(@ApiParam(name = "page", value = "当前页码", required = true)
                       @PathVariable Integer page,
                       @ApiParam(name = "limit", value = "每页记录数", required = true)
                       @PathVariable Integer limit,
                       @ApiParam(name = "consultationQueryVo", value = "查询条件（状态、患者、医生、时间范围）", required = false)
                       ConsultationQueryVo consultationQueryVo) {
        Page<Consultation> pageModel = consultationService.selectPage(page, limit, consultationQueryVo);
        return Result.ok(pageModel);
    }

    @ApiOperation(value = "查询问诊详情", notes = "返回问诊单基本信息、患者描述、图片、医生回复与消息记录")
    @GetMapping("get/{id}")
    public Result get(@ApiParam(name = "id", value = "问诊单id", required = true)
                      @PathVariable String id) {
        return Result.ok(consultationService.getById(id));
    }

    @ApiOperation(value = "新增问诊单", notes = "运营人员代患者建单时使用；正常业务流程由患者端提交问诊单")
    @PostMapping("save")
    public Result save(@ApiParam(name = "consultation", value = "问诊单信息（患者、医生、科室、症状描述等）", required = true)
                       @RequestBody Consultation consultation) {
        consultationService.save(consultation);
        return Result.ok();
    }

    @ApiOperation(value = "医生回复问诊", notes = "仅问诊中（状态 1）的问诊单可回复；医生回复即视为服务已交付，之后患者不可再申请退费")
    @PostMapping("reply")
    public Result reply(@ApiParam(name = "id", value = "问诊单id", required = true)
                        @RequestParam String id,
                        @ApiParam(name = "reply", value = "医生回复内容", required = true)
                        @RequestParam String reply) {
        Consultation consultation = consultationService.getById(id);
        if (null == consultation) {
            return Result.fail().message("问诊单不存在");
        }
        if (null != consultation.getStatus() && consultation.getStatus() >= 2) {
            return Result.fail().message("问诊已结束，不能再回复");
        }
        consultationService.reply(id, reply);
        return Result.ok();
    }

    @ApiOperation(value = "医生接诊", notes = "仅待接诊（状态 0）可接诊；接诊后患者与医生可在 48 小时内互相发送消息，超时问诊自动关闭")
    @GetMapping("accept/{id}")
    public Result accept(@ApiParam(name = "id", value = "问诊单id", required = true)
                         @PathVariable String id) {
        Consultation consultation = consultationService.getById(id);
        if (null == consultation) {
            return Result.fail().message("问诊单不存在");
        }
        if (null == consultation.getStatus() || consultation.getStatus() != 0) {
            return Result.fail().message("仅待接诊的问诊单可以接诊");
        }
        consultationService.accept(id);
        return Result.ok();
    }

    @ApiOperation(value = "完成问诊", notes = "仅问诊中（状态 1）可完成；必须先回复过患者才能点击完成，完成后订单转为已完成")
    @GetMapping("complete/{id}")
    public Result complete(@ApiParam(name = "id", value = "问诊单id", required = true)
                           @PathVariable String id) {
        Consultation consultation = consultationService.getById(id);
        if (null == consultation) {
            return Result.fail().message("问诊单不存在");
        }
        if (null == consultation.getStatus() || consultation.getStatus() != 1) {
            return Result.fail().message("仅问诊中的问诊单可以完成");
        }
        if (StringUtils.isEmpty(consultation.getReply())) {
            return Result.fail().message("请先回复患者，再完成问诊");
        }
        consultationService.complete(id);
        return Result.ok();
    }

    @ApiOperation(value = "取消问诊", notes = "仅待接诊（状态 0）可取消，取消后触发退款；已接诊的问诊需完成或等待 3 天有效期结束由系统自动关闭")
    @PostMapping("cancel")
    public Result cancel(@ApiParam(name = "id", value = "问诊单id", required = true)
                         @RequestParam String id,
                         @ApiParam(name = "cancelReason", value = "取消原因，便于客服追溯", required = false)
                         @RequestParam(required = false) String cancelReason) {
        Consultation consultation = consultationService.getById(id);
        if (null == consultation) {
            return Result.fail().message("问诊单不存在");
        }
        //已接诊的问诊单不允许自行取消，需完成或等待 3 天有效期结束后系统自动关闭
        if (null == consultation.getStatus() || consultation.getStatus() != 0) {
            return Result.fail().message("仅待接诊的问诊单可以取消，已接诊需完成问诊或到期自动关闭");
        }
        consultationService.cancel(id, cancelReason);
        return Result.ok();
    }

    @ApiOperation(value = "删除问诊记录", notes = "仅已结束（状态 ≥ 2）的问诊单可删除；进行中的问诊单属于在途业务，禁止删除")
    @DeleteMapping("remove/{id}")
    public Result remove(@ApiParam(name = "id", value = "问诊单id", required = true)
                         @PathVariable String id) {
        Consultation consultation = consultationService.getById(id);
        if (null == consultation) {
            return Result.fail().message("问诊单不存在");
        }
        //待接诊、问诊中的问诊单属于进行中业务，不允许删除
        if (null == consultation.getStatus() || consultation.getStatus() < 2) {
            return Result.fail().message("进行中的问诊单不能删除");
        }
        consultationService.removeById(id);
        return Result.ok();
    }

    @ApiOperation(value = "查询待接诊数量", notes = "返回当前待接诊（状态 0）的问诊单总数，用于后台角标提醒")
    @GetMapping("pendingCount")
    public Result pendingCount() {
        return Result.ok(consultationService.countPending());
    }
}