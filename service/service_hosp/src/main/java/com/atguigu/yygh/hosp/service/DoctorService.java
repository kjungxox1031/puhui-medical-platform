package com.atguigu.yygh.hosp.service;

import com.atguigu.yygh.model.hosp.Doctor;
import com.atguigu.yygh.vo.hosp.DoctorQueryVo;
import org.springframework.data.domain.Page;

import java.util.List;

/**
 * @author : xsh
 * @create : 2021-04-01 - 0:52
 * @describe:
 */
public interface DoctorService {

    /**
     * 分页查询医生信息
     * @param page 当前页码
     * @param limit 每页记录数
     * @param doctorQueryVo 查询条件
     * @return
     */
    Page<Doctor> selectPage(Integer page, Integer limit, DoctorQueryVo doctorQueryVo);

    /**
     * 查询医生详情
     * @param id
     * @return
     */
    Doctor getById(String id);

    /**
     * 新增医生
     * @param doctor
     * @return 该科室下是否已存在同名医生
     */
    boolean save(Doctor doctor);

    /**
     * 修改医生信息
     * @param doctor
     */
    void update(Doctor doctor);

    /**
     * 删除医生
     * @param id
     */
    void removeById(String id);

    /**
     * 修改医生状态
     * @param id
     * @param status
     */
    void updateStatus(String id, Integer status);

    /**
     * 根据医院与科室查询医生列表
     * @param hoscode
     * @param depcode
     * @return
     */
    List<Doctor> findByDept(String hoscode, String depcode);
}