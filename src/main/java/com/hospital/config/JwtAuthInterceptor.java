package com.hospital.config;

import com.hospital.util.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Runs before controller methods on protected routes.
 * Checks "Authorization: Bearer <token>" header, verifies it, and checks the
 * role matches what the route needs (ADMIN can't call doctor APIs and vice versa -
 * this is requirement #9/#10 from your spec: patients/doctors/admins must not
 * cross into each other's APIs).
 *
 * On success, puts userId and role into request attributes so controllers can read them.
 */
@Component
public class JwtAuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    public JwtAuthInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String path = request.getRequestURI();

        // Login endpoints must be reachable WITHOUT a token (that's how you get the token)
        if (path.equals("/api/admin/login") || path.equals("/api/doctor/login")) {
            return true;
        }

        String requiredRole = path.startsWith("/api/admin/") ? "ADMIN"
                : path.startsWith("/api/doctor/") ? "DOCTOR"
                : null;

        if (requiredRole == null) {
            return true; // not a protected route (e.g. public /api/doctors, /api/appointments)
        }

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Missing or invalid Authorization header");
            return false;
        }

        try {
            Claims claims = jwtUtil.parseToken(header.substring(7));
            String role = jwtUtil.extractRole(claims);
            if (!requiredRole.equals(role)) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "This account type cannot access this API");
                return false;
            }
            request.setAttribute("userId", jwtUtil.extractId(claims));
            request.setAttribute("role", role);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid or expired token");
            return false;
        }
    }
}
