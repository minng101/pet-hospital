package com.pet.common;

import com.pet.entity.SysUser;
import jakarta.servlet.http.HttpSession;

/**
 * 会话工具类：统一读写当前登录用户，避免各控制器里散落魔法字符串。
 */
public final class SessionUtil {

    public static final String LOGIN_USER = "loginUser";

    private SessionUtil() {
    }

    public static SysUser get(HttpSession session) {
        Object o = session.getAttribute(LOGIN_USER);
        return o instanceof SysUser ? (SysUser) o : null;
    }

    public static Long userId(HttpSession session) {
        SysUser u = get(session);
        return u == null ? null : u.getId();
    }

    public static String role(HttpSession session) {
        SysUser u = get(session);
        return u == null ? "" : u.getRole();
    }

    public static boolean hasRole(HttpSession session, String role) {
        return role.equals(role(session));
    }

    public static String displayName(HttpSession session) {
        SysUser u = get(session);
        if (u == null) {
            return "";
        }
        return u.getRealName() == null || u.getRealName().isBlank() ? u.getUsername() : u.getRealName();
    }
}
