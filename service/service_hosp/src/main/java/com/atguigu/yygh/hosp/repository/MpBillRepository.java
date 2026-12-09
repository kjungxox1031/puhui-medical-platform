package com.atguigu.yygh.hosp.repository;

import com.atguigu.yygh.model.hosp.MpBill;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 小程序门诊缴费单
 */
@Repository
public interface MpBillRepository extends MongoRepository<MpBill, String> {

    List<MpBill> findByUserIdAndPatientOrderByCreateTimeDesc(Long userId, String patient);

    MpBill findFirstByUserIdAndBillId(Long userId, String billId);
}