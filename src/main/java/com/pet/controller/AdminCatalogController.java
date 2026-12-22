package com.pet.controller;

import com.pet.service.ClinicMessages;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.pet.common.BusinessException;
import com.pet.common.Constants;
import com.pet.entity.*;
import com.pet.mapper.*;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 后台：医生与排班、药品库存、公告。
 */
@Controller
@RequestMapping("/admin")
public class AdminCatalogController {

    private final DoctorMapper doctorMapper;
    private final DoctorScheduleMapper scheduleMapper;
    private final AppointmentMapper appointmentMapper;
    private final MedicineMapper medicineMapper;
    private final NoticeMapper noticeMapper;

    private final ClinicMessages messages;

    public AdminCatalogController(ClinicMessages messages, DoctorMapper doctorMapper, DoctorScheduleMapper scheduleMapper,
                                  AppointmentMapper appointmentMapper, MedicineMapper medicineMapper,
                                  NoticeMapper noticeMapper) {
        this.messages = messages;
        this.doctorMapper = doctorMapper;
        this.scheduleMapper = scheduleMapper;
        this.appointmentMapper = appointmentMapper;
        this.medicineMapper = medicineMapper;
        this.noticeMapper = noticeMapper;
    }

    /* ---------- 医生 ---------- */

    @GetMapping("/doctors")
    public String doctors(@RequestParam(required = false) Long edit, Model model) {
        Doctor doctor = edit == null ? new Doctor() : doctorMapper.selectById(edit);
        model.addAttribute("doctors", doctorMapper.selectList(Wrappers.<Doctor>lambdaQuery()
                .orderByAsc(Doctor::getDepartment)));
        model.addAttribute("departments", Constants.DEPARTMENTS);
        model.addAttribute("doctor", doctor);
        model.addAttribute("today", LocalDate.now());
        return "admin/doctors";
    }

    @Transactional
    @PostMapping("/doctors/save")
    public String saveDoctor(@ModelAttribute Doctor form, RedirectAttributes ra) {
        try {
            if (form.getName() == null || form.getName().isBlank()) {
                throw new BusinessException("请填写医生姓名");
            }
            if (form.getDepartment() == null || form.getDepartment().isBlank()) {
                throw new BusinessException("请选择科室");
            }
            if (form.getVisitFee() == null) {
                form.setVisitFee(BigDecimal.ZERO);
            }
            if (form.getId() == null) {
                form.setStatus(1);
                doctorMapper.insert(form);
                ra.addFlashAttribute("msg", "医生已添加，请为其生成排班");
            } else {
                Doctor old = doctorMapper.selectById(form.getId());
                form.setUserId(old.getUserId());
                doctorMapper.updateById(form);
                ra.addFlashAttribute("msg", "医生信息已更新");
            }
        } catch (BusinessException e) {
            ra.addFlashAttribute("err", e.getMessage());
        }
        return "redirect:/admin/doctors";
    }

    @Transactional
    @PostMapping("/doctors/{id}/toggle")
    public String toggleDoctor(@PathVariable Long id, RedirectAttributes ra) {
        Doctor d = doctorMapper.selectById(id);
        d.setStatus(d.getStatus() != null && d.getStatus() == 1 ? 0 : 1);
        doctorMapper.updateById(d);
        messages.doctor(id, "出诊状态已调整", "/doctor/schedule");
        messages.role("USER", d.getName() + (d.getStatus() == 1 ? " 已恢复出诊" : " 已停诊"), "/doctors");
        ra.addFlashAttribute("msg", "1".equals(String.valueOf(d.getStatus())) ? "医生已恢复出诊" : "医生已停诊");
        return "redirect:/admin/doctors";
    }

    /** 批量生成排班：为医生生成未来 N 天、上下午各一个班次。 */
    @Transactional
    @PostMapping("/schedules/generate")
    public String generateSchedules(@RequestParam Long doctorId,
                                    @RequestParam(defaultValue = "7") Integer days,
                                    @RequestParam(defaultValue = "6") Integer capacity,
                                    RedirectAttributes ra) {
        Doctor doctor = doctorMapper.selectById(doctorId);
        if (doctor == null) {
            throw new BusinessException("医生不存在");
        }
        int created = 0;
        for (int i = 0; i < Math.max(1, Math.min(days, 30)); i++) {
            LocalDate date = LocalDate.now().plusDays(i);
            for (String period : List.of("AM", "PM")) {
                Long exists = scheduleMapper.selectCount(Wrappers.<DoctorSchedule>lambdaQuery()
                        .eq(DoctorSchedule::getDoctorId, doctorId)
                        .eq(DoctorSchedule::getWorkDate, date)
                        .eq(DoctorSchedule::getPeriod, period));
                if (exists != null && exists > 0) {
                    continue;
                }
                DoctorSchedule s = new DoctorSchedule();
                s.setDoctorId(doctorId);
                s.setWorkDate(date);
                s.setPeriod(period);
                s.setCapacity(capacity);
                s.setBooked(0);
                s.setStatus(1);
                scheduleMapper.insert(s);
                created++;
            }
        }
        ra.addFlashAttribute("msg", "已为 " + doctor.getName() + " 生成 " + created + " 个班次");
        if (created > 0) {
            messages.doctor(doctorId, "新增 " + created + " 个出诊班次", "/doctor/schedule");
            messages.role("USER", doctor.getName() + " 已更新出诊排班", "/doctors/" + doctorId);
        }
        return "redirect:/admin/doctors";
    }

    /* ---------- 药品 ---------- */

    @GetMapping("/medicines")
    public String medicines(@RequestParam(required = false) Long edit, Model model) {
        Medicine medicine = edit == null ? new Medicine() : medicineMapper.selectById(edit);
        model.addAttribute("medicines", medicineMapper.selectList(Wrappers.<Medicine>lambdaQuery()
                .orderByAsc(Medicine::getCategory).orderByAsc(Medicine::getName)));
        model.addAttribute("medicine", medicine);
        model.addAttribute("lowCount", medicineMapper.selectCount(Wrappers.<Medicine>lambdaQuery()
                .apply("stock <= warn_stock")));
        return "admin/medicines";
    }

    @Transactional
    @PostMapping("/medicines/save")
    public String saveMedicine(@ModelAttribute Medicine form, RedirectAttributes ra) {
        try {
            if (form.getName() == null || form.getName().isBlank()) {
                throw new BusinessException("请填写药品名称");
            }
            if (form.getPrice() == null || form.getPrice().compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessException("单价格式不正确");
            }
            if (form.getId() == null && (form.getStock() == null || form.getStock() < 0)) {
                throw new BusinessException("库存不能为负数");
            }
            if (form.getWarnStock() == null) {
                form.setWarnStock(10);
            }
            if (form.getId() == null) {
                form.setStatus(1);
                form.setCreateTime(LocalDateTime.now());
                medicineMapper.insert(form);
                ra.addFlashAttribute("msg", "药品已入库");
            } else {
                form.setStock(null);
                medicineMapper.updateById(form);
                ra.addFlashAttribute("msg", "药品信息已更新");
            }
        } catch (BusinessException e) {
            ra.addFlashAttribute("err", e.getMessage());
        }
        return "redirect:/admin/medicines";
    }

    @Transactional
    @PostMapping("/medicines/{id}/stock")
    public String adjustStock(@PathVariable Long id, @RequestParam Integer delta, RedirectAttributes ra) {
        Medicine m = medicineMapper.selectByIdForUpdate(id);
        if (m == null) {
            ra.addFlashAttribute("err", "药品不存在");
            return "redirect:/admin/medicines";
        }
        long next = (long) m.getStock() + delta;
        if (next < 0) {
            ra.addFlashAttribute("err", "出库数量超过当前库存");
            return "redirect:/admin/medicines";
        }
        if (next > Integer.MAX_VALUE) {
            ra.addFlashAttribute("err", "调整后库存超出上限");
            return "redirect:/admin/medicines";
        }
        m.setStock((int) next);
        medicineMapper.updateById(m);
        messages.role("DOCTOR", "药品库存调整 · " + m.getName() + " 剩余 " + next, "/doctor/workbench");
        ra.addFlashAttribute("msg", "库存已调整为 " + next);
        return "redirect:/admin/medicines";
    }

    @Transactional
    @PostMapping("/medicines/{id}/delete")
    public String deleteMedicine(@PathVariable Long id, RedirectAttributes ra) {
        medicineMapper.deleteById(id);
        ra.addFlashAttribute("msg", "药品已删除");
        return "redirect:/admin/medicines";
    }

    /* ---------- 公告 ---------- */

    @GetMapping("/notices")
    public String notices(Model model) {
        model.addAttribute("notices", noticeMapper.selectList(Wrappers.<Notice>lambdaQuery()
                .orderByDesc(Notice::getCreateTime)));
        model.addAttribute("notice", new Notice());
        return "admin/notices";
    }

    @Transactional
    @PostMapping("/notices/save")
    public String saveNotice(@RequestParam String title, @RequestParam String content, RedirectAttributes ra) {
        if (title == null || title.isBlank()) {
            ra.addFlashAttribute("err", "请填写公告标题");
            return "redirect:/admin/notices";
        }
        Notice n = new Notice();
        n.setTitle(title);
        n.setContent(content);
        n.setAuthor("系统管理员");
        n.setStatus(1);
        n.setCreateTime(LocalDateTime.now());
        noticeMapper.insert(n);
        messages.announcement("医院公告 · " + title);
        ra.addFlashAttribute("msg", "公告已发布");
        return "redirect:/admin/notices";
    }

    @Transactional
    @PostMapping("/notices/{id}/delete")
    public String deleteNotice(@PathVariable Long id, RedirectAttributes ra) {
        noticeMapper.deleteById(id);
        messages.announcement("医院公告已撤下");
        ra.addFlashAttribute("msg", "公告已删除");
        return "redirect:/admin/notices";
    }
}
