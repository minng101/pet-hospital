package com.pet.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.pet.common.BusinessException;
import com.pet.common.Constants;
import com.pet.common.SessionUtil;
import com.pet.entity.*;
import com.pet.mapper.*;
import com.pet.service.ClinicService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 客户侧：预约挂号、我的预约、就诊记录、疫苗提醒。
 */
@Controller
@RequestMapping("/user")
public class AppointmentController {

    private final AppointmentMapper appointmentMapper;
    private final DoctorScheduleMapper scheduleMapper;
    private final DoctorMapper doctorMapper;
    private final PetMapper petMapper;
    private final MedicalRecordMapper recordMapper;
    private final PrescriptionMapper prescriptionMapper;
    private final VaccinationMapper vaccinationMapper;
    private final ClinicService clinicService;
    private final ViewHelper viewHelper;

    public AppointmentController(AppointmentMapper appointmentMapper, DoctorScheduleMapper scheduleMapper,
                                 DoctorMapper doctorMapper, PetMapper petMapper, MedicalRecordMapper recordMapper,
                                 PrescriptionMapper prescriptionMapper, VaccinationMapper vaccinationMapper,
                                 ClinicService clinicService, ViewHelper viewHelper) {
        this.appointmentMapper = appointmentMapper;
        this.scheduleMapper = scheduleMapper;
        this.doctorMapper = doctorMapper;
        this.petMapper = petMapper;
        this.recordMapper = recordMapper;
        this.prescriptionMapper = prescriptionMapper;
        this.vaccinationMapper = vaccinationMapper;
        this.clinicService = clinicService;
        this.viewHelper = viewHelper;
    }

    /* ---------- 预约 ---------- */

    @GetMapping("/booking")
    public String bookingForm(@RequestParam(required = false) Long doctorId,
                              @RequestParam(required = false) Long scheduleId,
                              HttpSession session,
                              Model model) {
        if (doctorId == null) {
            return "redirect:/doctors";
        }
        Doctor doctor = doctorMapper.selectById(doctorId);
        if (doctor == null) {
            throw new BusinessException("医生不存在");
        }
        List<Pet> pets = petMapper.selectList(Wrappers.<Pet>lambdaQuery()
                .eq(Pet::getUserId, SessionUtil.userId(session)).orderByAsc(Pet::getCreateTime));
        List<DoctorSchedule> schedules = scheduleMapper.selectList(Wrappers.<DoctorSchedule>lambdaQuery()
                .eq(DoctorSchedule::getDoctorId, doctorId)
                .eq(DoctorSchedule::getStatus, 1)
                .ge(DoctorSchedule::getWorkDate, LocalDate.now())
                .le(DoctorSchedule::getWorkDate, LocalDate.now().plusDays(6))
                .orderByAsc(DoctorSchedule::getWorkDate).orderByAsc(DoctorSchedule::getPeriod));
        model.addAttribute("doctor", doctor);
        model.addAttribute("pets", pets);
        model.addAttribute("schedules", schedules);
        model.addAttribute("hasAvailableSchedule", schedules.stream()
                .anyMatch(schedule -> schedule.getBooked() < schedule.getCapacity()));
        model.addAttribute("scheduleId", scheduleId);
        return "user/booking";
    }

    @PostMapping("/booking")
    public String booking(@RequestParam Long petId,
                          @RequestParam(required = false) Long scheduleId,
                          @RequestParam(required = false) Long doctorId,
                          @RequestParam(required = false) String symptom,
                          HttpSession session,
                          RedirectAttributes ra) {
        if (scheduleId == null) {
            ra.addFlashAttribute("err", "请选择有余号的出诊时段");
            if (doctorId == null) {
                return "redirect:/doctors";
            }
            ra.addAttribute("doctorId", doctorId);
            return "redirect:/user/booking";
        }
        try {
            Appointment ap = clinicService.book(SessionUtil.userId(session), petId, scheduleId, symptom);
            ra.addFlashAttribute("msg", "预约成功，单号 " + ap.getOrderNo() + "，请按时到院");
            return "redirect:/user/appointments";
        } catch (BusinessException e) {
            ra.addFlashAttribute("err", e.getMessage());
            DoctorSchedule sc = scheduleMapper.selectById(scheduleId);
            Long bookingDoctorId = sc == null ? doctorId : sc.getDoctorId();
            if (bookingDoctorId == null) {
                return "redirect:/doctors";
            }
            ra.addAttribute("doctorId", bookingDoctorId);
            return "redirect:/user/booking";
        }
    }

    @GetMapping("/appointments")
    public String appointments(@RequestParam(required = false, defaultValue = "ALL") String status,
                               HttpSession session,
                               Model model) {
        List<Appointment> list = appointmentMapper.selectList(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getUserId, SessionUtil.userId(session))
                .eq(!"ALL".equals(status), Appointment::getStatus, status)
                .orderByDesc(Appointment::getVisitDate)
                .orderByDesc(Appointment::getId));
        viewHelper.fillAppointments(list);
        Map<Long, Long> recordIds = recordMapper.selectList(Wrappers.<MedicalRecord>lambdaQuery()
                        .in(MedicalRecord::getAppointmentId, list.isEmpty() ? List.of(-1L) : list.stream().map(Appointment::getId).toList()))
                .stream().collect(Collectors.toMap(MedicalRecord::getAppointmentId, MedicalRecord::getId, (a, b) -> a));
        list.forEach(a -> a.setRecordId(recordIds.get(a.getId())));

        model.addAttribute("appointments", list);
        model.addAttribute("status", status);
        long booked = list.stream().filter(a -> Constants.AP_BOOKED.equals(a.getStatus())).count();
        model.addAttribute("bookedCount", booked);
        return "user/appointments";
    }

    @PostMapping("/appointments/{id}/cancel")
    public String cancel(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        try {
            clinicService.cancel(SessionUtil.userId(session), id);
            ra.addFlashAttribute("msg", "预约已取消，号源已释放");
        } catch (BusinessException e) {
            ra.addFlashAttribute("err", e.getMessage());
        }
        return "redirect:/user/appointments";
    }

    @PostMapping("/appointments/{id}/review")
    public String review(@PathVariable Long id,
                         @RequestParam Integer rating,
                         @RequestParam(required = false) String content,
                         HttpSession session,
                         RedirectAttributes ra) {
        try {
            clinicService.review(SessionUtil.userId(session), id, rating, content);
            ra.addFlashAttribute("msg", "感谢您的评价");
        } catch (BusinessException e) {
            ra.addFlashAttribute("err", e.getMessage());
        }
        return "redirect:/user/appointments";
    }

    /* ---------- 病历 ---------- */

    @GetMapping("/records")
    public String records(HttpSession session, Model model) {
        List<Long> petIds = petMapper.selectList(Wrappers.<Pet>lambdaQuery()
                .eq(Pet::getUserId, SessionUtil.userId(session))).stream().map(Pet::getId).toList();
        List<MedicalRecord> records = petIds.isEmpty() ? List.of()
                : recordMapper.selectList(Wrappers.<MedicalRecord>lambdaQuery()
                .in(MedicalRecord::getPetId, petIds)
                .orderByDesc(MedicalRecord::getCreateTime));
        viewHelper.fillRecords(records);
        model.addAttribute("records", records);
        return "user/records";
    }

    @GetMapping("/records/{id}")
    public String recordDetail(@PathVariable Long id, HttpSession session, Model model) {
        MedicalRecord record = recordMapper.selectById(id);
        if (record == null) {
            throw new BusinessException("病历不存在");
        }
        Pet pet = petMapper.selectById(record.getPetId());
        if (pet == null || !pet.getUserId().equals(SessionUtil.userId(session))) {
            throw new BusinessException("无权查看他人宠物的病历");
        }
        List<Prescription> items = prescriptionMapper.selectList(Wrappers.<Prescription>lambdaQuery()
                .eq(Prescription::getRecordId, id));
        viewHelper.fillRecords(List.of(record));
        model.addAttribute("record", record);
        model.addAttribute("items", items);
        model.addAttribute("pet", pet);
        return "user/record-detail";
    }

    /* ---------- 疫苗提醒 ---------- */

    @GetMapping("/vaccinations")
    public String vaccinations(HttpSession session, Model model) {
        List<Long> petIds = petMapper.selectList(Wrappers.<Pet>lambdaQuery()
                .eq(Pet::getUserId, SessionUtil.userId(session))).stream().map(Pet::getId).toList();
        List<Vaccination> list = petIds.isEmpty() ? List.of()
                : vaccinationMapper.selectList(Wrappers.<Vaccination>lambdaQuery()
                .in(Vaccination::getPetId, petIds)
                .orderByAsc(Vaccination::getNextDate));
        viewHelper.fillVaccinations(list);
        LocalDate today0 = LocalDate.now();
        for (Vaccination v : list) {
            if (v.getNextDate() == null) {
                v.setRemindStatus("未设置");
                continue;
            }
            long left = ChronoUnit.DAYS.between(today0, v.getNextDate());
            v.setDaysLeft((int) left);
            if (left < 0) {
                v.setRemindStatus("已逾期");
            } else if (left <= 30) {
                v.setRemindStatus("临近接种");
            } else {
                v.setRemindStatus("正常");
            }
        }
        model.addAttribute("vaccinations", list);
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("daysBetween", (java.util.function.BiFunction<LocalDate, LocalDate, Long>) ChronoUnit.DAYS::between);
        return "user/vaccinations";
    }
}
