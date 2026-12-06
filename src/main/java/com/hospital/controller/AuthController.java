package com.hospital.controller;

import com.hospital.dto.ApiResponse;
import com.hospital.dto.AuthDtos.LoginRequest;
import com.hospital.dto.AuthDtos.LoginResponse;
import com.hospital.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * POST /api/admin/login  -> {token, id, role: "ADMIN"}
 * POST /api/doctor/login -> {token, id, role: "DOCTOR"}
 *
 * These two paths are the ONLY /api/admin/** and /api/doctor/** routes that
 * don't require a token (see JwtAuthInterceptor) - that's how you get one.
 * Android: store the token (SharedPreferences), send it back as
 *   Authorization: Bearer <token>
 * on every subsequent admin/doctor API call.
 */
@RestController
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/api/admin/login")
    public ApiResponse<LoginResponse> adminLogin(@Valid @RequestBody LoginRequest req) {
        return ApiResponse.ok(authService.adminLogin(req.username(), req.password()));
    }

    @PostMapping("/api/doctor/login")
    public ApiResponse<LoginResponse> doctorLogin(@Valid @RequestBody LoginRequest req) {
        return ApiResponse.ok(authService.doctorLogin(req.username(), req.password()));
    }
}
