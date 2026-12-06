package com.hospital.controller;

import com.hospital.dto.ApiResponse;
import com.hospital.dto.AppointmentDtos.AppointmentView;
import com.hospital.dto.DoctorDtos.AddDoctorRequest;
import com.hospital.dto.DoctorDtos.AddScheduleRequest;
import com.hospital.dto.DoctorDtos.DoctorView;
import com.hospital.dto.DoctorDtos.ToggleDoctorRequest;
import com.hospital.dto.DoctorDtos.UpdateStatusRequest;
import com.hospital.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Every method here is only reachable with a valid ADMIN JWT - enforced by
 * JwtAuthInterceptor (registered on /api/** and checks the /api/admin/ prefix).
 * You never need to check auth manually inside these methods.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService service;

    public AdminController(AdminService service) {
        this.service = service;
    }

    @GetMapping("/doctors")
    public ApiResponse<List<DoctorView>> listDoctors() {
        return ApiResponse.ok(service.listDoctors());
    }

    @PostMapping("/doctors")
    public ApiResponse<Void> addDoctor(@Valid @RequestBody AddDoctorRequest req) {
        service.addDoctor(req);
        return ApiResponse.ok("Doctor added", null);
    }

    @DeleteMapping("/doctors/{id}")
    public ApiResponse<Void> removeDoctor(@PathVariable("id") int doctorId) {
        service.removeDoctor(doctorId);
        return ApiResponse.ok("Doctor removed", null);
    }

    @PatchMapping("/doctors/{id}/status")
    public ApiResponse<Void> toggleDoctor(@PathVariable("id") int doctorId, @RequestBody ToggleDoctorRequest req) {
        service.toggleDoctor(doctorId, req.isActive());
        return ApiResponse.ok(req.isActive() ? "Doctor restored" : "Doctor placed on hold", null);
    }

    @PostMapping("/schedules")
    public ApiResponse<Void> addSchedule(@Valid @RequestBody AddScheduleRequest req) {
        service.addSchedule(req);
        return ApiResponse.ok("Schedule added", null);
    }

    @GetMapping("/appointments")
    public ApiResponse<List<AppointmentView>> allAppointments() {
        return ApiResponse.ok(service.listAllAppointments());
    }

    @PutMapping("/appointments/{id}/status")
    public ApiResponse<Void> updateStatus(@PathVariable("id") int appointmentId, @Valid @RequestBody UpdateStatusRequest req) {
        service.updateAppointmentStatus(appointmentId, req.status());
        return ApiResponse.ok("Status updated", null);
    }
}
