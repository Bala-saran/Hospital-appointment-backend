package com.hospital.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

/**
 * Creates and reads JWT tokens.
 * Old project used a cookie ("doctor_session=...") stored in an in-memory Map.
 * Android apps don't have cookies, so instead we hand back a JWT string after
 * login. The Android app stores it (SharedPreferences) and sends it back as:
 *   Authorization: Bearer <token>
 * on every request to a protected endpoint.
 */
@Component
public class JwtUtil {

    private final SecretKey key;
    private final long expirationMs;

    public JwtUtil(@Value("${jwt.secret}") String secret,
                    @Value("${jwt.expiration-ms}") long expirationMs) {
        // Key must be at least 256 bits for HS256 - the default secret in
        // application.properties is long enough, but ALWAYS override it in production.
        this.key = Keys.hmacShaKeyFor(secret.getBytes());
        this.expirationMs = expirationMs;
    }

    /** role is "ADMIN" or "DOCTOR". id is admin_id or doctor_id. */
    public String generateToken(int id, String role) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);
        return Jwts.builder()
                .subject(String.valueOf(id))
                .claim("role", role)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(key)
                .compact();
    }

    /** Returns claims if the token is valid, throws JwtException if not/expired. */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public int extractId(Claims claims) {
        return Integer.parseInt(claims.getSubject());
    }

    public String extractRole(Claims claims) {
        return claims.get("role", String.class);
    }
}
