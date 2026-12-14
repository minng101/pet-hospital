package com.pet.interceptor;

import com.pet.common.SessionUtil;
import com.pet.entity.SysUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 登录与角色拦截器。
 *
 * <ul>
 *   <li>/user/**  要求已登录；</li>
 *   <li>/doctor/** 要求角色为 DOCTOR 或 ADMIN；</li>
 *   <li>/admin/**  要求角色为 ADMIN。</li>
 * </ul>
 * 未登录跳转登录页并带上 redirect 参数，登录后回到原页面。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        HttpSession session = request.getSession(false);
        SysUser user = session == null ? null : SessionUtil.get(session);
        String uri = request.getRequestURI();

        if (user == null) {
            String query = request.getQueryString();
            String target = URLEncoder.encode(query == null ? uri : uri + "?" + query, StandardCharsets.UTF_8);
            response.sendRedirect(request.getContextPath() + "/auth/login?redirect=" + target);
            return false;
        }

        if (uri.startsWith("/admin/") && !"ADMIN".equals(user.getRole())) {
            response.sendRedirect(request.getContextPath() + "/403");
            return false;
        }
        if (uri.startsWith("/doctor/") && !("DOCTOR".equals(user.getRole()) || "ADMIN".equals(user.getRole()))) {
            response.sendRedirect(request.getContextPath() + "/403");
            return false;
        }
        return true;
    }
}
