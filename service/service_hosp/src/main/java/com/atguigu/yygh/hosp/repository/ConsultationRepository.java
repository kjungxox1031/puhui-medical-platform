package com.atguigu.yygh.hosp.repository;

import com.atguigu.yygh.model.hosp.Consultation;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

/**
 * @author : xsh
 * @create : 2021-04-01 - 0:52
 * @describe:
 */
@Repository
public interface ConsultationRepository extends MongoRepository<Consultation, String> {

    Consultation getConsultationByConsultNo(String consultNo);
}