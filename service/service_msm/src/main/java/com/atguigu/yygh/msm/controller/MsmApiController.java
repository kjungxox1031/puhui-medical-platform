package com.atguigu.yygh.msm.controller;

import com.atguigu.yygh.common.result.Result;

import com.atguigu.yygh.msm.service.aliyunSms.ConstantPropertiesUtils;
import com.atguigu.yygh.msm.service.aliyunSms.MsmService;
import com.atguigu.yygh.msm.service.aliyunSms.RandomUtil;
import com.atguigu.yygh.msm.service.mockSms.MockSmsService;
import com.atguigu.yygh.msm.service.tencentSms.SmsService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.TimeUnit;

/**
 * @author : xsh
 * @create : 2021-04-11 - 19:31
 * @describe:
 */
@Api(tags = "短信验证码", description = "短信验证码：向指定手机号发送登录验证码，验证码有效期 5 分钟，同一手机号有发送频率限制")
@RestController
@RequestMapping("/api/msm")
public class MsmApiController {

    @Autowired
    private MsmService msmService;
    @Autowired
    private SmsService smsService;
    @Autowired(required = false)
    private MockSmsService mockSmsService;


    @Autowired
    private RedisTemplate<String,String> redisTemplate;

    //发送手机验证码
    @ApiOperation(value = "发送短信验证码", notes = "验证码有效期 5 分钟并写入 Redis（key 为手机号）；同一号码 5 分钟内重复请求直接返回提示不重发；" +
            "已配置阿里云短信走真实发送，未配置时在控制台输出；mock 模式下验证码直接放在返回体中便于联调")
    @GetMapping("send/{phone}")
    public Result sendCode(@ApiParam(name = "phone", value = "手机号，11 位数字", required = true)
                           @PathVariable String phone) {
        //测试环境：使用模拟短信，验证码按 sms.mock.mode 策略生成，并直接返回便于联调
        if (mockSmsService != null) {
            String mockCode = mockSmsService.nextCode();
            redisTemplate.opsForValue().set(phone, mockCode, 5, TimeUnit.MINUTES);
            mockSmsService.sendOnConsole(phone, mockCode);
            String tip = mockSmsService.isFixedMode() ? "测试环境固定验证码：" : "测试环境验证码：";
            return Result.ok(mockCode).message(tip + mockCode);
        }
        //从redis获取验证码，如果获取获取到，返回ok
        // key 手机号  value 验证码
        String code = redisTemplate.opsForValue().get(phone);
        if(!StringUtils.isEmpty(code)) {
            return Result.ok().message("此号码五分钟内已发送过验证码");
        }
        //如果从redis获取不到，
        // 生成验证码，
        code = RandomUtil.getSixBitRandom();
        //已配置阿里云短信参数时走阿里云真实发送，未配置时在控制台输出验证码
        boolean isSend;
        if (ConstantPropertiesUtils.isConfigured()) {
            isSend = msmService.send(phone, code);
        } else {
            isSend = smsService.sendOnConsole(phone, code);
        }
        //生成验证码放到redis里面，设置有效时间
        if(isSend) {
            redisTemplate.opsForValue().set(phone,code,5, TimeUnit.MINUTES);
            return Result.ok();
        } else {
            return Result.fail().message("发送短信失败");
        }
    }
}