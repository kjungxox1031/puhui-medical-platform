package com.atguigu.yygh.order.controller;

import com.atguigu.yygh.common.result.Result;
import com.atguigu.yygh.enums.OrderStatusEnum;
import com.atguigu.yygh.model.order.OrderInfo;
import com.atguigu.yygh.order.service.OrderService;
import com.atguigu.yygh.vo.order.OrderQueryVo;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author : xsh
 * @create : 2021-04-18 - 4:04
 * @describe:
 */
@Api(tags = "运营后台-预约订单管理", description = "运营后台预约订单管理：按医院、科室、就诊人、订单状态等条件分页查询订单并查看订单详情")
@RestController
@RequestMapping("/admin/order/orderInfo")
public class OrderController {

    @Autowired
    private OrderService orderService;

    @ApiOperation(value = "分页查询订单列表", notes = "支持按订单状态、医院、科室、就诊人、下单时间范围筛选；运营人员用于对账与异常单处理")
    @GetMapping("{page}/{limit}")
    public Result index(
            @ApiParam(name = "page", value = "当前页码", required = true)
            @PathVariable Long page,
            @ApiParam(name = "limit", value = "每页记录数", required = true)
            @PathVariable Long limit,
            @ApiParam(name = "orderQueryVo", value = "查询条件（订单状态、医院编号、科室编号、就诊人、时间范围）", required = false)
            OrderQueryVo orderQueryVo) {
        Page<OrderInfo> pageParam = new Page<>(page, limit);
        IPage<OrderInfo> pageModel = orderService.selectPage(pageParam, orderQueryVo);
        return Result.ok(pageModel);
    }

    @ApiOperation(value = "查询订单状态字典", notes = "返回订单全部状态（待支付/已支付/已取消/已退款/已完成等）的编码与中文名，供前端状态下拉框与标签渲染")
    @GetMapping("getStatusList")
    public Result getStatusList() {
        return Result.ok(OrderStatusEnum.getStatusList());
    }

    @ApiOperation(value = "查询订单详情", notes = "返回订单基本信息、就诊人、医院科室、排班与支付信息，用于后台订单详情页")
    @GetMapping("getOrderInfo/{orderId}")
    public Result getOrderInfo(@ApiParam(name = "orderId", value = "订单id", required = true)
                               @PathVariable String orderId) {
        return Result.ok(orderService.getOrderInfo(orderId));
    }
}