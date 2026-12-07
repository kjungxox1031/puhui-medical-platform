package com.atguigu.yygh.hosp.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.atguigu.yygh.cmn.client.DictFeignClient;
import com.atguigu.yygh.hosp.repository.HospitalRepository;
import com.atguigu.yygh.hosp.service.HospitalService;
import com.atguigu.yygh.model.hosp.Hospital;
import com.atguigu.yygh.vo.hosp.HospitalQueryVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author : xsh
 * @create : 2021-03-31 - 23:13
 * @describe:
 */
@Service
@Slf4j
public class HospitalServiceImpl implements HospitalService {

    @Autowired
    private HospitalRepository hospitalRepository;
    @Autowired
    private DictFeignClient dictFeignClient;

    @Override
    public void save(Map<String, Object> paramMap) {
        log.info(JSONObject.toJSONString(paramMap));
        Hospital hospital = JSONObject.parseObject(JSONObject.toJSONString(paramMap), Hospital.class);
        //判断是否存在
        Hospital targetHospital = hospitalRepository.getHospitalByHoscode(hospital.getHoscode());
        if (null != targetHospital) {
            hospital.setId(targetHospital.getId());
            hospital.setStatus(targetHospital.getStatus());
            hospital.setCreateTime(targetHospital.getCreateTime());
            hospital.setUpdateTime(new Date());
            hospital.setIsDeleted(0);
            //医院端同步不传以下字段，同步时保留后台已维护的值，避免被整体覆盖清空
            hospital.setPostcode(keepIfBlank(hospital.getPostcode(), targetHospital.getPostcode()));
            hospital.setPhone(keepIfBlank(hospital.getPhone(), targetHospital.getPhone()));
            hospital.setEmergencyPhone(keepIfBlank(hospital.getEmergencyPhone(), targetHospital.getEmergencyPhone()));
            hospital.setLongitude(keepIfBlank(hospital.getLongitude(), targetHospital.getLongitude()));
            hospital.setLatitude(keepIfBlank(hospital.getLatitude(), targetHospital.getLatitude()));
            hospitalRepository.save(hospital);
        } else {
            //0：未上线 1：已上线
            hospital.setStatus(0);
            hospital.setCreateTime(new Date());
            hospital.setUpdateTime(new Date());
            hospital.setIsDeleted(0);
            hospitalRepository.save(hospital);
        }
    }

    /**
     * 查询医院
     *
     * @param hoscode
     * @return
     */
    @Override
    public Hospital getByHoscode(String hoscode) {
        return hospitalRepository.getHospitalByHoscode(hoscode);
    }

    @Override
    public Page<Hospital> selectPage(Integer page, Integer limit, HospitalQueryVo hospitalQueryVo) {
        Sort sort = Sort.by(Sort.Direction.DESC, "createTime");
        //0为第一页
        Pageable pageable = PageRequest.of(page - 1, limit, sort);

        Hospital hospital = new Hospital();
        BeanUtils.copyProperties(hospitalQueryVo, hospital);
        //param字段初始化为空HashMap(非null)，会被Example当成等值查询条件，导致匹配不到任何文档，需置空并忽略
        hospital.setParam(null);

        //创建匹配器，即如何使用查询条件
        ExampleMatcher matcher = ExampleMatcher.matching() //构建对象
                .withStringMatcher(ExampleMatcher.StringMatcher.CONTAINING) //改变默认字符串匹配方式：模糊查询
                .withIgnoreCase(true) //改变默认大小写忽略方式：忽略大小写
                .withIgnorePaths("param"); //忽略param字段，避免空Map被当作查询条件

        //创建实例
        Example<Hospital> example = Example.of(hospital, matcher);
        Page<Hospital> pages = hospitalRepository.findAll(example, pageable);

        //调用远程服务，获取医院等级信息 完整地址封装
        pages.getContent().stream().forEach(item -> {
            this.setHospitalHosType(item);
        });
        return pages;
    }

    //获取list集合，遍历进行医院等级封装 完整地址封装
    private Hospital setHospitalHosType(Hospital hospital) {
        String hostypeString = this.getNameSafely("Hostype", hospital.getHostype());
        //查询省市区
        String provinceString = this.getNameSafely("", hospital.getProvinceCode());
        String cityString = this.getNameSafely("", hospital.getCityCode());
        String districtString = this.getNameSafely("", hospital.getDistrictCode());
        hospital.getParam().put("hostypeString", hostypeString);
        hospital.getParam().put("fullAddress", provinceString + cityString + districtString + hospital.getAddress());
        return hospital;
    }

    //字典服务异常时降级返回空串，保证医院列表不因远程调用失败而整体不可用
    private String getNameSafely(String parentDictCode, String value) {
        if (null == value || value.trim().isEmpty()) {
            return "";
        }
        try {
            return parentDictCode.isEmpty() ? dictFeignClient.getName(value)
                    : dictFeignClient.getName(parentDictCode, value);
        } catch (Exception e) {
            log.warn("调用数据字典服务失败 parentDictCode={}, value={}", parentDictCode, value, e);
            return "";
        }
    }

    @Override
    public void updateStatus(String id, Integer status) {
        if(status.intValue() == 0 || status.intValue() == 1) {
            Hospital hospital = hospitalRepository.findById(id).get();
            hospital.setStatus(status);
            hospital.setUpdateTime(new Date());
            hospitalRepository.save(hospital);
        }
    }

    @Override
    public void updateHospital(Hospital hospital) {
        if (null == hospital || null == hospital.getId()) {
            return;
        }
        Hospital targetHospital = hospitalRepository.findById(hospital.getId()).orElse(null);
        if (null == targetHospital) {
            return;
        }
        targetHospital.setAddress(hospital.getAddress());
        targetHospital.setPostcode(hospital.getPostcode());
        targetHospital.setPhone(hospital.getPhone());
        targetHospital.setEmergencyPhone(hospital.getEmergencyPhone());
        targetHospital.setIntro(hospital.getIntro());
        targetHospital.setRoute(hospital.getRoute());
        targetHospital.setUpdateTime(new Date());
        hospitalRepository.save(targetHospital);
    }

    @Override
    public Map<String, Object> show(String id) {
        Map<String, Object> result = new HashMap<>();
        Hospital hospital = this.setHospitalHosType(hospitalRepository.findById(id).get());
        result.put("hospital", hospital);
        //单独处理更直观 预约信息
        result.put("bookingRule", hospital.getBookingRule());

        //预约信息已在result内封装了返回结果，hospital内不需要重复返回 置为null
        hospital.setBookingRule(null);
        return result;
    }

    public String getName(String hoscode) {
        Hospital hospital = hospitalRepository.getHospitalByHoscode(hoscode);
        if(null != hospital) {
            return hospital.getHosname();
        }
        return "";
    }

    @Override
    public List<Hospital> findByHosname(String hosname) {
        return hospitalRepository.findHospitalByHosnameLike(hosname);
    }

    @Override
    public Map<String, Object> item(String hoscode) {
        Map<String, Object> result = new HashMap<>();
        //医院详情
        Hospital hospital = this.setHospitalHosType(this.getByHoscode(hoscode));
        result.put("hospital", hospital);
        //预约规则
        result.put("bookingRule", hospital.getBookingRule());
        //不需要重复返回
        hospital.setBookingRule(null);
        return result;
    }

    /**
     * 医院端同步未传该字段时，沿用库中后台已维护的原值
     */
    private String keepIfBlank(String newValue, String oldValue) {
        if (null == newValue || newValue.trim().isEmpty()) {
            return oldValue;
        }
        return newValue;
    }
}