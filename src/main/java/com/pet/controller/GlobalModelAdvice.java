package com.pet.controller;

import com.pet.common.SessionUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.ui.Model;

/**
 * 向所有模板注入当前登录用户，供导航栏渲染。
 */
@ControllerAdvice
public class GlobalModelAdvice {

    @ModelAttribute
    public void injectUser(Model model, HttpSession session) {
        model.addAttribute("loginUser", SessionUtil.get(session));
    }
}
