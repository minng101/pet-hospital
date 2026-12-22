package com.pet.controller;

import com.pet.service.ClinicMessages;
import org.springframework.transaction.annotation.Transactional;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.pet.common.BusinessException;
import com.pet.common.SessionUtil;
import com.pet.entity.Appointment;
import com.pet.entity.Pet;
import com.pet.mapper.AppointmentMapper;
import com.pet.mapper.PetMapper;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 宠物档案管理（客户侧）。
 */
@Controller
@RequestMapping("/user/pets")
public class PetController {

    private final PetMapper petMapper;
    private final AppointmentMapper appointmentMapper;

    private final ClinicMessages messages;

    public PetController(ClinicMessages messages, PetMapper petMapper, AppointmentMapper appointmentMapper) {
        this.messages = messages;
        this.petMapper = petMapper;
        this.appointmentMapper = appointmentMapper;
    }

    @GetMapping
    public String list(HttpSession session, Model model) {
        List<Pet> pets = petMapper.selectList(Wrappers.<Pet>lambdaQuery()
                .eq(Pet::getUserId, SessionUtil.userId(session))
                .orderByDesc(Pet::getCreateTime));
        model.addAttribute("pets", pets);
        return "user/pets";
    }

    @GetMapping("/form")
    public String form(@RequestParam(required = false) Long id, HttpSession session, Model model) {
        Pet pet = new Pet();
        if (id != null) {
            pet = petMapper.selectById(id);
            if (pet == null || !pet.getUserId().equals(SessionUtil.userId(session))) {
                throw new BusinessException("宠物档案不存在");
            }
        }
        model.addAttribute("pet", pet);
        return "user/pet-form";
    }

    @Transactional
    @PostMapping("/save")
    public String save(@ModelAttribute Pet form,
                       @RequestParam(required = false) String birthdayText,
                       HttpSession session,
                       RedirectAttributes ra) {
        Long userId = SessionUtil.userId(session);
        try {
            if (form.getName() == null || form.getName().isBlank()) {
                throw new BusinessException("请填写宠物昵称");
            }
            if (birthdayText != null && !birthdayText.isBlank()) {
                form.setBirthday(LocalDate.parse(birthdayText));
            }
            if (form.getWeight() != null && form.getWeight().compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessException("体重不能为负数");
            }
            if (form.getSpecies() == null || form.getSpecies().isBlank()) {
                form.setSpecies("DOG");
            }
            if (form.getGender() == null || form.getGender().isBlank()) {
                form.setGender("M");
            }
            if (form.getSterilized() == null) {
                form.setSterilized(0);
            }
            form.setUserId(userId);
            if (form.getId() == null) {
                form.setCreateTime(LocalDateTime.now());
                petMapper.insert(form);
                messages.role("ADMIN", "客户已新增宠物档案", "/admin/pets");
                ra.addFlashAttribute("msg", "宠物档案已创建");
            } else {
                Pet exist = petMapper.selectById(form.getId());
                if (exist == null || !exist.getUserId().equals(userId)) {
                    throw new BusinessException("宠物档案不存在");
                }
                form.setCreateTime(exist.getCreateTime());
                petMapper.updateById(form);
                messages.role("ADMIN", "客户已修改宠物档案", "/admin/pets");
                ra.addFlashAttribute("msg", "宠物档案已更新");
            }
        } catch (BusinessException e) {
            ra.addFlashAttribute("err", e.getMessage());
            return "redirect:/user/pets";
        }
        return "redirect:/user/pets";
    }

    @Transactional
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, HttpSession session, RedirectAttributes ra) {
        Pet pet = petMapper.selectById(id);
        if (pet == null || !pet.getUserId().equals(SessionUtil.userId(session))) {
            throw new BusinessException("宠物档案不存在");
        }
        Long running = appointmentMapper.selectCount(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getPetId, id)
                .eq(Appointment::getStatus, "BOOKED"));
        if (running != null && running > 0) {
            ra.addFlashAttribute("err", "该宠物还有未就诊的预约，不能删除");
            return "redirect:/user/pets";
        }
        petMapper.deleteById(id);
        messages.role("ADMIN", "客户已删除宠物档案", "/admin/pets");
        ra.addFlashAttribute("msg", "宠物档案已删除");
        return "redirect:/user/pets";
    }
}
