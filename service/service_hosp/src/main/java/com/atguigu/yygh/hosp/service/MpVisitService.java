package com.atguigu.yygh.hosp.service;

import java.util.List;
import java.util.Map;

/**
 * 小程序就诊服务：首页数据、预约挂号、门诊缴费、在线问诊、智能分诊
 */
public interface MpVisitService {

    /**
     * 小程序首页数据（报告查询、门诊缴费、挂号记录、问诊会话）
     * patientInfo 可选，携带就诊人性别/年龄/手机号，用于补全问诊单就诊人信息
     */
    Map<String, Object> init(Long userId, String patient, Map<String, String> patientInfo);

    /**
     * 预约挂号（dept/doctor 为空时按 slotId 解析），号源已约满返回 false
     */
    boolean register(Long userId, String patient, String dept, String doctor, String slotId, String period);

    /**
     * 门诊缴费，payWay 记录支付方式（微信支付、就诊卡余额）
     */
    boolean pay(Long userId, String billId, String payWay);

    /**
     * 在线问诊发送消息（text 与 image 至少一个非空），返回最新会话
     * patientInfo 可选，携带就诊人性别/年龄/手机号，用于补全问诊单就诊人信息
     */
    Map<String, Object> sendConsult(Long userId, String patient, String text, String image, Map<String, String> patientInfo);

    /**
     * 智能分诊：根据症状描述推荐科室与医生
     */
    Map<String, Object> triage(String symptom);

    /**
     * 查询某科室今日号源（按医生返回上下午余号），depcode 非空时按真实科室医生返回
     */
    List<Map<String, Object>> slots(String dept, String depcode);
}