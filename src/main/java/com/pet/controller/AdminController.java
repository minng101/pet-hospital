package com.pet.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.pet.common.BusinessException;
import com.pet.common.Constants;
import com.pet.entity.*;
import com.pet.mapper.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 后台：运营看板、用户管理、宠物总览、预约总览。
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final SysUserMapper userMapper;
    private final PetMapper petMapper;
    private final DoctorMapper doctorMapper;
    private final AppointmentMapper appointmentMapper;
    private final MedicalRecordMapper recordMapper;
    private final MedicineMapper medicineMapper;
    private final HospitalizationMapper hospitalizationMapper;
    private final ViewHelper viewHelper;

    public AdminController(SysUserMapper userMapper, PetMapper petMapper, DoctorMapper doctorMapper,
                           AppointmentMapper appointmentMapper, MedicalRecordMapper recordMapper,
                           MedicineMapper medicineMapper, HospitalizationMapper hospitalizationMapper,
                           ViewHelper viewHelper) {
        this.userMapper = userMapper;
        this.petMapper = petMapper;
        this.doctorMapper = doctorMapper;
        this.appointmentMapper = appointmentMapper;
        this.recordMapper = recordMapper;
        this.medicineMapper = medicineMapper;
        this.hospitalizationMapper = hospitalizationMapper;
        this.viewHelper = viewHelper;
    }

    @GetMapping({"/", "/dashboard"})
    public String dashboard(Model model) {
        LocalDate today = LocalDate.now();
        List<Appointment> recent = appointmentMapper.selectList(Wrappers.<Appointment>lambdaQuery()
                .orderByDesc(Appointment::getCreateTime).last("limit 8"));
        viewHelper.fillAppointments(recent);

        List<MedicalRecord> monthRecords = recordMapper.selectList(Wrappers.<MedicalRecord>lambdaQuery()
                .ge(MedicalRecord::getCreateTime, YearMonth.now().atDay(1).atStartOfDay()));
        BigDecimal monthRevenue = monthRecords.stream()
                .map(r -> r.getTotalFee() == null ? BigDecimal.ZERO : r.getTotalFee())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Long> deptStats = new LinkedHashMap<>();
        for (String dept : Constants.DEPARTMENTS) {
            deptStats.put(dept, 0L);
        }
        doctorMapper.selectList(null).forEach(d -> deptStats.merge(d.getDepartment(), 1L, Long::sum));

        model.addAttribute("todayCount", appointmentMapper.selectCount(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getVisitDate, today).eq(Appointment::getStatus, Constants.AP_BOOKED)));
        model.addAttribute("pendingCount", appointmentMapper.selectCount(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getStatus, Constants.AP_BOOKED)));
        model.addAttribute("inHospital", hospitalizationMapper.selectCount(Wrappers.<Hospitalization>lambdaQuery()
                .eq(Hospitalization::getStatus, "IN")));
        model.addAttribute("monthRevenue", monthRevenue);
        model.addAttribute("doctorCount", doctorMapper.selectCount(null));
        model.addAttribute("userCount", userMapper.selectCount(null));
        model.addAttribute("petCount", petMapper.selectCount(null));
        model.addAttribute("recent", recent);
        model.addAttribute("deptStats", deptStats);
        model.addAttribute("lowStock", medicineMapper.selectList(Wrappers.<Medicine>lambdaQuery()
                .apply("stock <= warn_stock").orderByAsc(Medicine::getStock)));
        model.addAttribute("doneCount", appointmentMapper.selectCount(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getStatus, Constants.AP_DONE)));
        return "admin/dashboard";
    }

    /* ---------- 用户 ---------- */

    @GetMapping("/users")
    public String users(@RequestParam(required = false) String keyword,
                        @RequestParam(required = false) String role,
                        Model model) {
        List<SysUser> list = userMapper.selectList(Wrappers.<SysUser>lambdaQuery()
                .like(keyword != null && !keyword.isBlank(), SysUser::getUsername, keyword)
                .or(keyword != null && !keyword.isBlank(), w -> w.like(SysUser::getRealName, keyword))
                .eq(role != null && !role.isBlank(), SysUser::getRole, role)
                .orderByDesc(SysUser::getCreateTime));
        model.addAttribute("users", list);
        model.addAttribute("keyword", keyword);
        model.addAttribute("role", role);
        return "admin/users";
    }

    @PostMapping("/users/{id}/toggle")
    public String toggleUser(@PathVariable Long id, RedirectAttributes ra) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        if ("ADMIN".equals(user.getRole())) {
            ra.addFlashAttribute("err", "不能禁用管理员账号");
            return "redirect:/admin/users";
        }
        user.setStatus(user.getStatus() != null && user.getStatus() == 1 ? 0 : 1);
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);
        ra.addFlashAttribute("msg", "账号状态已更新");
        return "redirect:/admin/users";
    }

    /* ---------- 宠物 ---------- */

    @GetMapping("/pets")
    public String pets(@RequestParam(required = false) String keyword, Model model) {
        List<Pet> pets = petMapper.selectList(Wrappers.<Pet>lambdaQuery()
                .like(keyword != null && !keyword.isBlank(), Pet::getName, keyword)
                .orderByDesc(Pet::getCreateTime));
        viewHelper.fillPets(pets);
        model.addAttribute("pets", pets);
        model.addAttribute("keyword", keyword);
        return "admin/pets";
    }

    /* ---------- 预约总览 ---------- */

    @GetMapping("/appointments")
    public String appointments(@RequestParam(required = false, defaultValue = "ALL") String status,
                               @RequestParam(required = false) String date,
                               Model model) {
        LocalDate d = null;
        if (date != null && !date.isBlank()) {
            d = LocalDate.parse(date);
        }
        List<Appointment> list = appointmentMapper.selectList(Wrappers.<Appointment>lambdaQuery()
                .eq(!"ALL".equals(status), Appointment::getStatus, status)
                .eq(d != null, Appointment::getVisitDate, d)
                .orderByDesc(Appointment::getVisitDate).orderByDesc(Appointment::getId));
        viewHelper.fillAppointments(list);

        model.addAttribute("appointments", list);
        model.addAttribute("status", status);
        model.addAttribute("date", date);
        model.addAttribute("totalFee", list.stream()
                .map(a -> a.getFee() == null ? BigDecimal.ZERO : a.getFee())
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        Map<String, Long> counts = list.stream()
                .collect(Collectors.groupingBy(Appointment::getStatus, Collectors.counting()));
        model.addAttribute("counts", counts);
        return "admin/appointments";
    }
}
