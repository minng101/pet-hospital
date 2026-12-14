package com.pet.config;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.pet.entity.*;
import com.pet.mapper.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 演示数据初始化：首次启动（用户表为空）时写入账号、医生、药品、宠物、
 * 排班、预约、病历、住院、疫苗与公告，保证系统一启动就有可演示的业务闭环。
 *
 * <p>所有账号初始密码均为 123456。
 */
@Component
@ConditionalOnProperty(name = "pet.demo-data.enabled", havingValue = "true")
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final SysUserMapper userMapper;
    private final PetMapper petMapper;
    private final DoctorMapper doctorMapper;
    private final DoctorScheduleMapper scheduleMapper;
    private final AppointmentMapper appointmentMapper;
    private final MedicalRecordMapper recordMapper;
    private final PrescriptionMapper prescriptionMapper;
    private final MedicineMapper medicineMapper;
    private final HospitalizationMapper hospitalizationMapper;
    private final VaccinationMapper vaccinationMapper;
    private final ReviewMapper reviewMapper;
    private final NoticeMapper noticeMapper;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(SysUserMapper userMapper, PetMapper petMapper, DoctorMapper doctorMapper,
                           DoctorScheduleMapper scheduleMapper, AppointmentMapper appointmentMapper,
                           MedicalRecordMapper recordMapper, PrescriptionMapper prescriptionMapper,
                           MedicineMapper medicineMapper, HospitalizationMapper hospitalizationMapper,
                           VaccinationMapper vaccinationMapper, ReviewMapper reviewMapper,
                           NoticeMapper noticeMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.petMapper = petMapper;
        this.doctorMapper = doctorMapper;
        this.scheduleMapper = scheduleMapper;
        this.appointmentMapper = appointmentMapper;
        this.recordMapper = recordMapper;
        this.prescriptionMapper = prescriptionMapper;
        this.medicineMapper = medicineMapper;
        this.hospitalizationMapper = hospitalizationMapper;
        this.vaccinationMapper = vaccinationMapper;
        this.reviewMapper = reviewMapper;
        this.noticeMapper = noticeMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userMapper.selectCount(null) > 0) {
            if (userMapper.exists(Wrappers.<SysUser>lambdaQuery()
                    .eq(SysUser::getUsername, "doctor1")
                    .eq(SysUser::getEmail, "doctor1@petclinic.com")
                    .eq(SysUser::getRole, "DOCTOR"))) {
                addDemoSpecialists(LocalDate.now());
            }
            return;
        }
        log.info("首次启动，开始初始化演示数据……");

        SysUser admin = user("admin", "系统管理员", "ADMIN", "13800000000");
        SysUser u1 = user("user1", "张小明", "USER", "13811110001");
        SysUser u2 = user("user2", "李静", "USER", "13811110002");
        SysUser d1 = user("doctor1", "王医生", "DOCTOR", "13900000001");
        SysUser d2 = user("doctor2", "李医生", "DOCTOR", "13900000002");
        SysUser d3 = user("doctor3", "陈医生", "DOCTOR", "13900000003");
        SysUser d4 = user("doctor4", "刘医生", "DOCTOR", "13900000004");

        Doctor wang = doctor("内科", "主任医师", "犬猫内科疾病、消化系统与呼吸系统疾病诊治", "从业 18 年，擅长老年犬猫慢性病管理。", "38.00", d1.getId());
        Doctor li = doctor("外科", "副主任医师", "软组织外科、骨科创伤、绝育手术", "完成各类外科手术 3000 余例。", "50.00", d2.getId());
        Doctor chen = doctor("皮肤科", "主治医师", "过敏性皮炎、真菌与螨虫感染、脱毛症", "专注宠物皮肤病诊疗 8 年。", "30.00", d3.getId());
        Doctor liu = doctor("影像科", "主治医师", "X 光、B 超、心脏彩超影像判读", "负责全院影像检查与报告出具。", "40.00", d4.getId());

        List<Doctor> doctors = List.of(wang, li, chen, liu);
        LocalDate today = LocalDate.now();
        addDemoSpecialists(today);
        for (Doctor doc : doctors) {
            // 同时生成过去 7 天的排班，便于演示「已完成」的历史预约与评价
            for (int i = -7; i < 7; i++) {
                schedule(doc.getId(), today.plusDays(i), "AM", 6);
                schedule(doc.getId(), today.plusDays(i), "PM", 6);
            }
        }

        Pet doudou = pet(u1.getId(), "豆豆", "DOG", "金毛寻回犬", "M", "2021-03-15", "28.50", 1, "对青霉素过敏");
        Pet mimi = pet(u2.getId(), "咪咪", "CAT", "英国短毛猫", "F", "2022-07-01", "4.20", 1, "胆子小，就诊需安抚");
        Pet pidan = pet(u1.getId(), "皮蛋", "DOG", "泰迪", "M", "2020-11-20", "6.80", 0, "有慢性肠胃炎史");

        medicine("阿莫西林克拉维酸钾片", "抗感染", "250mg*10片", "盒", "58.00", 60, 15);
        medicine("头孢氨苄胶囊", "抗感染", "0.25g*12粒", "盒", "42.00", 45, 15);
        medicine("蒙脱石散", "消化系统", "3g*10袋", "盒", "28.00", 80, 20);
        medicine("体内外驱虫药（滴剂）", "驱虫", "2.5ml/支", "支", "88.00", 30, 10);
        medicine("宠物营养膏", "营养保健", "120g", "支", "45.00", 25, 8);
        medicine("氯霉素滴眼液", "眼科", "5ml", "瓶", "26.00", 18, 10);
        medicine("复方酮康唑喷剂", "皮肤科", "60ml", "瓶", "68.00", 12, 10);
        medicine("维生素 B 族片", "营养保健", "100片", "瓶", "35.00", 8, 10);

        DoctorSchedule s1 = scheduleOf(wang.getId(), today, "AM");
        DoctorSchedule s2 = scheduleOf(wang.getId(), today, "PM");
        DoctorSchedule s3 = scheduleOf(li.getId(), today.plusDays(1), "AM");

        Appointment done = appointment(u1.getId(), doudou.getId(), wang.getId(), scheduleOf(wang.getId(), today.minusDays(5), "AM"),
                today.minusDays(5), "AM", "连续两天呕吐、食欲差，精神尚可", "38.00", "DONE");
        Appointment done2 = appointment(u2.getId(), mimi.getId(), chen.getId(), scheduleOf(chen.getId(), today.minusDays(2), "PM"),
                today.minusDays(2), "PM", "背部脱毛、频繁抓挠", "30.00", "DONE");
        appointment(u1.getId(), pidan.getId(), li.getId(), s3, today.plusDays(1), "AM", "右后腿跛行，疑似扭伤", "50.00", "BOOKED");
        appointment(u2.getId(), mimi.getId(), wang.getId(), s1, today, "AM", "今天早上开始打喷嚏、流鼻涕", "38.00", "BOOKED");
        appointment(u2.getId(), mimi.getId(), wang.getId(), s2, today, "AM", "复诊：皮肤用药后情况", "38.00", "CANCELED");

        MedicalRecord rec1 = record(done, "呕吐 2 天，进食后加重，偶有腹泻", "急性胃肠炎", "禁食 12 小时，补液，口服蒙脱石散", "少量多餐，3 天后复查", today.plusDays(3));
        prescription(rec1.getId(), "蒙脱石散", "3g*10袋", "盒", 1, "28.00", "每次半袋，每日 2 次，餐前服用");
        prescription(rec1.getId(), "宠物营养膏", "120g", "支", 1, "45.00", "每日 2 次，每次约 2cm");
        rec1.setMedicineFee(new BigDecimal("73.00"));
        rec1.setTotalFee(new BigDecimal("73.00"));
        recordMapper.updateById(rec1);

        MedicalRecord rec2 = record(done2, "背部及耳后脱毛，夜间抓挠明显", "真菌性皮肤病（疑似马拉色菌感染）", "患处剃毛、外用喷剂，配合药浴", "保持环境干燥，2 周后复诊", today.plusDays(10));
        prescription(rec2.getId(), "复方酮康唑喷剂", "60ml", "瓶", 1, "68.00", "每日 2 次，喷于患处");
        rec2.setMedicineFee(new BigDecimal("68.00"));
        rec2.setTotalFee(new BigDecimal("68.00"));
        recordMapper.updateById(rec2);

        review(done, wang.getId(), u1.getId(), 5, "王医生很耐心，讲解得很清楚，豆豆第二天就不吐了。");
        review(done2, chen.getId(), u2.getId(), 4, "用药后好转明显，就是复诊排队有点久。");

        hospitalization(pidan.getId(), li.getId(), "住院部 A-03", "急性肠胃炎伴脱水，需静脉补液观察", "120.00");

        vaccination(doudou.getId(), "狂犬疫苗", today.minusDays(300), today.plusDays(65), wang.getName());
        vaccination(doudou.getId(), "犬四联疫苗", today.minusDays(340), today.plusDays(25), wang.getName());
        vaccination(mimi.getId(), "猫三联疫苗", today.minusDays(355), today.plusDays(10), chen.getName());

        notice("春季宠物皮肤病高发，请及时驱虫", "近期气温回升，真菌、螨虫感染病例明显增多，建议每月进行一次体外驱虫，发现脱毛、抓挠及时就诊。");
        notice("本院新增中兽医门诊", "每周三、周六上午开设中兽医门诊，可针对慢性病、术后康复进行针灸与中药调理。");
        notice("夜间急诊服务时间调整", "自本周起夜间急诊时间调整为 20:00—次日 08:00，急诊电话 400-000-1234。");

        log.info("演示数据初始化完成：账号 admin / doctor1 / user1，密码均为 123456");
    }

    /* ---------------- 私有辅助方法 ---------------- */

    private void addDemoSpecialists(LocalDate today) {
        addDemoSpecialist("doctor5", "赵医生", "全科与预防保健", "犬猫体检、疫苗接种、寄生虫预防与营养评估",
                "负责日常保健和初诊分诊。", "30.00", today);
        addDemoSpecialist("doctor6", "周医生", "牙科", "口腔检查、牙周病、牙科影像与拔牙评估",
                "负责犬猫口腔诊疗及术后复查。", "45.00", today);
        addDemoSpecialist("doctor7", "孙医生", "急诊与重症", "创伤、呼吸困难、急性中毒的分诊及住院监护",
                "负责急诊评估及重症住院管理。", "60.00", today);
    }

    private void addDemoSpecialist(String username, String name, String department, String specialty,
                                   String intro, String fee, LocalDate today) {
        if (userMapper.exists(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username))) {
            return;
        }
        SysUser account = user(username, name, "DOCTOR", "1390000000" + username.charAt(username.length() - 1));
        Doctor specialist = doctor(department, "执业兽医师", specialty, intro, fee, account.getId());
        for (int i = 0; i < 7; i++) {
            schedule(specialist.getId(), today.plusDays(i), "AM", 6);
            schedule(specialist.getId(), today.plusDays(i), "PM", 6);
        }
    }

    private SysUser user(String username, String realName, String role, String phone) {
        SysUser u = new SysUser();
        u.setUsername(username);
        u.setPassword(passwordEncoder.encode("123456"));
        u.setRealName(realName);
        u.setPhone(phone);
        u.setEmail(username + "@petclinic.com");
        u.setRole(role);
        u.setStatus(1);
        u.setCreateTime(LocalDateTime.now());
        u.setUpdateTime(LocalDateTime.now());
        userMapper.insert(u);
        return u;
    }

    private Doctor doctor(String department, String title, String specialty, String intro, String fee, Long userId) {
        Doctor d = new Doctor();
        d.setUserId(userId);
        d.setName(userMapper.selectById(userId).getRealName());
        d.setTitle(title);
        d.setDepartment(department);
        d.setSpecialty(specialty);
        d.setIntro(intro);
        d.setVisitFee(new BigDecimal(fee));
        d.setStatus(1);
        doctorMapper.insert(d);
        return d;
    }

    private DoctorSchedule schedule(Long doctorId, LocalDate date, String period, int capacity) {
        DoctorSchedule s = new DoctorSchedule();
        s.setDoctorId(doctorId);
        s.setWorkDate(date);
        s.setPeriod(period);
        s.setCapacity(capacity);
        s.setBooked(0);
        s.setStatus(1);
        scheduleMapper.insert(s);
        return s;
    }

    private DoctorSchedule scheduleOf(Long doctorId, LocalDate date, String period) {
        return scheduleMapper.selectOne(com.baomidou.mybatisplus.core.toolkit.Wrappers.<DoctorSchedule>lambdaQuery()
                .eq(DoctorSchedule::getDoctorId, doctorId)
                .eq(DoctorSchedule::getWorkDate, date)
                .eq(DoctorSchedule::getPeriod, period));
    }

    private Pet pet(Long userId, String name, String species, String breed, String gender,
                    String birthday, String weight, int sterilized, String remark) {
        Pet p = new Pet();
        p.setUserId(userId);
        p.setName(name);
        p.setSpecies(species);
        p.setBreed(breed);
        p.setGender(gender);
        p.setBirthday(LocalDate.parse(birthday));
        p.setWeight(new BigDecimal(weight));
        p.setSterilized(sterilized);
        p.setRemark(remark);
        p.setCreateTime(LocalDateTime.now());
        petMapper.insert(p);
        return p;
    }

    private Medicine medicine(String name, String category, String spec, String unit,
                              String price, int stock, int warn) {
        Medicine m = new Medicine();
        m.setName(name);
        m.setCategory(category);
        m.setSpec(spec);
        m.setUnit(unit);
        m.setPrice(new BigDecimal(price));
        m.setStock(stock);
        m.setWarnStock(warn);
        m.setStatus(1);
        m.setCreateTime(LocalDateTime.now());
        medicineMapper.insert(m);
        return m;
    }

    private Appointment appointment(Long userId, Long petId, Long doctorId, DoctorSchedule schedule,
                                    LocalDate date, String period, String symptom, String fee, String status) {
        Appointment a = new Appointment();
        a.setOrderNo("AP" + System.currentTimeMillis() + (int) (Math.random() * 900 + 100));
        a.setUserId(userId);
        a.setPetId(petId);
        a.setDoctorId(doctorId);
        a.setScheduleId(schedule.getId());
        a.setVisitDate(date);
        a.setPeriod(period);
        a.setSymptom(symptom);
        a.setFee(new BigDecimal(fee));
        a.setStatus(status);
        a.setRated("DONE".equals(status) ? 1 : 0);
        a.setCreateTime(LocalDateTime.now().minusDays(5));
        appointmentMapper.insert(a);
        schedule.setBooked(schedule.getBooked() + 1);
        scheduleMapper.updateById(schedule);
        return a;
    }

    private MedicalRecord record(Appointment ap, String chief, String diagnosis, String treatment,
                                 String advice, LocalDate revisit) {
        MedicalRecord r = new MedicalRecord();
        r.setAppointmentId(ap.getId());
        r.setPetId(ap.getPetId());
        r.setDoctorId(ap.getDoctorId());
        r.setChiefComplaint(chief);
        r.setDiagnosis(diagnosis);
        r.setTreatment(treatment);
        r.setAdvice(advice);
        r.setRevisitDate(revisit);
        r.setMedicineFee(BigDecimal.ZERO);
        r.setOtherFee(BigDecimal.ZERO);
        r.setTotalFee(BigDecimal.ZERO);
        r.setCreateTime(LocalDateTime.now().minusDays(5));
        recordMapper.insert(r);
        return r;
    }

    private void prescription(Long recordId, String name, String spec, String unit, int qty,
                              String price, String usage) {
        Prescription p = new Prescription();
        p.setRecordId(recordId);
        Long mid = medicineMapper.selectOne(com.baomidou.mybatisplus.core.toolkit.Wrappers.<Medicine>lambdaQuery()
                .eq(Medicine::getName, name)).getId();
        p.setMedicineId(mid);
        p.setMedicineName(name);
        p.setQuantity(qty);
        p.setUnitPrice(new BigDecimal(price));
        p.setAmount(new BigDecimal(price).multiply(BigDecimal.valueOf(qty)));
        p.setUsageDesc(usage);
        prescriptionMapper.insert(p);
    }

    private void review(Appointment ap, Long doctorId, Long userId, int rating, String content) {
        Review r = new Review();
        r.setAppointmentId(ap.getId());
        r.setDoctorId(doctorId);
        r.setUserId(userId);
        r.setRating(rating);
        r.setContent(content);
        r.setCreateTime(LocalDateTime.now().minusDays(4));
        reviewMapper.insert(r);
    }

    private void hospitalization(Long petId, Long doctorId, String ward, String reason, String fee) {
        Hospitalization h = new Hospitalization();
        h.setPetId(petId);
        h.setDoctorId(doctorId);
        h.setWard(ward);
        h.setReason(reason);
        h.setInDate(LocalDate.now().minusDays(3));
        h.setDailyFee(new BigDecimal(fee));
        h.setTotalFee(BigDecimal.ZERO);
        h.setStatus("IN");
        h.setCreateTime(LocalDateTime.now().minusDays(3));
        hospitalizationMapper.insert(h);
    }

    private void vaccination(Long petId, String name, LocalDate inject, LocalDate next, String vet) {
        Vaccination v = new Vaccination();
        v.setPetId(petId);
        v.setVaccineName(name);
        v.setInjectDate(inject);
        v.setNextDate(next);
        v.setVet(vet);
        v.setCreateTime(LocalDateTime.now());
        vaccinationMapper.insert(v);
    }

    private void notice(String title, String content) {
        Notice n = new Notice();
        n.setTitle(title);
        n.setContent(content);
        n.setAuthor("仁心宠物医院");
        n.setStatus(1);
        n.setCreateTime(LocalDateTime.now());
        noticeMapper.insert(n);
    }
}
