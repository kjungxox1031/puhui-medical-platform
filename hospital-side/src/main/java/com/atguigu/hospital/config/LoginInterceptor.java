package com.atguigu.hospital.config;

import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.PrintWriter;

/**
 * 医院端登录拦截器：未登录时页面请求跳转登录页，ajax 请求返回未登录提示
 */
public class LoginInterceptor implements HandlerInterceptor {

    private static final String SESSION_LOGIN_USER = "LOGIN_USER";

    private static final String LOGIN_PAGE = "/login";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(SESSION_LOGIN_USER) != null) {
            return true;
        }

        if (isAjaxRequest(request)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            PrintWriter writer = response.getWriter();
            writer.write("{\"code\":201,\"message\":\"未登录或会话已失效，请重新登录\",\"data\":null}");
            writer.flush();
            return false;
        }

        response.sendRedirect(request.getContextPath() + LOGIN_PAGE);
        return false;
    }

    /**
     * 判断是否为 ajax 请求，用于决定返回跳转还是 JSON 提示
     */
    private boolean isAjaxRequest(HttpServletRequest request) {
        String requestedWith = request.getHeader("X-Requested-With");
        if ("XMLHttpRequest".equalsIgnoreCase(requestedWith)) {
            return true;
        }
        String accept = request.getHeader("Accept");
        return accept != null && accept.contains("application/json");
    }
}