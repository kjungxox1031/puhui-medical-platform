package com.atguigu.yygh.hosp.repository;

import com.atguigu.yygh.model.hosp.MpOrder;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 小程序挂号预约记录
 */
@Repository
public interface MpOrderRepository extends MongoRepository<MpOrder, String> {

    List<MpOrder> findByUserIdAndPatientOrderByCreateTimeDesc(Long userId, String patient);

    /**
     * 统计某科室某医生某时段某就诊日已占用的号数（不含已取消）
     */
    long countByDeptAndDoctorAndPeriodAndSlotDateAndStatusNot(String dept, String doctor,
                                                              String period, String slotDate,
                                                              String status);

    /**
     * 查询同一用户同一就诊人在同一科室下的有效订单（不含已取消），用于重复预约拦截
     */
    List<MpOrder> findByUserIdAndPatientAndDeptAndStatusNot(Long userId, String patient,
                                                            String dept, String status);
}