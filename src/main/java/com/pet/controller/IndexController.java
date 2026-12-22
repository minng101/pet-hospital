package com.pet.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.pet.common.BusinessException;
import com.pet.common.Constants;
import com.pet.entity.Appointment;
import com.pet.entity.Doctor;
import com.pet.entity.DoctorSchedule;
import com.pet.entity.Notice;
import com.pet.mapper.*;
import com.pet.service.ClinicService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.List;

/**
 * 门户页：首页、医生团队、医生详情、无权限页。
 */
@Controller
public class IndexController {

    private final DoctorMapper doctorMapper;
    private final PetMapper petMapper;
    private final AppointmentMapper appointmentMapper;
    private final DoctorScheduleMapper scheduleMapper;
    private final NoticeMapper noticeMapper;
    private final ClinicService clinicService;

    public IndexController(DoctorMapper doctorMapper, PetMapper petMapper, AppointmentMapper appointmentMapper,
                           DoctorScheduleMapper scheduleMapper, NoticeMapper noticeMapper, ClinicService clinicService) {
        this.doctorMapper = doctorMapper;
        this.petMapper = petMapper;
        this.appointmentMapper = appointmentMapper;
        this.scheduleMapper = scheduleMapper;
        this.noticeMapper = noticeMapper;
        this.clinicService = clinicService;
    }

    @GetMapping("/")
    public String index(Model model) {
        List<Doctor> doctors = doctorMapper.selectList(Wrappers.<Doctor>lambdaQuery()
                .eq(Doctor::getStatus, 1).orderByAsc(Doctor::getDepartment));
        doctors.forEach(d -> {
            d.setRatingAvg(clinicService.avgRating(d.getId()));
            d.setReviewCount((int) clinicService.reviewCount(d.getId()));
        });

        model.addAttribute("doctors", doctors);
        model.addAttribute("departments", activeDepartments(doctors));
        model.addAttribute("petCount", petMapper.selectCount(null));
        model.addAttribute("doctorCount", doctors.size());
        model.addAttribute("servedCount", appointmentMapper.selectCount(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getStatus, Constants.AP_DONE)));
        model.addAttribute("todayCount", appointmentMapper.selectCount(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getVisitDate, LocalDate.now())
                .eq(Appointment::getStatus, Constants.AP_BOOKED)));
        model.addAttribute("notices", noticeMapper.selectList(Wrappers.<Notice>lambdaQuery()
                .eq(Notice::getStatus, 1).orderByDesc(Notice::getCreateTime).last("limit 3")));
        return "index";
    }

    private List<String> activeDepartments(List<Doctor> doctors) {
        return doctors.stream().map(Doctor::getDepartment)
                .filter(name -> name != null && !name.isBlank())
                .distinct().toList();
    }

    @GetMapping("/doctors")
    public String doctors(@RequestParam(required = false) String dept,
                          @RequestParam(required = false) String keyword,
                          Model model) {
        // 筛选栏始终覆盖全部在岗科室，不随医生搜索结果缩减。
        List<String> departments = activeDepartments(doctorMapper.selectList(Wrappers.<Doctor>lambdaQuery()
                .select(Doctor::getDepartment).eq(Doctor::getStatus, 1)
                .groupBy(Doctor::getDepartment).orderByAsc(Doctor::getDepartment)));
        if (dept != null && !departments.contains(dept)) {
            dept = null;
        }
        List<Doctor> list = doctorMapper.selectList(Wrappers.<Doctor>lambdaQuery()
                .eq(Doctor::getStatus, 1)
                .eq(dept != null && !dept.isBlank(), Doctor::getDepartment, dept)
                .like(keyword != null && !keyword.isBlank(), Doctor::getName, keyword)
                .orderByAsc(Doctor::getDepartment));
        list.forEach(d -> {
            d.setRatingAvg(clinicService.avgRating(d.getId()));
            d.setReviewCount((int) clinicService.reviewCount(d.getId()));
        });
        model.addAttribute("doctors", list);
        model.addAttribute("departments", departments);
        model.addAttribute("dept", dept);
        model.addAttribute("keyword", keyword);
        return "doctors/list";
    }

    @GetMapping("/doctors/{id}")
    public String doctorDetail(@PathVariable Long id, Model model) {
        Doctor doctor = doctorMapper.selectById(id);
        if (doctor == null) {
            throw new BusinessException("医生不存在");
        }
        doctor.setRatingAvg(clinicService.avgRating(id));
        doctor.setReviewCount((int) clinicService.reviewCount(id));
        List<DoctorSchedule> schedules = scheduleMapper.selectList(Wrappers.<DoctorSchedule>lambdaQuery()
                .eq(DoctorSchedule::getDoctorId, id)
                .eq(DoctorSchedule::getStatus, 1)
                .ge(DoctorSchedule::getWorkDate, LocalDate.now())
                .orderByAsc(DoctorSchedule::getWorkDate)
                .orderByAsc(DoctorSchedule::getPeriod));
        model.addAttribute("doctor", doctor);
        model.addAttribute("schedules", schedules);
        return "doctors/detail";
    }

    @GetMapping("/403")
    public String forbidden(Model model, jakarta.servlet.http.HttpServletResponse response) {
        response.setStatus(403);
        model.addAttribute("message", "您没有访问该页面的权限");
        return "error";
    }
}
