package com.atguigu.yygh.cmn.service.impl;

import com.atguigu.yygh.cmn.mapper.NoticeMapper;
import com.atguigu.yygh.cmn.service.NoticeService;
import com.atguigu.yygh.model.cmn.Notice;
import com.atguigu.yygh.vo.cmn.NoticeQueryVo;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

/**
 * @author : xsh
 * @create : 2021-04-20 - 21:00
 * @describe: 公告service实现
 */
@Service
public class NoticeServiceImpl extends ServiceImpl<NoticeMapper, Notice> implements NoticeService {

    @Override
    public IPage<Notice> selectPage(Page<Notice> pageParam, NoticeQueryVo noticeQueryVo) {
        QueryWrapper<Notice> wrapper = new QueryWrapper<>();
        if (noticeQueryVo != null) {
            if (!StringUtils.isEmpty(noticeQueryVo.getTitle())) {
                wrapper.like("title", noticeQueryVo.getTitle());
            }
            if (noticeQueryVo.getType() != null) {
                wrapper.eq("type", noticeQueryVo.getType());
            }
            if (noticeQueryVo.getStatus() != null) {
                wrapper.eq("status", noticeQueryVo.getStatus());
            }
        }
        wrapper.orderByDesc("is_top").orderByDesc("create_time");
        return baseMapper.selectPage(pageParam, wrapper);
    }

    @Override
    public List<Notice> findByType(Integer type) {
        QueryWrapper<Notice> wrapper = new QueryWrapper<>();
        wrapper.eq("type", type)
                .eq("status", 1)
                .orderByDesc("is_top")
                .orderByDesc("create_time")
                .last("limit 10");
        return baseMapper.selectList(wrapper);
    }

    @Override
    public Notice getNoticeDetail(Long id) {
        return baseMapper.selectById(id);
    }

    @Override
    public boolean save(Notice entity) {
        entity.setCreateTime(new Date());
        entity.setUpdateTime(new Date());
        entity.setIsDeleted(0);
        if (entity.getStatus() == null) {
            entity.setStatus(0);
        }
        if (entity.getIsTop() == null) {
            entity.setIsTop(0);
        }
        return super.save(entity);
    }

    @Override
    public boolean updateById(Notice entity) {
        entity.setUpdateTime(new Date());
        return super.updateById(entity);
    }
}