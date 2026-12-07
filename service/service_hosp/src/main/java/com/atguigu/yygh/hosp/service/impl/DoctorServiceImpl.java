package com.atguigu.yygh.hosp.service.impl;

import com.atguigu.yygh.hosp.repository.DoctorRepository;
import com.atguigu.yygh.hosp.service.DoctorService;
import com.atguigu.yygh.model.hosp.Doctor;
import com.atguigu.yygh.vo.hosp.DoctorQueryVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.ExampleMatcher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

/**
 * @author : xsh
 * @create : 2021-04-01 - 0:52
 * @describe:
 */
@Service
@Slf4j
public class DoctorServiceImpl implements DoctorService {

    @Autowired
    private DoctorRepository doctorRepository;

    @Override
    public Page<Doctor> selectPage(Integer page, Integer limit, DoctorQueryVo doctorQueryVo) {
        //管理端按排序号升序展示，未维护排序号的医生排在最后
        Sort sort = Sort.by(Sort.Direction.ASC, "sort");
        Pageable pageable = PageRequest.of(page - 1, limit, sort);

        Doctor doctor = new Doctor();
        BeanUtils.copyProperties(doctorQueryVo, doctor);

        ExampleMatcher matcher = ExampleMatcher.matching()
                .withStringMatcher(ExampleMatcher.StringMatcher.CONTAINING)
                .withIgnoreCase(true);

        Example<Doctor> example = Example.of(doctor, matcher);
        return doctorRepository.findAll(example, pageable);
    }

    @Override
    public Doctor getById(String id) {
        return doctorRepository.findById(id).orElse(null);
    }

    @Override
    public boolean save(Doctor doctor) {
        Doctor existDoctor = doctorRepository.getDoctorByHoscodeAndDepcodeAndDocname(
                doctor.getHoscode(), doctor.getDepcode(), doctor.getDocname());
        if (null != existDoctor) {
            return false;
        }
        doctor.setId(null);
        doctor.setCreateTime(new Date());
        doctor.setUpdateTime(new Date());
        doctor.setIsDeleted(0);
        if (null == doctor.getStatus()) {
            doctor.setStatus(1);
        }
        doctorRepository.save(doctor);
        return true;
    }

    @Override
    public void update(Doctor doctor) {
        Doctor targetDoctor = doctorRepository.findById(doctor.getId()).orElse(null);
        if (null == targetDoctor) {
            return;
        }
        //更新时保留原有的创建时间，其余字段以提交的最新数据为准
        doctor.setCreateTime(targetDoctor.getCreateTime());
        doctor.setUpdateTime(new Date());
        if (null == doctor.getIsDeleted()) {
            doctor.setIsDeleted(0);
        }
        doctorRepository.save(doctor);
    }

    @Override
    public void removeById(String id) {
        doctorRepository.deleteById(id);
    }

    @Override
    public void updateStatus(String id, Integer status) {
        Doctor doctor = doctorRepository.findById(id).orElse(null);
        if (null == doctor) {
            return;
        }
        doctor.setStatus(status);
        doctor.setUpdateTime(new Date());
        doctorRepository.save(doctor);
    }

    @Override
    public List<Doctor> findByDept(String hoscode, String depcode) {
        Doctor doctorQuery = new Doctor();
        doctorQuery.setHoscode(hoscode);
        doctorQuery.setDepcode(depcode);
        Example<Doctor> example = Example.of(doctorQuery);
        return doctorRepository.findAll(example, Sort.by(Sort.Direction.ASC, "sort"));
    }
}