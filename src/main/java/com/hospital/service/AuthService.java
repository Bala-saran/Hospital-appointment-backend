package com.hospital.service;

import com.hospital.dto.AuthDtos.LoginResponse;
import com.hospital.exception.ApiException;
import com.hospital.util.JwtUtil;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Ported from AdminHandler.login() and DoctorHandler.login(), but now compares
 * passwords with BCrypt instead of a plain "password = ?" SQL match. The
 * PasswordMigrationRunner (runs at startup) hashes any old plain-text
 * passwords the first time this version runs, so your existing admin/arun/
 * priya/etc. logins keep working with the SAME passwords - just properly
 * hashed now.
 */
@Service
public class AuthService {

    private final JdbcTemplate jdbc;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder encoder;

    public AuthService(JdbcTemplate jdbc, JwtUtil jwtUtil, PasswordEncoder encoder) {
        this.jdbc = jdbc;
        this.jwtUtil = jwtUtil;
        this.encoder = encoder;
    }

    public LoginResponse adminLogin(String username, String password) {
        String cleanUsername = username.replaceAll("\\s+", "");
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT admin_id, password FROM admin WHERE username = ?", cleanUsername);
        if (rows.isEmpty() || !encoder.matches(password, (String) rows.get(0).get("password"))) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid admin credentials");
        }
        int id = ((Number) rows.get(0).get("admin_id")).intValue();
        return new LoginResponse(jwtUtil.generateToken(id, "ADMIN"), id, "ADMIN");
    }

    /** Same lookup rule as DoctorHandler.login(): username OR email, must be is_active. */
    public LoginResponse doctorLogin(String usernameOrEmail, String password) {
        String clean = usernameOrEmail.replaceAll("\\s+", "");
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT doctor_id, password FROM doctors WHERE is_active = TRUE AND (username = ? OR email = ?)",
                clean, clean);
        if (rows.isEmpty() || !encoder.matches(password, (String) rows.get(0).get("password"))) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid doctor credentials");
        }
        int id = ((Number) rows.get(0).get("doctor_id")).intValue();
        return new LoginResponse(jwtUtil.generateToken(id, "DOCTOR"), id, "DOCTOR");
    }
}
