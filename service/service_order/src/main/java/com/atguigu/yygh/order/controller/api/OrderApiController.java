package com.atguigu.yygh.order.controller.api;

import com.atguigu.yygh.common.result.Result;
import com.atguigu.yygh.common.util.AuthContextHolder;
import com.atguigu.yygh.enums.OrderStatusEnum;
import com.atguigu.yygh.model.order.OrderInfo;
import com.atguigu.yygh.order.service.OrderService;
import com.atguigu.yygh.vo.order.OrderCountQueryVo;
import com.atguigu.yygh.vo.order.OrderQueryVo;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

/**
 * @author : xsh
 * @create : 2021-04-14 - 1:09
 * @describe:
 */
@Api(tags = "用户端-预约订单", description = "用户端预约订单：提交挂号预约、查询订单列表与详情、取消预约以及预约数据统计")
@RestController
@RequestMapping("/api/order/orderInfo")
public class OrderApiController {

    @Autowired
    private OrderService orderService;

    @ApiOperation(value = "创建挂号订单", notes = "需登录。按排班 + 就诊人生成待支付订单并锁定号源；" +
            "号源不足、排班已停诊、就诊人信息不全时创建失败；返回订单id供后续支付使用")
    @PostMapping("auth/submitOrder/{scheduleId}/{patientId}")
    public Result submitOrder(
            @ApiParam(name = "scheduleId", value = "排班id（MongoDB ObjectId）", required = true)
            @PathVariable String scheduleId,
            @ApiParam(name = "patientId", value = "就诊人id", required = true)
            @PathVariable Long patientId) {
        return Result.ok(orderService.saveOrder(scheduleId, patientId));
    }

    @ApiOperation(value = "查询订单详情", notes = "需登录。返回订单状态、医院科室、排班、就诊人与金额信息，用于订单详情页与支付页")
    @GetMapping("auth/getOrders/{orderId}")
    public Result getOrders(@ApiParam(name = "orderId", value = "订单id", required = true)
                            @PathVariable String orderId) {
        OrderInfo orderInfo = orderService.getOrderInfo(orderId);
        return Result.ok(orderInfo);
    }

    @ApiOperation(value = "我的订单列表", notes = "需登录。按当前登录用户过滤，支持按订单状态筛选，按下单时间倒序")
    @GetMapping("auth/{page}/{limit}")
    public Result list(@ApiParam(name = "page", value = "当前页码", required = true)
                       @PathVariable Long page,
                       @ApiParam(name = "limit", value = "每页记录数", required = true)
                       @PathVariable Long limit,
                       @ApiParam(name = "orderQueryVo", value = "查询条件（订单状态等）", required = false)
                       OrderQueryVo orderQueryVo, HttpServletRequest request) {
        //设置当前用户id
        orderQueryVo.setUserId(AuthContextHolder.getUserId(request));
        Page<OrderInfo> pageParam = new Page<>(page,limit);
        IPage<OrderInfo> pageModel =
                orderService.selectPage(pageParam,orderQueryVo);
        return Result.ok(pageModel);
    }

    @ApiOperation(value = "查询订单状态字典", notes = "返回订单全部状态的编码与中文名，供前端标签渲染与筛选下拉框使用")
    @GetMapping("auth/getStatusList")
    public Result getStatusList() {
        return Result.ok(OrderStatusEnum.getStatusList());
    }

    @ApiOperation(value = "取消预约", notes = "需登录。仅待支付或已支付且未就诊的订单可取消；取消成功后释放号源并触发退款流程")
    @GetMapping("auth/cancelOrder/{orderId}")
    public Result cancelOrder(
            @ApiParam(name = "orderId", value = "订单id", required = true)
            @PathVariable("orderId") Long orderId) {
        return Result.ok(orderService.cancelOrder(orderId));
    }

    @ApiOperation(value = "查询订单统计（服务内部调用）", notes = "供统计服务调用，按医院/时间范围返回各状态订单数量；直接返回 Map，不经 Result 包装")
    @PostMapping("inner/getCountMap")
    public Map<String, Object> getCountMap(@ApiParam(name = "orderCountQueryVo", value = "统计条件（医院编号、起止日期）", required = true)
                                           @RequestBody OrderCountQueryVo orderCountQueryVo) {
        return orderService.getCountMap(orderCountQueryVo);
    }
}