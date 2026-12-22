package com.pet.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.pet.common.BusinessException;
import com.pet.common.Constants;
import com.pet.entity.*;
import com.pet.mapper.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 核心业务服务：预约挂号、接诊开方、住院结算、服务评价。
 *
 * <p>这里的三个方法都带 {@code @Transactional}，因为它们都要同时改动多张表：
 * <ul>
 *   <li>预约：写预约单 + 排班号源 +1，必须一起成功；</li>
 *   <li>接诊：写病历 + 写处方明细 + 扣药品库存 + 预约状态置为已完成；</li>
 *   <li>出院：写住院结算 + 状态流转。</li>
 * </ul>
 */
@Service
public class ClinicService {

    private static final DateTimeFormatter ORDER_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final AppointmentMapper appointmentMapper;
    private final DoctorScheduleMapper scheduleMapper;
    private final DoctorMapper doctorMapper;
    private final PetMapper petMapper;
    private final MedicalRecordMapper recordMapper;
    private final PrescriptionMapper prescriptionMapper;
    private final MedicineMapper medicineMapper;
    private final ReviewMapper reviewMapper;
    private final HospitalizationMapper hospitalizationMapper;

    private final ClinicMessages messages;

    public ClinicService(ClinicMessages messages, AppointmentMapper appointmentMapper,
                         DoctorScheduleMapper scheduleMapper,
                         DoctorMapper doctorMapper,
                         PetMapper petMapper,
                         MedicalRecordMapper recordMapper,
                         PrescriptionMapper prescriptionMapper,
                         MedicineMapper medicineMapper,
                         ReviewMapper reviewMapper,
                         HospitalizationMapper hospitalizationMapper) {
        this.messages = messages;
        this.appointmentMapper = appointmentMapper;
        this.scheduleMapper = scheduleMapper;
        this.doctorMapper = doctorMapper;
        this.petMapper = petMapper;
        this.recordMapper = recordMapper;
        this.prescriptionMapper = prescriptionMapper;
        this.medicineMapper = medicineMapper;
        this.reviewMapper = reviewMapper;
        this.hospitalizationMapper = hospitalizationMapper;
    }

    /* ==================== 预约挂号 ==================== */

    /**
     * 创建预约。
     *
     * <p>校验顺序：宠物归属 → 排班有效性 → 号源余量 → 同宠物重复预约。
     * 校验通过后在同一事务内写预约单并把排班的已约数加一。
     */
    @Transactional
    public Appointment book(Long userId, Long petId, Long scheduleId, String symptom) {
        // Serialize bookings for the same pet, even across different doctors.
        Pet pet = petMapper.selectByIdForUpdate(petId);
        if (pet == null || !userId.equals(pet.getUserId())) {
            throw new BusinessException("请选择您名下的宠物");
        }
        DoctorSchedule schedule = scheduleMapper.selectByIdForUpdate(scheduleId);
        if (schedule == null) {
            throw new BusinessException("排班不存在");
        }
        if (schedule.getWorkDate().isBefore(LocalDate.now())) {
            throw new BusinessException("所选时段已过期，请重新选择");
        }
        if (schedule.getStatus() == null || schedule.getStatus() != 1) {
            throw new BusinessException("该时段医生停诊");
        }
        Doctor doctor = doctorMapper.selectByIdForShare(schedule.getDoctorId());
        if (doctor == null || !Integer.valueOf(1).equals(doctor.getStatus())) {
            throw new BusinessException("该医生已停诊，请选择其他医生");
        }
        if (schedule.getBooked() >= schedule.getCapacity()) {
            throw new BusinessException("该时段号源已约满，请换个时段");
        }
        Long duplicated = appointmentMapper.selectCount(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getPetId, petId)
                .eq(Appointment::getVisitDate, schedule.getWorkDate())
                .eq(Appointment::getPeriod, schedule.getPeriod())
                .eq(Appointment::getStatus, Constants.AP_BOOKED));
        if (duplicated != null && duplicated > 0) {
            throw new BusinessException("这只宠物当天该时段已有预约，请勿重复挂号");
        }

        Appointment ap = new Appointment();
        ap.setOrderNo("AP" + LocalDateTime.now().format(ORDER_FMT)
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000)));
        ap.setUserId(userId);
        ap.setPetId(petId);
        ap.setDoctorId(schedule.getDoctorId());
        ap.setScheduleId(scheduleId);
        ap.setVisitDate(schedule.getWorkDate());
        ap.setPeriod(schedule.getPeriod());
        ap.setSymptom(symptom);
        ap.setFee(doctor.getVisitFee() == null ? BigDecimal.ZERO : doctor.getVisitFee());
        ap.setStatus(Constants.AP_BOOKED);
        ap.setRated(0);
        ap.setCreateTime(LocalDateTime.now());
        appointmentMapper.insert(ap);
        messages.appointment(ap, "新预约");

        schedule.setBooked(schedule.getBooked() + 1);
        scheduleMapper.updateById(schedule);
        return ap;
    }

    /** 取消预约：仅本人、仅待就诊状态可取消，并归还号源。 */
    @Transactional
    public void cancel(Long userId, Long appointmentId) {
        Appointment ap = appointmentMapper.selectById(appointmentId);
        if (ap == null || !userId.equals(ap.getUserId())) {
            throw new BusinessException("预约不存在");
        }
        if (!Constants.AP_BOOKED.equals(ap.getStatus())) {
            throw new BusinessException("该预约当前状态不可取消");
        }
        if (ap.getVisitDate().isBefore(LocalDate.now())) {
            throw new BusinessException("就诊日期已过，无法取消");
        }
        if (appointmentMapper.transitionStatus(appointmentId, Constants.AP_BOOKED, Constants.AP_CANCELED) == 0) {
            throw new BusinessException("该预约当前状态不可取消");
        }

        DoctorSchedule schedule = scheduleMapper.selectByIdForUpdate(ap.getScheduleId());
        if (schedule != null && schedule.getBooked() > 0) {
            schedule.setBooked(schedule.getBooked() - 1);
            scheduleMapper.updateById(schedule);
        }
        messages.appointment(ap, "预约已取消");
    }

    /* ==================== 接诊与开方 ==================== */

    /**
     * 医生接诊：生成电子病历与处方，扣减药品库存，预约置为已完成。
     *
     * @param medicineIds 药品ID数组，与数量、用法按位对应
     */
    @Transactional
    public MedicalRecord treat(Long appointmentId,
                               String chiefComplaint,
                               String diagnosis,
                               String treatment,
                               String advice,
                               LocalDate revisitDate,
                               BigDecimal otherFee,
                               List<Long> medicineIds,
                               List<Integer> quantities,
                               List<String> usages) {
        Appointment ap = appointmentMapper.selectById(appointmentId);
        if (ap == null) {
            throw new BusinessException("预约不存在");
        }
        if (appointmentMapper.transitionStatus(appointmentId, Constants.AP_BOOKED, Constants.AP_DONE) == 0) {
            throw new BusinessException("仅待就诊的预约可以接诊");
        }

        BigDecimal medicineFee = BigDecimal.ZERO;
        MedicalRecord record = new MedicalRecord();
        record.setAppointmentId(ap.getId());
        record.setPetId(ap.getPetId());
        record.setDoctorId(ap.getDoctorId());
        record.setChiefComplaint(chiefComplaint);
        record.setDiagnosis(diagnosis);
        record.setTreatment(treatment);
        record.setAdvice(advice);
        record.setRevisitDate(revisitDate);
        record.setOtherFee(otherFee == null ? BigDecimal.ZERO : otherFee);
        record.setMedicineFee(BigDecimal.ZERO);
        record.setTotalFee(BigDecimal.ZERO);
        record.setCreateTime(LocalDateTime.now());
        recordMapper.insert(record);

        if (medicineIds != null) {
            for (int i = 0; i < medicineIds.size(); i++) {
                Long mid = medicineIds.get(i);
                if (mid == null) {
                    continue;
                }
                int qty = quantities != null && i < quantities.size() && quantities.get(i) != null ? quantities.get(i) : 1;
                if (qty <= 0) {
                    continue;
                }
                Medicine medicine = medicineMapper.selectByIdForUpdate(mid);
                if (medicine == null) {
                    throw new BusinessException("药品不存在，请刷新后重试");
                }
                if (medicine.getStock() < qty) {
                    throw new BusinessException("药品【" + medicine.getName() + "】库存不足，当前仅剩 " + medicine.getStock());
                }
                medicine.setStock(medicine.getStock() - qty);
                medicineMapper.updateById(medicine);
                if (medicine.getStock() <= medicine.getWarnStock()) {
                    messages.role("ADMIN", "库存预警 · " + medicine.getName() + " 剩余 " + medicine.getStock(), "/admin/medicines");
                }

                BigDecimal amount = medicine.getPrice().multiply(BigDecimal.valueOf(qty));
                medicineFee = medicineFee.add(amount);

                Prescription item = new Prescription();
                item.setRecordId(record.getId());
                item.setMedicineId(mid);
                item.setMedicineName(medicine.getName());
                item.setQuantity(qty);
                item.setUnitPrice(medicine.getPrice());
                item.setAmount(amount);
                item.setUsageDesc(usages != null && i < usages.size() ? usages.get(i) : null);
                prescriptionMapper.insert(item);
            }
        }

        record.setMedicineFee(medicineFee);
        record.setTotalFee(medicineFee.add(record.getOtherFee()));
        recordMapper.updateById(record);
        messages.send(ap.getUserId(), "就诊已完成 · 点击查看病历和处方", "/user/records/" + record.getId());
        messages.role("ADMIN", "预约 #" + appointmentId + " 已接诊，费用和库存已更新", "/admin/dashboard");

        return record;
    }

    /* ==================== 评价 ==================== */

    @Transactional
    public void review(Long userId, Long appointmentId, Integer rating, String content) {
        Appointment ap = appointmentMapper.selectById(appointmentId);
        if (ap == null || !userId.equals(ap.getUserId())) {
            throw new BusinessException("预约不存在");
        }
        if (!Constants.AP_DONE.equals(ap.getStatus())) {
            throw new BusinessException("就诊完成后才能评价");
        }
        if (ap.getRated() != null && ap.getRated() == 1) {
            throw new BusinessException("该订单已经评价过了");
        }
        Review review = new Review();
        review.setAppointmentId(appointmentId);
        review.setDoctorId(ap.getDoctorId());
        review.setUserId(userId);
        review.setRating(rating == null ? 5 : Math.max(1, Math.min(5, rating)));
        review.setContent(content);
        review.setCreateTime(LocalDateTime.now());
        reviewMapper.insert(review);

        ap.setRated(1);
        appointmentMapper.updateById(ap);
        messages.doctor(ap.getDoctorId(), "收到新的就诊评价", "/doctors/" + ap.getDoctorId());
    }

    /* ==================== 评分统计 ==================== */

    /** 医生平均评分（无评价返回 0）。 */
    public double avgRating(Long doctorId) {
        List<Review> list = reviewMapper.selectList(Wrappers.<Review>lambdaQuery()
                .eq(Review::getDoctorId, doctorId));
        return list.isEmpty() ? 0d : list.stream().mapToInt(r -> r.getRating() == null ? 0 : r.getRating()).average().orElse(0d);
    }

    /** 医生评价条数。 */
    public long reviewCount(Long doctorId) {
        Long n = reviewMapper.selectCount(Wrappers.<Review>lambdaQuery().eq(Review::getDoctorId, doctorId));
        return n == null ? 0 : n;
    }

    /* ==================== 住院 ==================== */

    /** 登记住院。 */
    @Transactional
    public void admit(Long petId, Long doctorId, String ward, String reason, BigDecimal dailyFee) {
        Pet pet = petMapper.selectById(petId);
        if (pet == null) {
            throw new BusinessException("宠物不存在");
        }
        Long inHospital = hospitalizationMapper.selectCount(Wrappers.<Hospitalization>lambdaQuery()
                .eq(Hospitalization::getPetId, petId)
                .eq(Hospitalization::getStatus, "IN"));
        if (inHospital != null && inHospital > 0) {
            throw new BusinessException("这只宠物已经在住院中");
        }
        Hospitalization h = new Hospitalization();
        h.setPetId(petId);
        h.setDoctorId(doctorId);
        h.setWard(ward);
        h.setReason(reason);
        h.setInDate(LocalDate.now());
        h.setDailyFee(dailyFee == null ? BigDecimal.ZERO : dailyFee);
        h.setTotalFee(BigDecimal.ZERO);
        h.setStatus("IN");
        h.setCreateTime(LocalDateTime.now());
        hospitalizationMapper.insert(h);
        messages.hospital(h, "已办理入院");
    }

    /** 办理出院并按住院天数结算。 */
    @Transactional
    public void discharge(Long hospitalizationId) {
        Hospitalization h = hospitalizationMapper.selectById(hospitalizationId);
        if (h == null || !"IN".equals(h.getStatus())) {
            throw new BusinessException("住院记录不存在或已出院");
        }
        LocalDate today = LocalDate.now();
        long days = ChronoUnit.DAYS.between(h.getInDate(), today);
        if (days < 1) {
            days = 1;
        }
        h.setOutDate(today);
        h.setTotalFee(h.getDailyFee().multiply(BigDecimal.valueOf(days)));
        h.setStatus("OUT");
        hospitalizationMapper.updateById(h);
        messages.hospital(h, "已出院，费用 ¥" + h.getTotalFee());
    }
}
