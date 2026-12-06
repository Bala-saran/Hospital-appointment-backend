package com.hospital.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class DoctorDtos {

    public record AddDoctorRequest(
            @NotBlank(message = "name is required") String name,
            @NotBlank(message = "specialization is required") String specialization,
            @Email(message = "email must be valid") @NotBlank(message = "email is required") String email,
            String phone,
            @NotBlank(message = "username is required") String username,
            @NotBlank(message = "password is required") String password
    ) {}

    public record ToggleDoctorRequest(boolean isActive) {}

    public record DoctorView(
            int doctorId, String name, String specialization, String email,
            String phone, boolean isActive
    ) {}

    /** dateFrom/dateTo max 7 day range, same rule as the old handlers. doctorId is required only for the admin endpoint. */
    public record AddScheduleRequest(
            Integer doctorId,
            @NotBlank(message = "dateFrom is required") String dateFrom,
            @NotBlank(message = "dateTo is required") String dateTo,
            @NotBlank(message = "startTime is required") String startTime,
            @NotBlank(message = "endTime is required") String endTime,
            String lunchStart,
            String lunchEnd,
            Integer slotDuration
    ) {}

    public record UpdateStatusRequest(@NotBlank(message = "status is required") String status) {}
}
