package com.atguigu.yygh.hosp.repository;

import com.atguigu.yygh.model.hosp.Doctor;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * @author : xsh
 * @create : 2021-04-01 - 0:52
 * @describe:
 */
@Repository
public interface DoctorRepository extends MongoRepository<Doctor, String> {

    Doctor getDoctorByHoscodeAndDepcodeAndDocname(String hoscode, String depcode, String docname);

    List<Doctor> findDoctorByHoscodeAndDepcode(String hoscode, String depcode);

    List<Doctor> findDoctorByHoscode(String hoscode);
}
