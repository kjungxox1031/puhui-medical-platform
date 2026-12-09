package com.atguigu.yygh.msm.service.mockSms;

import com.atguigu.yygh.msm.service.tencentSms.SmsService;
import com.atguigu.yygh.vo.msm.MsmVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.concurrent.ThreadLocalRandom;

/**
 * 测试环境模拟短信服务：不调用任何第三方短信通道，只记录日志并返回成功
 * 通过 sms.mock.enabled 开关控制，默认开启；设置为 false 时启用真实短信通道
 * 验证码生成策略由 sms.mock.mode 控制：random=每次随机生成（默认，贴近线上），fixed=固定验证码
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "sms.mock.enabled", havingValue = "true", matchIfMissing = true)
public class MockSmsService implements SmsService {

    private static final String MODE_FIXED = "fixed";

    @Value("${sms.mock.mode:random}")
    private String mode;

    @Value("${sms.mock.fixedCode:123456}")
    private String fixedCode;

    /**
     * 生成本次下发的验证码：随机模式下每次都是新的 6 位数字，固定模式下返回配置值
     */
    public String nextCode() {
        if (MODE_FIXED.equalsIgnoreCase(mode)) {
            return fixedCode;
        }
        return String.format("%06d", ThreadLocalRandom.current().nextInt(1000000));
    }

    public boolean isFixedMode() {
        return MODE_FIXED.equalsIgnoreCase(mode);
    }

    @Override
    public boolean send(String mobile, String code, int effectiveTime) {
        log.info("[MOCK-SMS] 模拟发送验证码，手机号={}，验证码={}，有效期={}分钟", mobile, code, effectiveTime / 60);
        return true;
    }

    @Override
    public boolean sendOnConsole(String mobile, Object code) {
        log.info("[MOCK-SMS] 模拟发送验证码，手机号={}，验证码={}", mobile, code);
        return true;
    }

    @Override
    public boolean send(MsmVo msmVo) {
        log.info("[MOCK-SMS] 模拟发送通知短信，手机号={}，参数={}", msmVo.getPhone(), msmVo.getParam());
        return true;
    }
}