package com.atguigu.yygh.msm.service.aliyunSms;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * @author : xsh
 * @create : 2021-04-11 - 19:28
 * @describe:
 */
@Component
public class ConstantPropertiesUtils implements InitializingBean {

    @Value("${aliyun.sms.regionId:default}")
    private String regionId;

    @Value("${aliyun.sms.accessKeyId:}")
    private String accessKeyId;

    @Value("${aliyun.sms.secret:}")
    private String secret;

    @Value("${aliyun.sms.signName:}")
    private String signName;

    @Value("${aliyun.sms.templateCode:}")
    private String templateCode;

    public static String REGION_Id;
    public static String ACCESS_KEY_ID;
    public static String SECRECT;
    public static String SIGN_NAME;
    public static String TEMPLATE_CODE;

    @Override
    public void afterPropertiesSet() throws Exception {
        REGION_Id = regionId;
        ACCESS_KEY_ID = accessKeyId;
        SECRECT = secret;
        SIGN_NAME = signName;
        TEMPLATE_CODE = templateCode;
    }

    /**
     * 阿里云短信是否已配置，未配置时回退到控制台输出验证码
     */
    public static boolean isConfigured() {
        return isNotBlank(ACCESS_KEY_ID) && isNotBlank(SECRECT) && isNotBlank(SIGN_NAME) && isNotBlank(TEMPLATE_CODE);
    }

    private static boolean isNotBlank(String value) {
        return value != null && value.trim().length() > 0 && !value.startsWith("${");
    }
}