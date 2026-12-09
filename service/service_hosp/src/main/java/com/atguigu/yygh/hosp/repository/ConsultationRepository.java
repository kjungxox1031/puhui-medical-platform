package com.atguigu.yygh.hosp.repository;

import com.atguigu.yygh.model.hosp.Consultation;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Date;
import java.util.List;

/**
 * @author : xsh
 * @create : 2021-04-01 - 0:52
 * @describe:
 */
@Repository
public interface ConsultationRepository extends MongoRepository<Consultation, String> {

    Consultation getConsultationByConsultNo(String consultNo);

    /**
     * 查询当前用户、指定就诊人正在进行中的问诊单（0：待接诊，1：问诊中）
     */
    Consultation findFirstByUserIdAndPatientNameAndStatusInOrderByCreateTimeDesc(
            Long userId, String patientName, Collection<Integer> status);

    /**
     * 查询当前用户、指定就诊人最近一次问诊单（不限状态，用于回显接诊结果）
     */
    Consultation findFirstByUserIdAndPatientNameOrderByCreateTimeDesc(Long userId, String patientName);

    /**
     * 查询指定在线问诊订单对应的问诊单
     */
    Consultation findFirstByUserIdAndPatientNameAndOrderIdOrderByCreateTimeDesc(
            Long userId, String patientName, String orderId);

    /**
     * 统计指定状态的问诊单数量
     */
    long countByStatus(Integer status);

    /**
     * 查询已超过有效期、仍处于进行中的问诊单（用于超时自动关闭）
     */
    List<Consultation> findByStatusInAndExpireTimeLessThan(Collection<Integer> status, Date expireTime);
}