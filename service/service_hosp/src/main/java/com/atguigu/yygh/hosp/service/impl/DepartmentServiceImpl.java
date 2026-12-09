package com.atguigu.yygh.hosp.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.atguigu.yygh.hosp.repository.DepartmentRepository;
import com.atguigu.yygh.hosp.repository.DoctorRepository;
import com.atguigu.yygh.hosp.repository.ScheduleRepository;
import com.atguigu.yygh.hosp.service.DepartmentService;
import com.atguigu.yygh.model.hosp.Department;
import com.atguigu.yygh.model.hosp.Doctor;
import com.atguigu.yygh.model.hosp.Schedule;
import com.atguigu.yygh.vo.hosp.DepartmentNavVo;
import com.atguigu.yygh.vo.hosp.DepartmentQueryVo;
import com.atguigu.yygh.vo.hosp.DepartmentVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @author : xsh
 * @create : 2021-04-01 - 0:52
 * @describe:
 */
@Service
@Slf4j
public class DepartmentServiceImpl implements DepartmentService {

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private ScheduleRepository scheduleRepository;

    @Autowired
    private DoctorRepository doctorRepository;

    @Override
    public void save(Map<String, Object> paramMap) {
        Department department = JSONObject.parseObject(JSONObject.toJSONString(paramMap), Department.class);
        Department targetDepartment = departmentRepository.getDepartmentByHoscodeAndDepcode(department.getHoscode(), department.getDepcode());
        if (null != targetDepartment) {
            //更新时保留原有的主键与创建时间，其余字段以医院上传的最新数据为准
            department.setId(targetDepartment.getId());
            department.setCreateTime(targetDepartment.getCreateTime());
            department.setUpdateTime(new Date());
            department.setIsDeleted(0);
            departmentRepository.save(department);
        } else {
            department.setCreateTime(new Date());
            department.setUpdateTime(new Date());
            department.setIsDeleted(0);
            departmentRepository.save(department);
        }
    }

    @Override
    public Page<Department> selectPage(Integer page, Integer limit, DepartmentQueryVo departmentQueryVo) {
        //管理端按科室排序号升序展示，未维护排序号的科室排在最后
        Sort sort = Sort.by(Sort.Direction.ASC, "sort");
        //0为第一页
        Pageable pageable = PageRequest.of(page - 1, limit, sort);

        Department department = new Department();
        BeanUtils.copyProperties(departmentQueryVo, department);

        //创建匹配器，即如何使用查询条件
        ExampleMatcher matcher = ExampleMatcher.matching() //构建对象
                .withStringMatcher(ExampleMatcher.StringMatcher.CONTAINING) //改变默认字符串匹配方式：模糊查询
                .withIgnoreCase(true); //改变默认大小写忽略方式：忽略大小写

        //创建实例
        Example<Department> example = Example.of(department, matcher);
        Page<Department> pages = departmentRepository.findAll(example, pageable);
        return pages;
    }

    @Override
    public void remove(String hoscode, String depcode) {
        Department department = departmentRepository.getDepartmentByHoscodeAndDepcode(hoscode, depcode);
        if(null != department) {
            //departmentRepository.delete(department);
            departmentRepository.deleteById(department.getId());
        }
    }

    //根据医院编号，查询医院所有科室列表
    @Override
    public List<DepartmentVo> findDeptTree(String hoscode) {
        //创建list集合，用于最终数据封装
        List<DepartmentVo> result = new ArrayList<>();

        //根据医院编号，查询医院所有科室信息
        Department departmentQuery = new Department();
        departmentQuery.setHoscode(hoscode);
        Example example = Example.of(departmentQuery);
        //所有科室列表 departmentList
        List<Department> departmentList = departmentRepository.findAll(example);

        //根据大科室编号  bigcode 分组，获取每个大科室里面下级子科室
        Map<String, List<Department>> deparmentMap =
                departmentList.stream().collect(Collectors.groupingBy(Department::getBigcode));
        //遍历map集合 deparmentMap
        for(Map.Entry<String,List<Department>> entry : deparmentMap.entrySet()) {
            //大科室编号
            String bigcode = entry.getKey();
            //大科室编号对应的全局数据
            List<Department> deparment1List = entry.getValue();
            //封装大科室
            DepartmentVo departmentVo1 = new DepartmentVo();
            departmentVo1.setDepcode(bigcode);
            departmentVo1.setDepname(deparment1List.get(0).getBigname());

            //封装小科室
            List<DepartmentVo> children = new ArrayList<>();
            for(Department department: deparment1List) {
                DepartmentVo departmentVo2 =  new DepartmentVo();
                departmentVo2.setDepcode(department.getDepcode());
                departmentVo2.setDepname(department.getDepname());
                //封装到list集合
                children.add(departmentVo2);
            }
            //把小科室list集合放到大科室children里面
            departmentVo1.setChildren(children);
            //放到最终result里面
            result.add(departmentVo1);
        }
        //返回
        return result;
    }

    //根据科室编号，和医院编号，查询科室名称
    @Override
    public String getDepName(String hoscode, String depcode) {
        Department department = departmentRepository.getDepartmentByHoscodeAndDepcode(hoscode, depcode);
        if(department != null) {
            return department.getDepname();
        }
        return null;
    }

    @Override
    public Department getDepartment(String hoscode, String depcode) {
        return departmentRepository.getDepartmentByHoscodeAndDepcode(hoscode, depcode);
    }

    @Override
    public List<DepartmentNavVo> findDeptNav(String hoscode) {
        Department departmentQuery = new Department();
        departmentQuery.setHoscode(hoscode);
        Example<Department> example = Example.of(departmentQuery);
        List<Department> departmentList = departmentRepository.findAll(example, Sort.by(Sort.Direction.ASC, "sort"));

        //仅保留启用的科室（未维护状态的历史数据默认启用）
        List<Department> enabledList = departmentList.stream()
                .filter(department -> department.getStatus() == null || department.getStatus() != 0)
                .filter(department -> StringUtils.hasText(department.getBigname()))
                .collect(Collectors.toList());

        //按大科室名称分组
        Map<String, List<Department>> deptGroupMap = enabledList.stream()
                .collect(Collectors.groupingBy(Department::getBigname, LinkedHashMap::new, Collectors.toList()));

        List<DepartmentNavVo> result = new ArrayList<>();
        for (Map.Entry<String, List<Department>> entry : deptGroupMap.entrySet()) {
            List<Department> deptList = entry.getValue();
            DepartmentNavVo navVo = new DepartmentNavVo();
            navVo.setBigname(entry.getKey());
            navVo.setBigcode(deptList.get(0).getBigcode());

            List<DepartmentVo> depVoList = new ArrayList<>();
            for (Department department : deptList) {
                DepartmentVo departmentVo = new DepartmentVo();
                departmentVo.setDepcode(department.getDepcode());
                departmentVo.setDepname(department.getDepname());
                departmentVo.setAddress(department.getAddress());
                departmentVo.setPhone(department.getPhone());
                depVoList.add(departmentVo);
            }
            navVo.setDepList(depVoList);
            result.add(navVo);
        }

        //"全部科室"作为兜底分组排在最后，其余按科室数量倒序
        result.sort((o1, o2) -> {
            boolean firstAll = "全部科室".equals(o1.getBigname());
            boolean secondAll = "全部科室".equals(o2.getBigname());
            if (firstAll != secondAll) {
                return firstAll ? 1 : -1;
            }
            return o2.getDepList().size() - o1.getDepList().size();
        });
        return result;
    }

    @Override
    public void updateDepartment(Department department) {
        Department target = departmentRepository.getDepartmentByHoscodeAndDepcode(department.getHoscode(), department.getDepcode());
        if (null == target) {
            return;
        }
        //科室名称、大科室信息来源于医院上传，不允许在此处覆盖
        target.setIntro(department.getIntro());
        target.setDepLogo(department.getDepLogo());
        target.setAddress(department.getAddress());
        target.setPhone(department.getPhone());
        target.setFeature(department.getFeature());
        target.setSort(department.getSort());
        target.setStatus(department.getStatus());
        target.setNoticeList(department.getNoticeList());
        target.setUpdateTime(new Date());
        departmentRepository.save(target);
    }

    @Override
    public List<Map<String, Object>> findDoctors(String hoscode, String depcode) {
        //先按医生姓名聚合排班信息，用于统计号源与出诊日期
        Map<String, Map<String, Object>> scheduleMap = aggregateSchedule(hoscode, depcode);

        //管理端维护了医生档案时以档案为准，排班信息只用于补充号源
        List<Doctor> doctorList = doctorRepository.findDoctorByHoscodeAndDepcode(hoscode, depcode);
        if (!doctorList.isEmpty()) {
            doctorList.sort((a, b) -> Integer.compare(
                    a.getSort() == null ? Integer.MAX_VALUE : a.getSort(),
                    b.getSort() == null ? Integer.MAX_VALUE : b.getSort()));
            List<Map<String, Object>> result = new ArrayList<>();
            for (Doctor doctor : doctorList) {
                //停用的医生不在用户端展示
                if (doctor.getStatus() != null && doctor.getStatus() == 0) {
                    continue;
                }
                Map<String, Object> scheduleInfo = scheduleMap.get(doctor.getDocname());
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("docname", doctor.getDocname());
                item.put("title", StringUtils.isEmpty(doctor.getTitle()) ? "医师" : doctor.getTitle());
                item.put("skill", doctor.getSkill());
                item.put("intro", doctor.getIntro());
                item.put("avatar", doctor.getAvatar());
                item.put("amount", doctor.getAmount());
                item.put("totalNumber", scheduleInfo == null ? 0 : scheduleInfo.get("totalNumber"));
                item.put("availableNumber", scheduleInfo == null ? 0 : scheduleInfo.get("availableNumber"));
                item.put("workDate", scheduleInfo == null ? null : scheduleInfo.get("workDate"));
                result.add(item);
            }
            return result;
        }

        //未维护医生档案时沿用排班数据兜底
        return new ArrayList<>(scheduleMap.values());
    }

    @Override
    public List<Map<String, Object>> findDoctorList(String hoscode, String depcode, String keyword) {
        List<Doctor> doctorList = StringUtils.isEmpty(depcode)
                ? doctorRepository.findDoctorByHoscode(hoscode)
                : doctorRepository.findDoctorByHoscodeAndDepcode(hoscode, depcode);
        doctorList.sort((a, b) -> Integer.compare(
                a.getSort() == null ? Integer.MAX_VALUE : a.getSort(),
                b.getSort() == null ? Integer.MAX_VALUE : b.getSort()));

        Department departmentQuery = new Department();
        departmentQuery.setHoscode(hoscode);
        Map<String, String> depNameMap = departmentRepository.findAll(Example.of(departmentQuery)).stream()
                .filter(department -> !StringUtils.isEmpty(department.getDepcode()))
                .collect(Collectors.toMap(Department::getDepcode, Department::getDepname, (o1, o2) -> o1));

        Map<String, Map<String, Map<String, Object>>> scheduleCache = new LinkedHashMap<>();

        List<Map<String, Object>> result = new ArrayList<>();
        for (Doctor doctor : doctorList) {
            if (doctor.getStatus() != null && doctor.getStatus() == 0) {
                continue;
            }
            String docDepcode = doctor.getDepcode();
            String docDepname = depNameMap.get(docDepcode);
            if (!StringUtils.isEmpty(keyword)) {
                String kw = keyword.trim();
                boolean hit = (doctor.getDocname() != null && doctor.getDocname().contains(kw))
                        || (docDepname != null && docDepname.contains(kw))
                        || (doctor.getSkill() != null && doctor.getSkill().contains(kw))
                        || (doctor.getTitle() != null && doctor.getTitle().contains(kw));
                if (!hit) {
                    continue;
                }
            }

            Map<String, Object> scheduleInfo = null;
            if (!StringUtils.isEmpty(docDepcode)) {
                Map<String, Map<String, Object>> depSchedule = scheduleCache.get(docDepcode);
                if (depSchedule == null) {
                    depSchedule = aggregateSchedule(hoscode, docDepcode);
                    scheduleCache.put(docDepcode, depSchedule);
                }
                scheduleInfo = depSchedule.get(doctor.getDocname());
            }

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("docname", doctor.getDocname());
            item.put("title", StringUtils.isEmpty(doctor.getTitle()) ? "医师" : doctor.getTitle());
            item.put("depcode", docDepcode);
            item.put("depname", docDepname);
            item.put("skill", doctor.getSkill());
            item.put("intro", doctor.getIntro());
            item.put("avatar", doctor.getAvatar());
            item.put("amount", doctor.getAmount());
            item.put("availableNumber", scheduleInfo == null ? 0 : scheduleInfo.get("availableNumber"));
            item.put("workDate", scheduleInfo == null ? null : scheduleInfo.get("workDate"));
            item.put("serviceCount", scheduleInfo == null || scheduleInfo.get("totalNumber") == null
                    ? 0 : scheduleInfo.get("totalNumber"));

            int seed = Math.abs((doctor.getDocname() == null ? "" : doctor.getDocname()).hashCode());
            item.put("rating", String.format("%.1f", 4.8 + (seed % 3) / 10.0));
            item.put("waitMinutes", 8 + seed % 10);

            result.add(item);
        }
        return result;
    }

    //按医生姓名聚合排班，统计累计放号量、剩余号源以及最近出诊日期
    private Map<String, Map<String, Object>> aggregateSchedule(String hoscode, String depcode) {
        List<Schedule> scheduleList = scheduleRepository.findScheduleByHoscodeAndDepcode(hoscode, depcode);
        Map<String, Map<String, Object>> doctorMap = new LinkedHashMap<>();
        for (Schedule schedule : scheduleList) {
            if (StringUtils.isEmpty(schedule.getDocname())) {
                continue;
            }
            Map<String, Object> doctor = doctorMap.get(schedule.getDocname());
            if (null == doctor) {
                doctor = new LinkedHashMap<>();
                doctor.put("docname", schedule.getDocname());
                doctor.put("title", schedule.getTitle());
                doctor.put("skill", schedule.getSkill());
                doctor.put("totalNumber", 0);
                doctor.put("availableNumber", 0);
                doctor.put("workDate", schedule.getWorkDate());
                doctorMap.put(schedule.getDocname(), doctor);
            }
            doctor.put("totalNumber", (Integer) doctor.get("totalNumber") + (schedule.getReservedNumber() == null ? 0 : schedule.getReservedNumber()));
            doctor.put("availableNumber", (Integer) doctor.get("availableNumber") + (schedule.getAvailableNumber() == null ? 0 : schedule.getAvailableNumber()));
            if (schedule.getWorkDate() != null && ((Date) doctor.get("workDate")) != null
                    && schedule.getWorkDate().before((Date) doctor.get("workDate"))) {
                doctor.put("workDate", schedule.getWorkDate());
            }
        }
        return doctorMap;
    }
}
