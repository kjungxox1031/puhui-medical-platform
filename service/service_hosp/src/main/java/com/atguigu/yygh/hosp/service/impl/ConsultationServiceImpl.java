package com.atguigu.yygh.hosp.service.impl;

import com.atguigu.yygh.hosp.repository.ConsultationRepository;
import com.atguigu.yygh.hosp.repository.DepartmentRepository;
import com.atguigu.yygh.hosp.repository.HospitalRepository;
import com.atguigu.yygh.hosp.service.ConsultationService;
import com.atguigu.yygh.model.hosp.Consultation;
import com.atguigu.yygh.model.hosp.ConsultMessage;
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Random;

/**
 * @author : xsh
 * @create : 2021-04-01 - 0:52
 * @describe:
 */
@Service
@Slf4j
public class ConsultationServiceImpl implements ConsultationService {

    //在线问诊有效期（天），患者提交后 3 天内医生未接诊则自动取消
    private static final long CONSULT_VALID_DAYS = 3;

    //接诊后回话有效期（小时），到期系统自动完成订单
    private static final long REPLY_VALID_HOURS = 48;

    @Autowired
    private ConsultationRepository consultationRepository;

    @Autowired
    private HospitalRepository hospitalRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Override
    public Page<Consultation> selectPage(Integer page, Integer limit, ConsultationQueryVo consultationQueryVo) {
        //查询前先关闭已超过有效期的问诊单，保证列表状态与业务规则一致
        expireOverdue();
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
        if (null == consultation.getRefundStatus()) {
            consultation.setRefundStatus(0);
        }
        consultation.setCreateTime(new Date());
        consultation.setExpireTime(calcExpireTime(consultation.getCreateTime()));
        consultation.setUpdateTime(new Date());
        consultation.setIsDeleted(0);
        consultationRepository.save(consultation);
    }

    @Override
    public void accept(String id) {
        Consultation consultation = consultationRepository.findById(id).orElse(null);
        //仅待接诊的问诊单可以接诊
        if (null == consultation || null == consultation.getStatus() || consultation.getStatus() != 0) {
            return;
        }
        Date now = new Date();
        consultation.setStatus(1);
        consultation.setAcceptTime(now);
        //接诊后回话有效期从接诊时刻起算 48 小时，到期系统自动完成订单
        consultation.setExpireTime(calcReplyExpireTime(now));
        consultation.setUpdateTime(now);
        consultationRepository.save(consultation);
    }

    @Override
    public long countPending() {
        return consultationRepository.countByStatus(0);
    }

    @Override
    public void reply(String id, String reply) {
        Consultation consultation = consultationRepository.findById(id).orElse(null);
        if (null == consultation) {
            return;
        }
        //已完成或已取消的问诊单不再接受回复
        if (null != consultation.getStatus() && consultation.getStatus() >= 2) {
            return;
        }
        consultation.setReply(reply);
        //未接诊时医生直接回复，视同接诊
        if (null == consultation.getStatus() || consultation.getStatus() == 0) {
            Date now = new Date();
            consultation.setStatus(1);
            consultation.setAcceptTime(now);
            consultation.setExpireTime(calcReplyExpireTime(now));
        }
        //回复同时写入会话消息，小程序端即可看到医生答复
        if (null == consultation.getMessages()) {
            consultation.setMessages(new ArrayList<>());
        }
        ConsultMessage message = new ConsultMessage();
        message.setSender("doc");
        message.setText(reply);
        message.setTime(new SimpleDateFormat("HH:mm").format(new Date()));
        consultation.getMessages().add(message);
        consultation.setUpdateTime(new Date());
        consultationRepository.save(consultation);
    }

    @Override
    public void complete(String id) {
        Consultation consultation = consultationRepository.findById(id).orElse(null);
        //仅问诊中的问诊单可以完成
        if (null == consultation || null == consultation.getStatus() || consultation.getStatus() != 1) {
            return;
        }
        consultation.setStatus(2);
        consultation.setUpdateTime(new Date());
        consultationRepository.save(consultation);
    }

    @Override
    public void cancel(String id, String cancelReason) {
        Consultation consultation = consultationRepository.findById(id).orElse(null);
        //只有待接诊的问诊单可以取消；已接诊的问诊单需完成或到期自动关闭，避免医生随意终止服务
        if (null == consultation || null == consultation.getStatus() || consultation.getStatus() != 0) {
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
        consultation.setExpireTime(calcExpireTime(consultation.getCreateTime()));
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

    //在线问诊有效期为提交后 3 天
    private Date calcExpireTime(Date createTime) {
        if (null == createTime) {
            createTime = new Date();
        }
        return new Date(createTime.getTime() + CONSULT_VALID_DAYS * 24L * 60 * 60 * 1000);
    }

    //接诊后回话有效期为 48 小时
    private Date calcReplyExpireTime(Date acceptTime) {
        if (null == acceptTime) {
            acceptTime = new Date();
        }
        return new Date(acceptTime.getTime() + REPLY_VALID_HOURS * 60L * 60 * 1000);
    }

    //判断医生是否已提供过诊疗服务（有回复内容或会话中存在医生消息）
    private boolean hasDoctorReply(Consultation consultation) {
        if (!StringUtils.isEmpty(consultation.getReply())) {
            return true;
        }
        List<ConsultMessage> messages = consultation.getMessages();
        if (null == messages) {
            return false;
        }
        for (ConsultMessage message : messages) {
            if ("doc".equals(message.getSender()) && !StringUtils.isEmpty(message.getText())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 关闭已超过有效期的问诊单：
     * 1. 待接诊超过 3 天未接诊：系统自动取消（未产生诊疗服务，不涉及退费）
     * 2. 问诊中超过 48 小时回话有效期：
     *    - 医生已回复：视为诊疗服务已完成，系统自动完成订单
     *    - 医生未回复：未提供诊疗服务，系统自动退费并关闭问诊单
     */
    private void expireOverdue() {
        Date now = new Date();
        List<Consultation> overdue = consultationRepository
                .findByStatusInAndExpireTimeLessThan(Arrays.asList(0, 1), now);
        if (overdue.isEmpty()) {
            return;
        }
        for (Consultation consultation : overdue) {
            if (null != consultation.getStatus() && consultation.getStatus() == 0) {
                consultation.setStatus(3);
                consultation.setCancelReason("超过 3 天有效期未接诊，系统自动取消");
            } else if (hasDoctorReply(consultation)) {
                consultation.setStatus(2);
            } else {
                consultation.setStatus(3);
                consultation.setCancelReason("医生接诊后 48 小时内未回复，系统自动退费");
                consultation.setRefundStatus(1);
                consultation.setRefundTime(now);
            }
            consultation.setUpdateTime(now);
            consultationRepository.save(consultation);
            log.info("问诊单[{}]超过有效期，已自动关闭", consultation.getConsultNo());
        }
    }
}