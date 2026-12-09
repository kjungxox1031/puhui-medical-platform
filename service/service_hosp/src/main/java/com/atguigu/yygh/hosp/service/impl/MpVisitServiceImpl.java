package com.atguigu.yygh.hosp.service.impl;

import com.atguigu.yygh.hosp.repository.ConsultationRepository;
import com.atguigu.yygh.hosp.repository.DepartmentRepository;
import com.atguigu.yygh.hosp.repository.DoctorRepository;
import com.atguigu.yygh.hosp.repository.ScheduleRepository;
import com.atguigu.yygh.hosp.repository.MpBillRepository;
import com.atguigu.yygh.hosp.repository.MpOrderRepository;
import com.atguigu.yygh.hosp.repository.MpReportRepository;
import com.atguigu.yygh.hosp.service.MpVisitService;
import com.atguigu.yygh.model.hosp.ConsultMessage;
import com.atguigu.yygh.model.hosp.Department;
import com.atguigu.yygh.model.hosp.Doctor;
import com.atguigu.yygh.model.hosp.Schedule;
import com.atguigu.yygh.model.hosp.Consultation;
import com.atguigu.yygh.model.hosp.MpBill;
import com.atguigu.yygh.model.hosp.MpOrder;
import com.atguigu.yygh.model.hosp.MpReport;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 小程序就诊服务实现
 */
@Service
@Slf4j
public class MpVisitServiceImpl implements MpVisitService {

    private static final String DEFAULT_PATIENT = "测试患者A";
    private static final String DEFAULT_HOSCODE = "1000_0";

    private static final String BILL_UNPAID = "待缴费";

    private static final String BILL_PAID = "已缴费";

    private static final String IMAGE_PREFIX = "data:image";

    private static final String SLOT_SEPARATOR = "#";

    private static final String PERIOD_ONLINE = "online";

    private static final String VISIT_ONLINE = "online";

    private static final String VISIT_OFFLINE = "offline";

    private static final BigDecimal ONLINE_FEE = BigDecimal.valueOf(20);

    private static final int AM_BASE_LEFT = 12;

    private static final int PM_BASE_LEFT = 5;

    private static final Map<String, String[][]> DEPT_DOCTORS = new LinkedHashMap<>();

    static {
        DEPT_DOCTORS.put("心内科", new String[][]{
                {"李主任", "25", "专家号", String.valueOf(AM_BASE_LEFT), String.valueOf(PM_BASE_LEFT)},
                {"刘副主任", "25", "专家号", "0", "3"}
        });
        DEPT_DOCTORS.put("消化内科", new String[][]{
                {"王医师", "15", "普通号", String.valueOf(AM_BASE_LEFT), String.valueOf(PM_BASE_LEFT)},
                {"陈医师", "15", "普通号", "0", "3"}
        });
        DEPT_DOCTORS.put("骨科", new String[][]{
                {"张主任", "25", "专家号", String.valueOf(AM_BASE_LEFT), String.valueOf(PM_BASE_LEFT)},
                {"孙医师", "15", "普通号", "0", "3"}
        });
        DEPT_DOCTORS.put("皮肤专科", new String[][]{
                {"赵医师", "20", "特色门诊", String.valueOf(AM_BASE_LEFT), String.valueOf(PM_BASE_LEFT)},
                {"周医师", "20", "特色门诊", "0", "3"}
        });
    }

    private static final String[][] DEFAULT_DOCTORS = new String[][]{
            {"值班医生", "15", "普通号", String.valueOf(AM_BASE_LEFT), String.valueOf(PM_BASE_LEFT)}
    };

    /**
     * 分诊规则：科室、推荐医生、就医建议、关键词
     */
    private static final String[][] TRIAGE_RULES = new String[][]{
            {"心内科", "李主任", "建议尽快到心内科就诊，完善心电图与心脏彩超检查，避免剧烈运动",
                    "胸闷", "心悸", "胸痛", "心慌", "心跳", "血压", "心脏", "气短", "喘不上气"},
            {"消化内科", "王医师", "建议消化内科就诊，就诊前保持空腹，便于完成血液与胃肠相关检查",
                    "腹痛", "胃痛", "反酸", "腹泻", "恶心", "呕吐", "消化", "腹胀", "食欲"},
            {"骨科", "张主任", "建议骨科就诊，可先行 X 线或 CT 检查明确骨质与关节情况，注意减少负重",
                    "关节", "腰", "腿", "膝", "颈", "肩", "骨折", "扭伤", "骨质", "麻木"},
            {"皮肤专科", "赵医师", "建议皮肤专科就诊，避免抓挠与自行用药，保持局部清洁干燥",
                    "皮肤", "疹", "痒", "过敏", "红疹", "痘", "湿疹", "脱皮", "斑点"}
    };

    @Autowired
    private MpReportRepository mpReportRepository;

    @Autowired
    private MpBillRepository mpBillRepository;

    @Autowired
    private MpOrderRepository mpOrderRepository;

    @Autowired
    private ConsultationRepository consultationRepository;

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private ScheduleRepository scheduleRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Override
    public Map<String, Object> init(Long userId, String patient, Map<String, String> patientInfo) {
        if (null == userId) {
            Map<String, Object> guest = new LinkedHashMap<>();
            guest.put("reports", new ArrayList<>());
            guest.put("bills", new ArrayList<>());
            guest.put("orders", new ArrayList<>());
            Map<String, Object> consult = new LinkedHashMap<>();
            consult.put("messages", new ArrayList<>());
            guest.put("consult", consult);
            return guest;
        }
        Long uid = userId;
        String name = patientName(patient);
        ensureSeedData(uid, name);

        Consultation current = currentConsultation(uid, name);
        if (null != current) {
            fillPatientInfo(current, patientInfo);
            consultationRepository.save(current);
        }

        List<Map<String, Object>> reports = new ArrayList<>();
        for (MpReport report : mpReportRepository.findByUserIdAndPatientOrderByCreateTimeDesc(uid, name)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("report_id", report.getReportId());
            item.put("title", report.getTitle());
            item.put("status", report.getStatus());
            item.put("dept_name", report.getDeptName());
            item.put("doctor", report.getDoctor());
            item.put("report_time", report.getReportTime());
            item.put("conclusion", report.getConclusion());
            item.put("items", report.getItems() == null ? new ArrayList<>() : report.getItems());
            reports.add(item);
        }

        List<Map<String, Object>> bills = new ArrayList<>();
        for (MpBill bill : mpBillRepository.findByUserIdAndPatientOrderByCreateTimeDesc(uid, name)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("bill_id", bill.getBillId());
            item.put("title", bill.getTitle());
            item.put("dept", bill.getDept());
            item.put("time", bill.getTime());
            item.put("amount", bill.getAmount());
            item.put("status", bill.getStatus());
            item.put("pay_time", bill.getPayTime());
            item.put("pay_way", bill.getPayWay());
            item.put("invoice_time", bill.getInvoiceTime());
            bills.add(item);
        }

        List<Map<String, Object>> orders = new ArrayList<>();
        for (MpOrder order : mpOrderRepository.findByUserIdAndPatientOrderByCreateTimeDesc(uid, name)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("order_id", order.getOrderId());
            item.put("dept", order.getDept());
            item.put("doctor", order.getDoctor());
            item.put("status", order.getStatus());
            item.put("period", order.getPeriod());
            item.put("slot_date", order.getSlotDate());
            item.put("fee", order.getFee());
            item.put("account", order.getAccount());
            item.put("bill_id", StringUtils.isEmpty(order.getBillId()) ? "" : order.getBillId());
            item.put("visit_type", StringUtils.isEmpty(order.getVisitType()) ? "offline" : order.getVisitType());
            item.put("pay_status", payStatusOf(uid, order));
            String payWay = "";
            String invoiceTime = "";
            if (!StringUtils.isEmpty(order.getBillId())) {
                MpBill paidBill = mpBillRepository.findFirstByUserIdAndBillId(uid, order.getBillId());
                if (null != paidBill) {
                    payWay = StringUtils.isEmpty(paidBill.getPayWay()) ? "" : paidBill.getPayWay();
                    invoiceTime = null == paidBill.getInvoiceTime() ? "" : paidBill.getInvoiceTime();
                }
            }
            item.put("pay_way", payWay);
            item.put("invoice_time", invoiceTime);
            orders.add(item);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("reports", reports);
        data.put("bills", bills);
        data.put("orders", orders);
        data.put("consult", buildConsult(uid, name));
        return data;
    }

    @Override
    public boolean register(Long userId, String patient, String dept, String doctor, String slotId, String period) {
        Long uid = userId == null ? 0L : userId;
        String name = patientName(patient);
        String deptName = dept;
        String doctorName = doctor;
        String depcode = null;
        if (!StringUtils.isEmpty(slotId)) {
            int idx = slotId.indexOf(SLOT_SEPARATOR);
            if (idx > 0) {
                String prefix = slotId.substring(0, idx);
                if (prefix.matches("\\d+")) {
                    depcode = prefix;
                    Department department = departmentRepository.getDepartmentByHoscodeAndDepcode(DEFAULT_HOSCODE, depcode);
                    if (null == department) {
                        return false;
                    }
                    if (!StringUtils.isEmpty(department.getDepname())) {
                        deptName = department.getDepname();
                    }
                } else if (StringUtils.isEmpty(deptName)) {
                    deptName = prefix;
                }
                if (StringUtils.isEmpty(doctorName)) {
                    doctorName = slotId.substring(idx + 1);
                }
            } else if (StringUtils.isEmpty(deptName)) {
                deptName = slotId;
            }
        }
        deptName = StringUtils.isEmpty(deptName) ? "全科门诊" : deptName;
        doctorName = StringUtils.isEmpty(doctorName) ? "值班医生" : doctorName;
        String periodValue = normalizePeriod(period);
        boolean online = PERIOD_ONLINE.equals(periodValue);
        String day = today();
        if (!online && null != depcode && !doctorExists(depcode, doctorName)) {
            return false;
        }
        if (hasDuplicateBooking(uid, name, deptName, online ? VISIT_ONLINE : VISIT_OFFLINE)) {
            return false;
        }
        if (!online && !StringUtils.isEmpty(periodValue) && remainingQuota(depcode, deptName, doctorName, periodValue, day) <= 0) {
            return false;
        }
        String periodText = periodText(periodValue);
        Date now = new Date();
        BigDecimal fee = online ? ONLINE_FEE : feeOf(depcode, deptName, doctorName);
        String billId = generateNo("BJ", now);

        MpOrder order = new MpOrder();
        order.setUserId(uid);
        order.setPatient(name);
        order.setOrderId(generateNo("GH", now));
        order.setDept(deptName);
        order.setDoctor(doctorName);
        order.setPeriod(periodValue);
        order.setSlotDate(day);
        order.setFee(fee);
        order.setStatus("已预约");
        order.setAccount(name);
        order.setBillId(billId);
        order.setVisitType(online ? VISIT_ONLINE : VISIT_OFFLINE);
        order.setCreateTime(now);
        order.setUpdateTime(now);
        order.setIsDeleted(0);
        mpOrderRepository.save(order);

        MpBill bill = new MpBill();
        bill.setUserId(uid);
        bill.setPatient(name);
        bill.setBillId(billId);
        bill.setTitle(online
                ? "在线图文问诊（" + doctorName + "）"
                : deptName + "门诊挂号费（" + doctorName + periodText + "）");
        bill.setDept(deptName);
        bill.setTime(formatDateTime(now));
        bill.setAmount(fee);
        bill.setStatus(BILL_UNPAID);
        bill.setCreateTime(now);
        bill.setUpdateTime(now);
        bill.setIsDeleted(0);
        mpBillRepository.save(bill);
        return true;
    }

    @Override
    public boolean pay(Long userId, String billId, String payWay) {
        if (StringUtils.isEmpty(billId)) {
            return false;
        }
        Long uid = userId == null ? 0L : userId;
        MpBill bill = mpBillRepository.findFirstByUserIdAndBillId(uid, billId);
        if (null == bill) {
            return false;
        }
        String way = StringUtils.isEmpty(payWay) ? "微信支付" : payWay;
        if (BILL_PAID.equals(bill.getStatus())) {
            ensureConsultationForPaidOrder(uid, bill, new Date());
            return true;
        }
        Date now = new Date();
        bill.setStatus(BILL_PAID);
        bill.setPayTime(formatDateTime(now));
        bill.setPayWay(way);
        // 缴费成功即开具电子发票
        bill.setInvoiceTime(formatDateTime(now));
        bill.setUpdateTime(now);
        mpBillRepository.save(bill);
        ensureConsultationForPaidOrder(uid, bill, now);
        return true;
    }

    /**
     * 在线问诊订单缴费成功后立即生成「待接诊」问诊单，
     * 医生端才能在后台看到并点击接诊，患者接诊前不允许发送消息
     */
    private void ensureConsultationForPaidOrder(Long userId, MpBill bill, Date now) {
        String patient = patientName(bill.getPatient());
        List<MpOrder> orders = mpOrderRepository.findByUserIdAndPatientOrderByCreateTimeDesc(userId, patient);
        MpOrder target = null;
        for (MpOrder order : orders) {
            if (VISIT_ONLINE.equals(order.getVisitType())
                    && !"已取消".equals(order.getStatus())
                    && bill.getBillId().equals(order.getBillId())) {
                target = order;
                break;
            }
        }
        if (null == target) {
            return;
        }
        Consultation existing = consultationRepository
                .findFirstByUserIdAndPatientNameAndOrderIdOrderByCreateTimeDesc(
                        userId, patient, target.getOrderId());
        if (null != existing) {
            return;
        }
        Consultation consultation = new Consultation();
        consultation.setConsultNo(generateNo("WZ", now));
        consultation.setOrderId(target.getOrderId());
        consultation.setUserId(userId);
        consultation.setPatientName(patient);
        consultation.setHosname("普惠互联网医院");
        consultation.setDepname(StringUtils.isEmpty(target.getDept()) ? "在线图文问诊" : target.getDept());
        consultation.setDocname(StringUtils.isEmpty(target.getDoctor()) ? "值班医生" : target.getDoctor());
        consultation.setAmount(target.getFee());
        consultation.setStatus(0);
        consultation.setCreateTime(now);
        consultation.setUpdateTime(now);
        consultation.setIsDeleted(0);
        consultation.setMessages(new ArrayList<>());
        consultationRepository.save(consultation);
    }

    @Override
    public Map<String, Object> sendConsult(Long userId, String patient, String text, String image, Map<String, String> patientInfo) {
        Long uid = userId == null ? 0L : userId;
        String name = patientName(patient);
        Date now = new Date();
        boolean hasImage = !StringUtils.isEmpty(image);
        String content = hasImage ? image : (text == null ? "" : text);

        MpOrder latestOnline = latestOnlineOrder(uid, name);
        Consultation consultation = currentConsultation(uid, name, latestOnline);
        if (null != consultation && null != consultation.getStatus() && consultation.getStatus() != 1) {
            // 待接诊（0）与已结束（2/3）均不允许患者发消息，只有医生接诊后才能对话
            return null;
        }
        if (null == consultation) {
            consultation = new Consultation();
            consultation.setConsultNo(generateNo("WZ", now));
            consultation.setOrderId(null == latestOnline ? "" : latestOnline.getOrderId());
            consultation.setUserId(uid);
            consultation.setPatientName(name);
            consultation.setHosname("普惠互联网医院");
            consultation.setDepname("在线图文问诊");
            consultation.setDocname("值班医生");
            consultation.setSymptom(hasImage ? "[图片]" : text);
            consultation.setAmount(BigDecimal.ZERO);
            consultation.setStatus(0);
            consultation.setCreateTime(now);
            consultation.setIsDeleted(0);
            consultation.setMessages(new ArrayList<>());
        }
        fillPatientInfo(consultation, patientInfo);
        if (null == consultation.getMessages()) {
            consultation.setMessages(new ArrayList<>());
        }
        consultation.getMessages().add(consultMessage("patient", content, formatTime(now)));
        consultation.setUpdateTime(now);
        consultationRepository.save(consultation);
        return buildConsult(uid, name);
    }

    /**
     * 用小程序提交的就诊人信息补全问诊单（已有值不覆盖），保证后台能看到性别、年龄与联系方式
     */
    private void fillPatientInfo(Consultation consultation, Map<String, String> patientInfo) {
        if (null == patientInfo) {
            return;
        }
        if (null == consultation.getGender()) {
            Integer gender = toInteger(patientInfo.get("gender"));
            if (null != gender && (gender == 1 || gender == 2)) {
                consultation.setGender(gender);
            }
        }
        if (null == consultation.getAge()) {
            Integer age = toInteger(patientInfo.get("age"));
            if (null != age && age > 0) {
                consultation.setAge(age);
            }
        }
        if (StringUtils.isEmpty(consultation.getPatientPhone())) {
            String phone = patientInfo.get("phone");
            if (!StringUtils.isEmpty(phone)) {
                consultation.setPatientPhone(phone);
            }
        }
    }

    private Integer toInteger(String value) {
        if (StringUtils.isEmpty(value)) {
            return null;
        }
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 当前会话对应的问诊单：以最新已支付在线问诊订单为基准按订单号绑定，
     * 未绑定订单号的历史问诊单仅在「待接诊」且创建于该订单之后时沿用，避免新订单沿用上一次已接诊的会话
     */
    private Consultation currentConsultation(Long userId, String patient) {
        return currentConsultation(userId, patient, latestOnlineOrder(userId, patient));
    }

    private Consultation currentConsultation(Long userId, String patient, MpOrder latestOnline) {
        if (null == latestOnline) {
            return consultationRepository.findFirstByUserIdAndPatientNameOrderByCreateTimeDesc(userId, patient);
        }
        Consultation bound = consultationRepository
                .findFirstByUserIdAndPatientNameAndOrderIdOrderByCreateTimeDesc(
                        userId, patient, latestOnline.getOrderId());
        if (null != bound) {
            return bound;
        }
        Consultation legacy = consultationRepository
                .findFirstByUserIdAndPatientNameOrderByCreateTimeDesc(userId, patient);
        if (null != legacy && StringUtils.isEmpty(legacy.getOrderId())
                && null != legacy.getStatus() && 0 == legacy.getStatus()
                && null != legacy.getCreateTime() && null != latestOnline.getCreateTime()
                && !legacy.getCreateTime().before(latestOnline.getCreateTime())) {
            legacy.setOrderId(latestOnline.getOrderId());
            consultationRepository.save(legacy);
            return legacy;
        }
        return null;
    }

    private MpOrder latestOnlineOrder(Long userId, String patient) {
        List<MpOrder> orders = mpOrderRepository.findByUserIdAndPatientOrderByCreateTimeDesc(userId, patient);
        for (MpOrder order : orders) {
            if (VISIT_ONLINE.equals(order.getVisitType())
                    && !"已取消".equals(order.getStatus())
                    && "paid".equals(payStatusOf(userId, order))) {
                return order;
            }
        }
        return null;
    }

    private Map<String, Object> buildConsult(Long userId, String patient) {
        Consultation consultation = currentConsultation(userId, patient);
        List<Map<String, Object>> messages = new ArrayList<>();
        if (null != consultation) {
            if (consultation.getMessages() != null && !consultation.getMessages().isEmpty()) {
                for (ConsultMessage consultMessage : consultation.getMessages()) {
                    messages.add(messageOf(consultMessage));
                }
            } else if (!StringUtils.isEmpty(consultation.getReply())) {
                messages.add(message("doc", consultation.getReply(), "刚刚"));
            } else if (null != consultation.getStatus() && 1 == consultation.getStatus()) {
                // 仅医生接诊后才出现医生开场白，待接诊阶段不预置任何消息
                messages.add(message("doc", "医生已接诊，请描述当前症状与持续时间，我会尽快为您解答。", "刚刚"));
            }
        }

        Map<String, Object> consult = new LinkedHashMap<>();
        consult.put("messages", messages);
        if (null != consultation) {
            consult.put("consult_no", consultation.getConsultNo());
            consult.put("status", statusText(consultation.getStatus()));
            consult.put("status_code", null == consultation.getStatus() ? 0 : consultation.getStatus());
            consult.put("order_id", StringUtils.isEmpty(consultation.getOrderId()) ? "" : consultation.getOrderId());
        }
        return consult;
    }

    private Map<String, Object> message(String sender, String text, String time) {
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("sender", sender);
        message.put("text", text);
        message.put("time", time);
        return message;
    }

    /**
     * 图片消息在库中存 dataUrl，出参时转换为小程序可渲染的 image 类型
     */
    private Map<String, Object> messageOf(ConsultMessage consultMessage) {
        String text = consultMessage.getText();
        if (null != text && text.startsWith(IMAGE_PREFIX)) {
            Map<String, Object> message = message(consultMessage.getSender(), "[图片]", consultMessage.getTime());
            message.put("type", "image");
            message.put("image", text);
            return message;
        }
        return message(consultMessage.getSender(), text, consultMessage.getTime());
    }

    private ConsultMessage consultMessage(String sender, String text, String time) {
        ConsultMessage message = new ConsultMessage();
        message.setSender(sender);
        message.setText(text);
        message.setTime(time);
        return message;
    }

    @Override
    public Map<String, Object> triage(String symptom) {
        String input = symptom == null ? "" : symptom.trim();
        String dept = "全科门诊";
        String doctor = "值班医生";
        String tip = "症状暂未匹配到明确专科，建议先到全科门诊由医生初诊分诊，必要时再转专科";
        int bestScore = 0;
        for (String[] rule : TRIAGE_RULES) {
            int score = 0;
            for (int i = 3; i < rule.length; i++) {
                if (input.contains(rule[i])) {
                    score++;
                }
            }
            if (score > bestScore) {
                bestScore = score;
                dept = rule[0];
                doctor = rule[1];
                tip = rule[2];
            }
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("dept", dept);
        data.put("doctor", doctor);
        data.put("tip", tip);
        data.put("matched", bestScore > 0);
        data.put("symptom", input);
        return data;
    }

    @Override
    public List<Map<String, Object>> slots(String dept, String depcode) {
        if (!StringUtils.isEmpty(depcode)) {
            List<Map<String, Object>> realList = realDoctorSlots(depcode);
            if (!realList.isEmpty()) {
                return realList;
            }
        }
        String deptName = StringUtils.isEmpty(dept) ? "全科门诊" : dept;
        String[][] doctors = DEPT_DOCTORS.get(deptName);
        if (null == doctors) {
            doctors = DEFAULT_DOCTORS;
        }
        String day = today();
        List<Map<String, Object>> list = new ArrayList<>();
        for (String[] doctor : doctors) {
            String doctorName = doctor[0];
            int amLeft = remaining(deptName, doctorName, "am", day);
            int pmLeft = remaining(deptName, doctorName, "pm", day);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("slot_id", deptName + SLOT_SEPARATOR + doctorName);
            item.put("dept", deptName);
            item.put("doctor", doctorName);
            item.put("fee", new BigDecimal(doctor[1]));
            item.put("title", doctor[2] + " · 今日出诊");
            item.put("am_label", "上午 08:30-11:30");
            item.put("am_left", amLeft);
            item.put("pm_label", "下午 13:30-17:00");
            item.put("pm_left", pmLeft);
            list.add(item);
        }
        return list;
    }

    //按真实科室编码返回号源：医生优先取自 Doctor 集合，未维护档案时以排班医生为准
    private List<Map<String, Object>> realDoctorSlots(String depcode) {
        List<Map<String, Object>> list = new ArrayList<>();
        List<Doctor> doctors = doctorRepository.findDoctorByHoscodeAndDepcode(DEFAULT_HOSCODE, depcode);
        Department department = departmentRepository.getDepartmentByHoscodeAndDepcode(DEFAULT_HOSCODE, depcode);
        String deptName = null == department || StringUtils.isEmpty(department.getDepname())
                ? depcode : department.getDepname();

        Map<String, Map<String, Object>> quotaMap = new LinkedHashMap<>();
        List<Schedule> schedules = scheduleRepository.findScheduleByHoscodeAndDepcode(DEFAULT_HOSCODE, depcode);
        for (Schedule schedule : schedules) {
            if (StringUtils.isEmpty(schedule.getDocname())) {
                continue;
            }
            Map<String, Object> quota = quotaMap.get(schedule.getDocname());
            if (null == quota) {
                quota = new LinkedHashMap<>();
                quota.put("am", 0);
                quota.put("pm", 0);
                quota.put("amount", schedule.getAmount());
                quota.put("title", schedule.getTitle());
                quotaMap.put(schedule.getDocname(), quota);
            }
            int available = null == schedule.getAvailableNumber() ? 0 : schedule.getAvailableNumber();
            String key = null != schedule.getWorkTime() && 1 == schedule.getWorkTime() ? "pm" : "am";
            quota.put(key, (Integer) quota.get(key) + available);
        }

        String day = today();

        //医生档案未维护时按排班医生生成号源，避免用户端只看到「值班医生」
        if (null == doctors || doctors.isEmpty()) {
            for (Map.Entry<String, Map<String, Object>> entry : quotaMap.entrySet()) {
                String docname = entry.getKey();
                Map<String, Object> quota = entry.getValue();
                int amLeft = (Integer) quota.get("am");
                int pmLeft = (Integer) quota.get("pm");
                if (0 == amLeft && 0 == pmLeft) {
                    amLeft = AM_BASE_LEFT;
                    pmLeft = PM_BASE_LEFT;
                }
                amLeft = (int) Math.max(0, amLeft - mpOrderRepository.countByDeptAndDoctorAndPeriodAndSlotDateAndStatusNot(
                        deptName, docname, "am", day, "已取消"));
                pmLeft = (int) Math.max(0, pmLeft - mpOrderRepository.countByDeptAndDoctorAndPeriodAndSlotDateAndStatusNot(
                        deptName, docname, "pm", day, "已取消"));

                Object amount = quota.get("amount");
                BigDecimal fee = amount instanceof BigDecimal && ((BigDecimal) amount).compareTo(BigDecimal.ZERO) > 0
                        ? (BigDecimal) amount : new BigDecimal("15");
                String title = StringUtils.isEmpty((String) quota.get("title")) ? "医师" : (String) quota.get("title");

                Map<String, Object> item = new LinkedHashMap<>();
                item.put("slot_id", depcode + SLOT_SEPARATOR + docname);
                item.put("dept", deptName);
                item.put("depcode", depcode);
                item.put("doctor", docname);
                item.put("fee", fee);
                item.put("title", title + " · 今日出诊");
                item.put("am_label", "上午 08:30-11:30");
                item.put("am_left", amLeft);
                item.put("pm_label", "下午 13:30-17:00");
                item.put("pm_left", pmLeft);
                list.add(item);
            }
            return list;
        }

        for (Doctor doctor : doctors) {
            if (null != doctor.getStatus() && 0 == doctor.getStatus()) {
                continue;
            }
            Map<String, Object> quota = quotaMap.get(doctor.getDocname());
            int amLeft = AM_BASE_LEFT;
            int pmLeft = PM_BASE_LEFT;
            if (null != quota) {
                amLeft = (Integer) quota.get("am");
                pmLeft = (Integer) quota.get("pm");
                if (0 == amLeft && 0 == pmLeft) {
                    amLeft = AM_BASE_LEFT;
                    pmLeft = PM_BASE_LEFT;
                }
            }
            amLeft = (int) Math.max(0, amLeft - mpOrderRepository.countByDeptAndDoctorAndPeriodAndSlotDateAndStatusNot(
                    deptName, doctor.getDocname(), "am", day, "已取消"));
            pmLeft = (int) Math.max(0, pmLeft - mpOrderRepository.countByDeptAndDoctorAndPeriodAndSlotDateAndStatusNot(
                    deptName, doctor.getDocname(), "pm", day, "已取消"));

            BigDecimal fee = null != doctor.getAmount() && doctor.getAmount().compareTo(BigDecimal.ZERO) > 0
                    ? doctor.getAmount()
                    : (null != quota && null != quota.get("amount") ? (BigDecimal) quota.get("amount") : new BigDecimal("15"));
            String title = StringUtils.isEmpty(doctor.getTitle()) ? "医师" : doctor.getTitle();

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("slot_id", depcode + SLOT_SEPARATOR + doctor.getDocname());
            item.put("dept", deptName);
            item.put("depcode", depcode);
            item.put("doctor", doctor.getDocname());
            item.put("fee", fee);
            item.put("title", title + " · 今日出诊");
            item.put("am_label", "上午 08:30-11:30");
            item.put("am_left", amLeft);
            item.put("pm_label", "下午 13:30-17:00");
            item.put("pm_left", pmLeft);
            list.add(item);
        }
        return list;
    }

    private int remainingQuota(String depcode, String dept, String doctor, String period, String day) {
        if (!StringUtils.isEmpty(depcode)) {
            int base = scheduleQuota(depcode, doctor, period);
            if (base > 0) {
                long booked = mpOrderRepository.countByDeptAndDoctorAndPeriodAndSlotDateAndStatusNot(
                        dept, doctor, period, day, "已取消");
                return (int) Math.max(0, base - booked);
            }
            return 0;
        }
        return remaining(dept, doctor, period, day);
    }

    private int scheduleQuota(String depcode, String doctor, String period) {
        List<Schedule> schedules = scheduleRepository.findScheduleByHoscodeAndDepcode(DEFAULT_HOSCODE, depcode);
        int am = 0;
        int pm = 0;
        for (Schedule schedule : schedules) {
            if (StringUtils.isEmpty(schedule.getDocname()) || !schedule.getDocname().equals(doctor)) {
                continue;
            }
            int available = null == schedule.getAvailableNumber() ? 0 : schedule.getAvailableNumber();
            if (null != schedule.getWorkTime() && 1 == schedule.getWorkTime()) {
                pm += available;
            } else {
                am += available;
            }
        }
        if (0 == am && 0 == pm) {
            return "am".equals(period) ? AM_BASE_LEFT : PM_BASE_LEFT;
        }
        return "am".equals(period) ? am : pm;
    }

    /**
     * 校验医生是否真实存在于该科室（医生档案或排班表中任一处存在即视为有效）
     */
    private boolean doctorExists(String depcode, String doctor) {
        if (StringUtils.isEmpty(doctor)) {
            return false;
        }
        Doctor doc = doctorRepository.getDoctorByHoscodeAndDepcodeAndDocname(DEFAULT_HOSCODE, depcode, doctor);
        if (null != doc) {
            return true;
        }
        List<Schedule> schedules = scheduleRepository.findScheduleByHoscodeAndDepcode(DEFAULT_HOSCODE, depcode);
        for (Schedule schedule : schedules) {
            if (!StringUtils.isEmpty(schedule.getDocname()) && schedule.getDocname().equals(doctor)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 重复预约拦截：同一就诊人同科室同就诊类型下已有未取消订单时不允许再次挂号
     */
    private boolean hasDuplicateBooking(Long uid, String patient, String dept, String visitType) {
        List<MpOrder> exists = mpOrderRepository.findByUserIdAndPatientAndDeptAndStatusNot(uid, patient, dept, "已取消");
        for (MpOrder item : exists) {
            String type = StringUtils.isEmpty(item.getVisitType()) ? VISIT_OFFLINE : item.getVisitType();
            if (type.equals(visitType)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 余号 = 基础号源数 - 该科室该医生该时段当天已挂号数（MongoDB 持久统计）
     */
    private int remaining(String dept, String doctor, String period, String day) {
        int base = baseQuota(dept, doctor, period);
        if (base <= 0) {
            return 0;
        }
        long booked = mpOrderRepository.countByDeptAndDoctorAndPeriodAndSlotDateAndStatusNot(
                dept, doctor, period, day, "已取消");
        return (int) Math.max(0, base - booked);
    }

    private int baseQuota(String dept, String doctor, String period) {
        String[][] doctors = DEPT_DOCTORS.get(dept);
        if (null == doctors) {
            doctors = DEFAULT_DOCTORS;
        }
        for (String[] item : doctors) {
            if (item[0].equals(doctor)) {
                return Integer.parseInt("am".equals(period) ? item[3] : item[4]);
            }
        }
        return "am".equals(period) ? AM_BASE_LEFT : PM_BASE_LEFT;
    }

    private String today() {
        return new SimpleDateFormat("yyyyMMdd").format(new Date());
    }

    private String normalizePeriod(String period) {
        if (StringUtils.isEmpty(period)) {
            return "";
        }
        String value = period.trim().toLowerCase();
        if ("online".equals(value) || "在线问诊".equals(value) || "图文问诊".equals(value)) {
            return PERIOD_ONLINE;
        }
        if ("am".equals(value) || "上午".equals(value)) {
            return "am";
        }
        if ("pm".equals(value) || "下午".equals(value)) {
            return "pm";
        }
        return "";
    }

    private String periodText(String period) {
        if (PERIOD_ONLINE.equals(period)) {
            return " · 在线图文问诊";
        }
        if ("am".equals(period)) {
            return " · 上午";
        }
        if ("pm".equals(period)) {
            return " · 下午";
        }
        return "";
    }

    private String statusText(Integer status) {
        if (null == status) {
            return "待接诊";
        }
        switch (status) {
            case 1:
                return "问诊中";
            case 2:
                return "已完成";
            case 3:
                return "已取消";
            default:
                return "待接诊";
        }
    }

    /**
     * 首次进入时为该就诊人生成示例报告与缴费单，便于演示与联调
     */
    private void ensureSeedData(Long userId, String patient) {
        if (mpBillRepository.findByUserIdAndPatientOrderByCreateTimeDesc(userId, patient).isEmpty()) {
            Date now = new Date();
            if ("测试患者B".equals(patient)) {
                mpBillRepository.save(bill(userId, patient, "骨科门诊处方缴费（膝关节X线）", "骨科",
                        BigDecimal.valueOf(120), BILL_UNPAID, now));
            } else {
                mpBillRepository.save(bill(userId, patient, "门诊处方缴费（血常规 + 肝功能）", "消化内科",
                        BigDecimal.valueOf(86.5), BILL_UNPAID, now));
                mpBillRepository.save(bill(userId, patient, "胸部CT平扫", "心内科",
                        BigDecimal.valueOf(320), BILL_PAID, new Date(now.getTime() - 24 * 3600 * 1000L)));
            }
        }
        if (mpReportRepository.findByUserIdAndPatientOrderByCreateTimeDesc(userId, patient).isEmpty()) {
            Date now = new Date();
            if ("测试患者B".equals(patient)) {
                mpReportRepository.save(report(userId, patient, "膝关节X线检查报告", "骨科", "张主任",
                        new Date(now.getTime() - 24 * 3600 * 1000L),
                        "双膝关节间隙略窄，未见明显骨折征象，建议骨科门诊随诊",
                        item("骨密度T值", "-1.2", "", ">-1.0", "↓"),
                        item("关节间隙", "略窄", "", "≥3", "")));
            } else {
                mpReportRepository.save(report(userId, patient, "血常规检验报告", "消化内科", "王医师",
                        new Date(now.getTime() - 24 * 3600 * 1000L),
                        "白细胞计数轻度升高，考虑轻度感染，建议结合临床症状复查",
                        item("白细胞计数(WBC)", "11.2", "10^9/L", "3.5-9.5", "↑"),
                        item("红细胞计数(RBC)", "4.6", "10^12/L", "4.3-5.8", ""),
                        item("血红蛋白(HGB)", "138", "g/L", "130-175", "")));
                mpReportRepository.save(report(userId, patient, "肝功能检验报告", "消化内科", "王医师",
                        new Date(now.getTime() - 2 * 24 * 3600 * 1000L),
                        "各项指标未见明显异常",
                        item("谷丙转氨酶(ALT)", "28", "U/L", "9-50", ""),
                        item("谷草转氨酶(AST)", "24", "U/L", "15-40", "")));
            }
        }
    }

    private MpBill bill(Long userId, String patient, String title, String dept, BigDecimal amount,
                        String status, Date createTime) {
        MpBill bill = new MpBill();
        bill.setUserId(userId);
        bill.setPatient(patient);
        bill.setBillId(generateNo("BJ", createTime));
        bill.setTitle(title);
        bill.setDept(dept);
        bill.setTime(formatDateTime(createTime));
        bill.setAmount(amount);
        bill.setStatus(status);
        bill.setCreateTime(createTime);
        bill.setUpdateTime(createTime);
        bill.setIsDeleted(0);
        return bill;
    }

    private MpReport report(Long userId, String patient, String title, String deptName, String doctor,
                            Date reportTime, String conclusion, MpReport.Item... items) {
        MpReport report = new MpReport();
        report.setUserId(userId);
        report.setPatient(patient);
        report.setReportId(generateNo("RP", reportTime));
        report.setTitle(title);
        report.setStatus("已出报告");
        report.setDeptName(deptName);
        report.setDoctor(doctor);
        report.setReportTime(formatDateTime(reportTime));
        report.setConclusion(conclusion);
        report.setItems(Arrays.asList(items));
        report.setCreateTime(reportTime);
        report.setUpdateTime(reportTime);
        report.setIsDeleted(0);
        return report;
    }

    private MpReport.Item item(String name, String value, String unit, String ref, String flag) {
        MpReport.Item item = new MpReport.Item();
        item.setName(name);
        item.setValue(value);
        item.setUnit(unit);
        item.setRef(ref);
        item.setFlag(flag);
        return item;
    }

    private BigDecimal feeOf(String depcode, String dept, String doctor) {
        if (!StringUtils.isEmpty(depcode)) {
            Doctor doc = doctorRepository.getDoctorByHoscodeAndDepcodeAndDocname(DEFAULT_HOSCODE, depcode, doctor);
            if (null != doc && null != doc.getAmount() && doc.getAmount().compareTo(BigDecimal.ZERO) > 0) {
                return doc.getAmount();
            }
            List<Schedule> schedules = scheduleRepository.findScheduleByHoscodeAndDepcode(DEFAULT_HOSCODE, depcode);
            for (Schedule schedule : schedules) {
                if (!StringUtils.isEmpty(schedule.getDocname()) && schedule.getDocname().equals(doctor)
                        && null != schedule.getAmount() && schedule.getAmount().compareTo(BigDecimal.ZERO) > 0) {
                    return schedule.getAmount();
                }
            }
        }
        return feeOf(dept, doctor);
    }

    /**
     * 挂号费与号源列表保持一致：优先取号源中医生的费用，未匹配到时按科室兜底
     */
    private BigDecimal feeOf(String dept, String doctor) {
        String[][] doctors = DEPT_DOCTORS.get(dept);
        if (null == doctors) {
            doctors = DEFAULT_DOCTORS;
        }
        for (String[] item : doctors) {
            if (item[0].equals(doctor)) {
                return new BigDecimal(item[1]);
            }
        }
        return feeOf(dept);
    }

    private BigDecimal feeOf(String dept) {
        if (dept.contains("骨科") || dept.contains("心内")) {
            return BigDecimal.valueOf(25);
        }
        if (dept.contains("皮肤")) {
            return BigDecimal.valueOf(20);
        }
        return BigDecimal.valueOf(15);
    }

    /**
     * 订单缴费状态：以关联缴费单为准，未关联缴费单时视为已缴费
     */
    private String payStatusOf(Long userId, MpOrder order) {
        if (StringUtils.isEmpty(order.getBillId())) {
            return "paid";
        }
        MpBill bill = mpBillRepository.findFirstByUserIdAndBillId(userId, order.getBillId());
        if (null != bill && BILL_UNPAID.equals(bill.getStatus())) {
            return "unpaid";
        }
        return "paid";
    }

    private String patientName(String patient) {
        return StringUtils.isEmpty(patient) ? DEFAULT_PATIENT : patient;
    }

    private String generateNo(String prefix, Date date) {
        SimpleDateFormat format = new SimpleDateFormat("yyyyMMddHHmmss");
        int random = new Random().nextInt(9000) + 1000;
        return prefix + format.format(date) + random;
    }

    private String formatDateTime(Date date) {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm").format(date);
    }

    private String formatTime(Date date) {
        return new SimpleDateFormat("HH:mm").format(date);
    }
}