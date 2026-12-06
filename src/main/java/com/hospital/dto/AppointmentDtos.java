package com.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Holds the small request/response record types used by the patient appointment flow. */
public class AppointmentDtos {

    public record BookAppointmentRequest(
            @NotBlank(message = "doctorId is required") String doctorId,
            @NotBlank(message = "appointmentDate is required") String appointmentDate, // yyyy-MM-dd
            @NotBlank(message = "appointmentTime is required") String appointmentTime, // HH:mm:ss
            @NotBlank(message = "patientName is required") String patientName,
            @Pattern(regexp = "[0-9]{10}", message = "patientPhone must be exactly 10 digits") String patientPhone,
            String patientEmail,
            String reason
    ) {}

    public record DoctorSummary(int doctorId, String name, String specialization) {}

    public record AppointmentView(
            int appointmentId,
            String patientName,
            String patientPhone,
            String patientEmail,
            int doctorId,
            String doctorName,
            String specialization,
            String appointmentDate,
            String appointmentTime,
            String status,
            String reason
    ) {}
}
