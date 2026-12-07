package com.atguigu.yygh.hosp.service.impl;

import com.atguigu.yygh.hosp.repository.ConsultationRepository;
import com.atguigu.yygh.hosp.repository.DepartmentRepository;
import com.atguigu.yygh.hosp.repository.HospitalRepository;
import com.atguigu.yygh.hosp.service.ConsultationService;
import com.atguigu.yygh.model.hosp.Consultation;
import com.atguigu.yygh.model.hosp.Department;
import com.atguigu.yygh.model.hosp.Hospital;
import com.atguigu.yygh.vo.hosp.ConsultationQueryVo;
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
import org.springframework.util.StringUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Random;

/**
 * @author : xsh
 * @create : 2021-04-01 - 0:52
 * @describe:
 */
@Service
@Slf4j
public class ConsultationServiceImpl implements ConsultationService {

    @Autowired
    private ConsultationRepository consultationRepository;

    @Autowired
    private HospitalRepository hospitalRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Override
    public Page<Consultation> selectPage(Integer page, Integer limit, ConsultationQueryVo consultationQueryVo) {
        //管理端按提交时间倒序展示，最新的问诊单排在最前面
        Sort sort = Sort.by(Sort.Direction.DESC, "createTime");
        Pageable pageable = PageRequest.of(page - 1, limit, sort);

        Consultation consultation = new Consultation();
        BeanUtils.copyProperties(consultationQueryVo, consultation);

        ExampleMatcher matcher = ExampleMatcher.matching()
                .withStringMatcher(ExampleMatcher.StringMatcher.CONTAINING)
                .withIgnoreCase(true);

        Example<Consultation> example = Example.of(consultation, matcher);
        return consultationRepository.findAll(example, pageable);
    }

    @Override
    public Consultation getById(String id) {
        return consultationRepository.findById(id).orElse(null);
    }

    @Override
    public void save(Consultation consultation) {
        consultation.setId(null);
        if (null == consultation.getConsultNo()) {
            consultation.setConsultNo(generateConsultNo());
        }
        if (null == consultation.getStatus()) {
            consultation.setStatus(0);
        }
        consultation.setCreateTime(new Date());
        consultation.setUpdateTime(new Date());
        consultation.setIsDeleted(0);
        consultationRepository.save(consultation);
    }

    @Override
    public void reply(String id, String reply) {
        Consultation consultation = consultationRepository.findById(id).orElse(null);
        if (null == consultation) {
            return;
        }
        consultation.setReply(reply);
        //医生已回复的问诊单由待接诊进入问诊中
        if (null == consultation.getStatus() || consultation.getStatus() == 0) {
            consultation.setStatus(1);
        }
        consultation.setUpdateTime(new Date());
        consultationRepository.save(consultation);
    }

    @Override
    public void complete(String id) {
        Consultation consultation = consultationRepository.findById(id).orElse(null);
        if (null == consultation) {
            return;
        }
        consultation.setStatus(2);
        consultation.setUpdateTime(new Date());
        consultationRepository.save(consultation);
    }

    @Override
    public void cancel(String id, String cancelReason) {
        Consultation consultation = consultationRepository.findById(id).orElse(null);
        if (null == consultation) {
            return;
        }
        consultation.setStatus(3);
        consultation.setCancelReason(cancelReason);
        consultation.setUpdateTime(new Date());
        consultationRepository.save(consultation);
    }

    @Override
    public void removeById(String id) {
        consultationRepository.deleteById(id);
    }

    @Override
    public Page<Consultation> selectPageByUser(Integer page, Integer limit, ConsultationQueryVo consultationQueryVo) {
        //用户端按提交时间倒序展示，只查询当前用户自己的问诊单
        Sort sort = Sort.by(Sort.Direction.DESC, "createTime");
        Pageable pageable = PageRequest.of(page - 1, limit, sort);

        Consultation consultation = new Consultation();
        BeanUtils.copyProperties(consultationQueryVo, consultation);

        ExampleMatcher matcher = ExampleMatcher.matching()
                .withStringMatcher(ExampleMatcher.StringMatcher.CONTAINING)
                .withIgnoreCase(true);

        Example<Consultation> example = Example.of(consultation, matcher);
        return consultationRepository.findAll(example, pageable);
    }

    @Override
    public Consultation getByIdAndUser(String id, Long userId) {
        Consultation consultation = consultationRepository.findById(id).orElse(null);
        if (null == consultation || null == userId || !userId.equals(consultation.getUserId())) {
            return null;
        }
        return consultation;
    }

    @Override
    public void saveByUser(Consultation consultation, Long userId) {
        consultation.setId(null);
        consultation.setUserId(userId);
        //医院名称、科室名称以基础数据为准，避免前端传值与实际数据不一致
        if (!StringUtils.isEmpty(consultation.getHoscode())) {
            Hospital hospital = hospitalRepository.getHospitalByHoscode(consultation.getHoscode());
            if (null != hospital) {
                consultation.setHosname(hospital.getHosname());
            }
        }
        if (!StringUtils.isEmpty(consultation.getHoscode()) && !StringUtils.isEmpty(consultation.getDepcode())) {
            Department department = departmentRepository
                    .getDepartmentByHoscodeAndDepcode(consultation.getHoscode(), consultation.getDepcode());
            if (null != department) {
                consultation.setDepname(department.getDepname());
            }
        }
        if (null == consultation.getConsultNo()) {
            consultation.setConsultNo(generateConsultNo());
        }
        consultation.setStatus(0);
        consultation.setCreateTime(new Date());
        consultation.setUpdateTime(new Date());
        consultation.setIsDeleted(0);
        consultationRepository.save(consultation);
    }

    @Override
    public void cancelByUser(String id, Long userId, String cancelReason) {
        Consultation consultation = getByIdAndUser(id, userId);
        if (null == consultation) {
            return;
        }
        //已完成或已取消的问诊单不允许再次取消
        if (null != consultation.getStatus() && consultation.getStatus() >= 2) {
            return;
        }
        consultation.setStatus(3);
        consultation.setCancelReason(cancelReason);
        consultation.setUpdateTime(new Date());
        consultationRepository.save(consultation);
    }

    //生成问诊单号，格式：WZ + 年月日时分秒 + 4位随机数
    private String generateConsultNo() {
        SimpleDateFormat format = new SimpleDateFormat("yyyyMMddHHmmss");
        int random = new Random().nextInt(9000) + 1000;
        return "WZ" + format.format(new Date()) + random;
    }
}