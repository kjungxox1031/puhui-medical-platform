package com.atguigu.yygh.hosp.repository;

import com.atguigu.yygh.model.hosp.MpReport;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 小程序检查检验报告
 */
@Repository
public interface MpReportRepository extends MongoRepository<MpReport, String> {

    List<MpReport> findByUserIdAndPatientOrderByCreateTimeDesc(Long userId, String patient);
}