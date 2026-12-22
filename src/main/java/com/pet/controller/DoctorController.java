package com.pet.controller;

import com.pet.service.ClinicMessages;
import org.springframework.transaction.annotation.Transactional;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.pet.common.BusinessException;
import com.pet.common.Constants;
import com.pet.common.SessionUtil;
import com.pet.entity.*;
import com.pet.mapper.*;
import com.pet.service.ClinicService;
import jakarta.servlet.http.HttpSession;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 医生工作台：待就诊列表、接诊开方、我的排班。
 */
@Controller
@RequestMapping("/doctor")
public class DoctorController {

    private final DoctorMapper doctorMapper;
    private final AppointmentMapper appointmentMapper;
    private final DoctorScheduleMapper scheduleMapper;
    private final PetMapper petMapper;
    private final MedicineMapper medicineMapper;
    private final MedicalRecordMapper recordMapper;
    private final PrescriptionMapper prescriptionMapper;
    private final ClinicService clinicService;
    private final ViewHelper viewHelper;

    private final ClinicMessages messages;

    public DoctorController(ClinicMessages messages, DoctorMapper doctorMapper, AppointmentMapper appointmentMapper,
                            DoctorScheduleMapper scheduleMapper, PetMapper petMapper, MedicineMapper medicineMapper,
                            MedicalRecordMapper recordMapper, PrescriptionMapper prescriptionMapper,
                            ClinicService clinicService, ViewHelper viewHelper) {
        this.messages = messages;
        this.doctorMapper = doctorMapper;
        this.appointmentMapper = appointmentMapper;
        this.scheduleMapper = scheduleMapper;
        this.petMapper = petMapper;
        this.medicineMapper = medicineMapper;
        this.recordMapper = recordMapper;
        this.prescriptionMapper = prescriptionMapper;
        this.clinicService = clinicService;
        this.viewHelper = viewHelper;
    }

    /** 取得当前登录账号绑定的医生档案。 */
    private Doctor currentDoctor(HttpSession session) {
        Doctor doctor = doctorMapper.selectOne(Wrappers.<Doctor>lambdaQuery()
                .eq(Doctor::getUserId, SessionUtil.userId(session)));
        if (doctor == null) {
            throw new BusinessException("当前账号未绑定医生档案，请用 doctor1 账号体验医生工作台");
        }
        return doctor;
    }

    @GetMapping("/workbench")
    public String workbench(HttpSession session, Model model) {
        Doctor doctor = currentDoctor(session);
        LocalDate today = LocalDate.now();

        List<Appointment> todayList = appointmentMapper.selectList(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getDoctorId, doctor.getId())
                .eq(Appointment::getVisitDate, today)
                .eq(Appointment::getStatus, Constants.AP_BOOKED)
                .orderByAsc(Appointment::getPeriod));
        List<Appointment> pending = appointmentMapper.selectList(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getDoctorId, doctor.getId())
                .eq(Appointment::getStatus, Constants.AP_BOOKED)
                .gt(Appointment::getVisitDate, today)
                .orderByAsc(Appointment::getVisitDate));
        List<Appointment> recent = appointmentMapper.selectList(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getDoctorId, doctor.getId())
                .eq(Appointment::getStatus, Constants.AP_DONE)
                .orderByDesc(Appointment::getVisitDate).last("limit 6"));

        viewHelper.fillAppointments(todayList);
        viewHelper.fillAppointments(pending);
        viewHelper.fillAppointments(recent);

        model.addAttribute("doctor", doctor);
        model.addAttribute("todayList", todayList);
        model.addAttribute("pending", pending);
        model.addAttribute("recent", recent);
        model.addAttribute("todayCount", todayList.size());
        model.addAttribute("pendingCount", pending.size());
        model.addAttribute("doneCount", appointmentMapper.selectCount(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getDoctorId, doctor.getId()).eq(Appointment::getStatus, Constants.AP_DONE)));
        return "doctor/workbench";
    }

    @GetMapping("/treat/{appointmentId}")
    public String treatForm(@PathVariable Long appointmentId, HttpSession session, Model model) {
        Doctor doctor = currentDoctor(session);
        Appointment ap = appointmentMapper.selectById(appointmentId);
        if (ap == null || !doctor.getId().equals(ap.getDoctorId())) {
            throw new BusinessException("预约不存在或不属于您");
        }
        viewHelper.fillAppointment(ap);
        Pet pet = petMapper.selectById(ap.getPetId());
        MedicalRecord record = recordMapper.selectOne(Wrappers.<MedicalRecord>lambdaQuery()
                .eq(MedicalRecord::getAppointmentId, appointmentId));

        model.addAttribute("appointment", ap);
        model.addAttribute("pet", pet);
        model.addAttribute("record", record);
        model.addAttribute("medicines", medicineMapper.selectList(Wrappers.<Medicine>lambdaQuery()
                .eq(Medicine::getStatus, 1).orderByAsc(Medicine::getCategory)));
        return "doctor/treat";
    }

    @PostMapping("/treat")
    public String treat(@RequestParam Long appointmentId,
                        @RequestParam(required = false) String chiefComplaint,
                        @RequestParam(required = false) String diagnosis,
                        @RequestParam(required = false) String treatment,
                        @RequestParam(required = false) String advice,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate revisitDate,
                        @RequestParam(required = false) BigDecimal otherFee,
                        @RequestParam(required = false) List<Long> medicineIds,
                        @RequestParam(required = false) List<Integer> quantities,
                        @RequestParam(required = false) List<String> usages,
                        HttpSession session,
                        RedirectAttributes ra) {
        try {
            Doctor doctor = currentDoctor(session);
            Appointment ap = appointmentMapper.selectById(appointmentId);
            if (ap == null || !doctor.getId().equals(ap.getDoctorId())) {
                throw new BusinessException("预约不存在或不属于您");
            }
            if (diagnosis == null || diagnosis.isBlank()) {
                throw new BusinessException("请填写诊断结果");
            }
            MedicalRecord record = clinicService.treat(appointmentId, chiefComplaint, diagnosis, treatment,
                    advice, revisitDate, otherFee, medicineIds, quantities, usages);
            ra.addFlashAttribute("msg", "接诊完成，病历已生成，合计费用 " + record.getTotalFee() + " 元");
            return "redirect:/doctor/workbench";
        } catch (BusinessException e) {
            ra.addFlashAttribute("err", e.getMessage());
            return "redirect:/doctor/treat/" + appointmentId;
        }
    }

    @Transactional
    @PostMapping("/appointments/{id}/noshow")
    public String noshow(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        Doctor doctor = currentDoctor(session);
        Appointment ap = appointmentMapper.selectById(id);
        if (ap == null || !doctor.getId().equals(ap.getDoctorId())) {
            throw new BusinessException("预约不存在");
        }
        if (appointmentMapper.transitionStatus(id, Constants.AP_BOOKED, Constants.AP_NOSHOW) == 0) {
            ra.addFlashAttribute("err", "仅待就诊的预约可以标记为爽约");
            return "redirect:/doctor/workbench";
        }
        ra.addFlashAttribute("msg", "已标记为爽约");
        messages.send(ap.getUserId(), "预约 #" + id + " 已标记为未到诊", "/user/appointments");
        messages.role("ADMIN", "预约 #" + id + " 未到诊", "/admin/appointments");
        return "redirect:/doctor/workbench";
    }

    @GetMapping("/schedule")
    public String schedule(HttpSession session, Model model) {
        Doctor doctor = currentDoctor(session);
        List<DoctorSchedule> list = scheduleMapper.selectList(Wrappers.<DoctorSchedule>lambdaQuery()
                .eq(DoctorSchedule::getDoctorId, doctor.getId())
                .ge(DoctorSchedule::getWorkDate, LocalDate.now())
                .orderByAsc(DoctorSchedule::getWorkDate).orderByAsc(DoctorSchedule::getPeriod));
        model.addAttribute("doctor", doctor);
        model.addAttribute("schedules", list);
        return "doctor/schedule";
    }

    @GetMapping("/records")
    public String records(HttpSession session, Model model) {
        Doctor doctor = currentDoctor(session);
        List<MedicalRecord> records = recordMapper.selectList(Wrappers.<MedicalRecord>lambdaQuery()
                .eq(MedicalRecord::getDoctorId, doctor.getId())
                .orderByDesc(MedicalRecord::getCreateTime).last("limit 50"));
        viewHelper.fillRecords(records);
        model.addAttribute("records", records);
        model.addAttribute("doctor", doctor);
        return "doctor/records";
    }

    @GetMapping("/records/{id}")
    public String recordDetail(@PathVariable Long id, HttpSession session, Model model) {
        Doctor doctor = currentDoctor(session);
        MedicalRecord record = recordMapper.selectById(id);
        if (record == null || !doctor.getId().equals(record.getDoctorId())) {
            throw new BusinessException("病历不存在");
        }
        viewHelper.fillRecords(List.of(record));
        model.addAttribute("record", record);
        model.addAttribute("items", prescriptionMapper.selectList(Wrappers.<Prescription>lambdaQuery()
                .eq(Prescription::getRecordId, id)));
        model.addAttribute("pet", petMapper.selectById(record.getPetId()));
        return "user/record-detail";
    }
}
