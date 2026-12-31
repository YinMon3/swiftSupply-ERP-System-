package com.supply.swift.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class SessionInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String uri = request.getRequestURI();
        HttpSession session = request.getSession(false);

        if (uri.startsWith("/admin")) {
            if (session == null || session.getAttribute("loggedInAdmin") == null) {
                response.sendRedirect("/login?role=Admin&error=unauthorized");
                return false;
            }
        } else if (uri.startsWith("/employee")) {
            if (session == null || session.getAttribute("loggedInEmployee") == null) {
                response.sendRedirect("/login?role=Employee&error=unauthorized");
                return false;
            }
        } else if (uri.startsWith("/customer")) {
            if (session == null || session.getAttribute("loggedInCustomer") == null) {
                response.sendRedirect("/login?role=Customer&error=unauthorized");
                return false;
            }
        }
        return true;
    }
}
