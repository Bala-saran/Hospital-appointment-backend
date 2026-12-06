package com.hospital;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point. Spring Boot auto-configures the embedded Tomcat server,
 * the DataSource (from application.properties), and JdbcTemplate.
 * Run this instead of the old Main.java.
 */
@SpringBootApplication
public class HospitalBackendApplication {
    public static void main(String[] args) {
        SpringApplication.run(HospitalBackendApplication.class, args);
    }
}
