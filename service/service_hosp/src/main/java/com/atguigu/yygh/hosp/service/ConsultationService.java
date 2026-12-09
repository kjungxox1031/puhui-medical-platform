package com.atguigu.yygh.hosp.service;

import com.atguigu.yygh.model.hosp.Consultation;
import com.atguigu.yygh.vo.hosp.ConsultationQueryVo;
import org.springframework.data.domain.Page;

/**
 * @author : xsh
 * @create : 2021-04-01 - 0:52
 * @describe:
 */
public interface ConsultationService {

    /**
     * 分页查询问诊记录
     * @param page 当前页码
     * @param limit 每页记录数
     * @param consultationQueryVo 查询条件
     * @return
     */
    Page<Consultation> selectPage(Integer page, Integer limit, ConsultationQueryVo consultationQueryVo);

    /**
     * 查询问诊详情
     * @param id
     * @return
     */
    Consultation getById(String id);

    /**
     * 新增问诊单
     * @param consultation
     */
    void save(Consultation consultation);

    /**
     * 医生回复问诊
     * @param id
     * @param reply
     */
    void reply(String id, String reply);

    /**
     * 完成问诊
     * @param id
     */
    void complete(String id);

    /**
     * 取消问诊
     * @param id
     * @param cancelReason
     */
    void cancel(String id, String cancelReason);

    /**
     * 删除问诊记录
     * @param id
     */
    void removeById(String id);

    /**
     * 接诊：待接诊的问诊单转为问诊中
     * @param id
     */
    void accept(String id);

    /**
     * 统计待接诊的问诊单数量（用于运营看板提示）
     * @return
     */
    long countPending();

    /**
     * 分页查询当前用户的问诊记录
     * @param page 当前页码
     * @param limit 每页记录数
     * @param consultationQueryVo 查询条件（用户id由服务端填充）
     * @return
     */
    Page<Consultation> selectPageByUser(Integer page, Integer limit, ConsultationQueryVo consultationQueryVo);

    /**
     * 查询当前用户的问诊详情
     * @param id 问诊id
     * @param userId 当前用户id
     * @return
     */
    Consultation getByIdAndUser(String id, Long userId);

    /**
     * 用户提交问诊单，服务端补齐用户id与医院、科室名称
     * @param consultation
     * @param userId 当前用户id
     */
    void saveByUser(Consultation consultation, Long userId);

    /**
     * 用户取消问诊
     * @param id 问诊id
     * @param userId 当前用户id
     * @param cancelReason 取消原因
     */
    void cancelByUser(String id, Long userId, String cancelReason);
}