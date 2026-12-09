package com.atguigu.yygh.task.controller;

import com.atguigu.common.constant.MqConst;
import com.atguigu.yygh.common.result.Result;
import com.atguigu.yygh.task.scheduled.ScheduledTask;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 定时任务服务对外接口
 */
@Api(tags = "定时任务-就诊提醒", description = "定时任务服务（8207）：每天 8 点向 RabbitMQ 投递「就诊提醒」消息，由短信服务消费后给当天就诊的患者发提醒短信；本页提供任务查询、手动触发与健康检查")
@RestController
@RequestMapping("/api/task")
public class TaskController {

    @Autowired
    private ScheduledTask scheduledTask;

    @ApiOperation(value = "查询定时任务清单",
            notes = "返回本服务注册的全部定时任务：任务名称、cron 表达式、触发的交换机与路由键。用于运维排查「任务是否按预期时间调度」")
    @GetMapping("info")
    public Result info() {
        List<Map<String, Object>> tasks = new ArrayList<>();
        Map<String, Object> task = new LinkedHashMap<>();
        task.put("任务名称", "提醒预约患者就诊");
        task.put("cron 表达式", "0 0 8 * * ?（每天 08:00 执行）");
        task.put("交换机", MqConst.EXCHANGE_DIRECT_TASK);
        task.put("路由键", MqConst.ROUTING_TASK_8);
        task.put("业务说明", "投递空消息体，由短信服务查询当天就诊的预约订单并批量发送提醒短信");
        tasks.add(task);
        return Result.ok(tasks);
    }

    @ApiOperation(value = "手动触发一次就诊提醒",
            notes = "无需等待 08:00，立即执行一次「提醒预约患者就诊」任务，用于联调与补发。注意：会向真实患者发送短信，生产环境请谨慎调用")
    @PostMapping("remind/trigger")
    public Result triggerRemind() {
        scheduledTask.task1();
        return Result.ok("已触发就诊提醒任务，消息已投递至 RabbitMQ");
    }

    @ApiOperation(value = "定时任务服务健康检查",
            notes = "返回服务状态与当前时间，用于容器编排与网关探活；能返回 code=200 说明服务已启动且 Swagger 文档可用")
    @GetMapping("health")
    public Result health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("服务名称", "service-task");
        data.put("状态", "UP");
        data.put("当前时间", new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()));
        return Result.ok(data);
    }
}