package com.atguigu.yygh.cmn.service;

import com.atguigu.yygh.model.cmn.Notice;
import com.atguigu.yygh.vo.cmn.NoticeQueryVo;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * @author : xsh
 * @create : 2021-04-20 - 21:00
 * @describe: 公告service
 */
public interface NoticeService extends IService<Notice> {

    /**
     * 公告列表（条件查询带分页）
     * @param pageParam
     * @param noticeQueryVo
     * @return
     */
    IPage<Notice> selectPage(Page<Notice> pageParam, NoticeQueryVo noticeQueryVo);

    /**
     * 用户端根据公告类型查询已发布公告
     * @param type 1：平台公告 2：停诊公告
     * @return
     */
    List<Notice> findByType(Integer type);

    /**
     * 公告详情
     * @param id
     * @return
     */
    Notice getNoticeDetail(Long id);
}