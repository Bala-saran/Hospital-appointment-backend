package com.hospital.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Runs once every time the app starts. Looks at every password in `admin`
 * and `doctors`, and if it doesn't already look like a BCrypt hash
 * (BCrypt hashes always start with "$2a$", "$2b$" or "$2y$"), hashes it in
 * place. This is what migrates your existing plain-text demo passwords
 * (admin123, arun123, ...) to BCrypt the first time you run this version -
 * after that first run there's nothing left to migrate, so it's a no-op on
 * every future startup. You don't need to run anything manually.
 */
@Component
public class PasswordMigrationRunner implements CommandLineRunner {

    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;

    public PasswordMigrationRunner(JdbcTemplate jdbc, PasswordEncoder encoder) {
        this.jdbc = jdbc;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        migrateTable("admin", "admin_id", "password");
        migrateTable("doctors", "doctor_id", "password");
    }

    private void migrateTable(String table, String idColumn, String passwordColumn) {
        String selectSql = "SELECT " + idColumn + " AS id, " + passwordColumn + " AS pwd FROM " + table;
        for (Map<String, Object> row : jdbc.queryForList(selectSql)) {
            Object pwd = row.get("pwd");
            if (pwd == null) continue;
            String password = pwd.toString();
            if (isAlreadyHashed(password)) continue;

            int id = ((Number) row.get("id")).intValue();
            String hashed = encoder.encode(password);
            jdbc.update("UPDATE " + table + " SET " + passwordColumn + " = ? WHERE " + idColumn + " = ?", hashed, id);
            System.out.println("[password-migration] hashed plain-text password for " + table + " id=" + id);
        }
    }

    private boolean isAlreadyHashed(String password) {
        return password.startsWith("$2a$") || password.startsWith("$2b$") || password.startsWith("$2y$");
    }
}
