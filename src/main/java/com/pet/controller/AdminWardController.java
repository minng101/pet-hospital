package com.pet.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.pet.common.BusinessException;
import com.pet.entity.Doctor;
import com.pet.entity.Hospitalization;
import com.pet.entity.Pet;
import com.pet.mapper.DoctorMapper;
import com.pet.mapper.HospitalizationMapper;
import com.pet.mapper.PetMapper;
import com.pet.service.ClinicService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

/**
 * 后台：住院登记与出院结算。
 */
@Controller
@RequestMapping("/admin/hospitalizations")
public class AdminWardController {

    private final HospitalizationMapper hospitalizationMapper;
    private final PetMapper petMapper;
    private final DoctorMapper doctorMapper;
    private final ClinicService clinicService;
    private final ViewHelper viewHelper;

    public AdminWardController(HospitalizationMapper hospitalizationMapper, PetMapper petMapper,
                               DoctorMapper doctorMapper, ClinicService clinicService, ViewHelper viewHelper) {
        this.hospitalizationMapper = hospitalizationMapper;
        this.petMapper = petMapper;
        this.doctorMapper = doctorMapper;
        this.clinicService = clinicService;
        this.viewHelper = viewHelper;
    }

    @GetMapping
    public String list(Model model) {
        List<Hospitalization> list = hospitalizationMapper.selectList(Wrappers.<Hospitalization>lambdaQuery()
                .orderByDesc(Hospitalization::getStatus).orderByDesc(Hospitalization::getInDate));
        viewHelper.fillHospitalizations(list);
        List<Pet> pets = petMapper.selectList(null);
        viewHelper.fillPets(pets);
        model.addAttribute("list", list);
        model.addAttribute("pets", pets);
        model.addAttribute("doctors", doctorMapper.selectList(Wrappers.<Doctor>lambdaQuery().eq(Doctor::getStatus, 1)));
        model.addAttribute("inCount", list.stream().filter(h -> "IN".equals(h.getStatus())).count());
        return "admin/hospitalizations";
    }

    @PostMapping("/admit")
    public String admit(@RequestParam Long petId, @RequestParam Long doctorId, @RequestParam String ward,
                        @RequestParam(required = false) String reason,
                        @RequestParam(required = false) BigDecimal dailyFee,
                        RedirectAttributes ra) {
        try {
            clinicService.admit(petId, doctorId, ward, reason, dailyFee);
            ra.addFlashAttribute("msg", "住院登记成功");
        } catch (BusinessException e) {
            ra.addFlashAttribute("err", e.getMessage());
        }
        return "redirect:/admin/hospitalizations";
    }

    @PostMapping("/{id}/discharge")
    public String discharge(@PathVariable Long id, RedirectAttributes ra) {
        try {
            clinicService.discharge(id);
            ra.addFlashAttribute("msg", "已办理出院并完成费用结算");
        } catch (BusinessException e) {
            ra.addFlashAttribute("err", e.getMessage());
        }
        return "redirect:/admin/hospitalizations";
    }
}
