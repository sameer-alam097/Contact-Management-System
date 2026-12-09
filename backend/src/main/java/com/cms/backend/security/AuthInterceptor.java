package com.cms.backend.security;

import com.cms.backend.exception.ApiException;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {
    private final JwtUtil jwt;

    public AuthInterceptor(JwtUtil jwt) { this.jwt = jwt; }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) return true;

        String h = req.getHeader("Authorization");
        if (h == null || !h.startsWith("Bearer "))
            throw new ApiException(401, "NO_TOKEN", "Please log in first");

        Claims c;
        try {
            c = jwt.parse(h.substring(7));
        } catch (Exception e) {
            throw new ApiException(401, "BAD_TOKEN", "Session expired, please log in again");
        }

        String role = c.get("role", String.class);
        if (req.getRequestURI().startsWith("/api/cms/") && !"CMS_TEAM".equals(role))
            throw new ApiException(403, "FORBIDDEN", "This is only for the Admin account");

        req.setAttribute("userId", Long.valueOf(c.getSubject()));
        return true;
    }
}
