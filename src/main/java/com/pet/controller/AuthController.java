package com.pet.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.pet.common.BusinessException;
import com.pet.common.SessionUtil;
import com.pet.entity.SysUser;
import com.pet.mapper.SysUserMapper;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 登录注册与个人资料。
 */
@Controller
public class AuthController {

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public AuthController(SysUserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/auth/login")
    public String loginPage(@RequestParam(required = false) String redirect, Model model) {
        model.addAttribute("redirect", redirect);
        return "auth/login";
    }

    @PostMapping("/auth/login")
    public String login(@RequestParam String username,
                        @RequestParam String password,
                        @RequestParam(required = false) String redirect,
                        HttpSession session,
                        Model model) {
        SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username));
        if (user == null || !passwordEncoder.matches(password, user.getPassword())) {
            model.addAttribute("error", "用户名或密码不正确");
            model.addAttribute("username", username);
            model.addAttribute("redirect", redirect);
            return "auth/login";
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            model.addAttribute("error", "该账号已被禁用，请联系管理员");
            return "auth/login";
        }
        session.setAttribute(SessionUtil.LOGIN_USER, user);
        if (redirect != null && !redirect.isBlank() && redirect.startsWith("/")) {
            return "redirect:" + redirect;
        }
        return "redirect:" + homeOf(user);
    }

    private String homeOf(SysUser user) {
        return switch (user.getRole()) {
            case "ADMIN" -> "/admin/dashboard";
            case "DOCTOR" -> "/doctor/workbench";
            default -> "/";
        };
    }

    @GetMapping("/auth/register")
    public String registerPage() {
        return "auth/register";
    }

    @PostMapping("/auth/register")
    public String register(@RequestParam String username,
                           @RequestParam String password,
                           @RequestParam String confirmPassword,
                           @RequestParam(required = false) String realName,
                           @RequestParam(required = false) String phone,
                           Model model) {
        try {
            if (username == null || username.trim().length() < 3) {
                throw new BusinessException("用户名至少 3 个字符");
            }
            if (password == null || password.length() < 6) {
                throw new BusinessException("密码至少 6 位");
            }
            if (!password.equals(confirmPassword)) {
                throw new BusinessException("两次输入的密码不一致");
            }
            Long exists = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username.trim()));
            if (exists != null && exists > 0) {
                throw new BusinessException("该用户名已被注册");
            }
            SysUser u = new SysUser();
            u.setUsername(username.trim());
            u.setPassword(passwordEncoder.encode(password));
            u.setRealName(realName);
            u.setPhone(phone);
            u.setRole("USER");
            u.setStatus(1);
            u.setCreateTime(LocalDateTime.now());
            u.setUpdateTime(LocalDateTime.now());
            userMapper.insert(u);
            model.addAttribute("success", "注册成功，请登录");
            return "auth/login";
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("username", username);
            model.addAttribute("realName", realName);
            model.addAttribute("phone", phone);
            return "auth/register";
        }
    }

    @GetMapping("/auth/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }

    @GetMapping("/user/profile")
    public String profile(HttpSession session, Model model) {
        SysUser user = userMapper.selectById(SessionUtil.userId(session));
        model.addAttribute("user", user);
        return "user/profile";
    }

    @PostMapping("/user/profile")
    public String updateProfile(@RequestParam String realName,
                                @RequestParam(required = false) String phone,
                                @RequestParam(required = false) String email,
                                HttpSession session,
                                RedirectAttributes ra) {
        SysUser user = userMapper.selectById(SessionUtil.userId(session));
        user.setRealName(realName);
        user.setPhone(phone);
        user.setEmail(email);
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);
        session.setAttribute(SessionUtil.LOGIN_USER, user);
        ra.addFlashAttribute("msg", "资料已更新");
        return "redirect:/user/profile";
    }

    @PostMapping("/user/password")
    public String changePassword(@RequestParam String oldPassword,
                                 @RequestParam String newPassword,
                                 @RequestParam String confirmPassword,
                                 HttpSession session,
                                 RedirectAttributes ra) {
        SysUser user = userMapper.selectById(SessionUtil.userId(session));
        try {
            if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
                throw new BusinessException("原密码不正确");
            }
            if (newPassword.length() < 6) {
                throw new BusinessException("新密码至少 6 位");
            }
            if (!newPassword.equals(confirmPassword)) {
                throw new BusinessException("两次输入的新密码不一致");
            }
            user.setPassword(passwordEncoder.encode(newPassword));
            user.setUpdateTime(LocalDateTime.now());
            userMapper.updateById(user);
            ra.addFlashAttribute("msg", "密码修改成功");
        } catch (BusinessException e) {
            ra.addFlashAttribute("err", e.getMessage());
        }
        return "redirect:/user/profile";
    }

    /** 演示账号提示（登录页展示，方便验收）。 */
    @ModelAttribute("demoAccounts")
    public List<String> demoAccounts() {
        return List.of("admin / 123456（管理员）", "doctor1 / 123456（医生）", "user1 / 123456（客户）");
    }
}
