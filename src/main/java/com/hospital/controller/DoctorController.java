package com.hospital.controller;

import com.hospital.dto.ApiResponse;
import com.hospital.dto.AppointmentDtos.AppointmentView;
import com.hospital.dto.DoctorDtos.AddScheduleRequest;
import com.hospital.dto.DoctorDtos.UpdateStatusRequest;
import com.hospital.service.DoctorService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Every method here is only reachable with a valid DOCTOR JWT.
 * The doctorId always comes from request.getAttribute("userId") - set by
 * JwtAuthInterceptor after verifying the token - NEVER from the request body.
 * This is what stops Doctor A from managing Doctor B's appointments.
 */
@RestController
@RequestMapping("/api/doctor")
public class DoctorController {

    private final DoctorService service;

    public DoctorController(DoctorService service) {
        this.service = service;
    }

    private int currentDoctorId(HttpServletRequest request) {
        return (int) request.getAttribute("userId");
    }

    @PostMapping("/schedule")
    public ApiResponse<Void> addSchedule(HttpServletRequest request, @Valid @RequestBody AddScheduleRequest req) {
        service.addOwnSchedule(currentDoctorId(request), req);
        return ApiResponse.ok("Schedule added", null);
    }

    @GetMapping("/appointments")
    public ApiResponse<List<AppointmentView>> myAppointments(HttpServletRequest request) {
        return ApiResponse.ok(service.myAppointments(currentDoctorId(request)));
    }

    @PutMapping("/appointments/{id}/status")
    public ApiResponse<Void> updateStatus(HttpServletRequest request, @PathVariable("id") int appointmentId,
                                           @Valid @RequestBody UpdateStatusRequest req) {
        service.updateStatus(currentDoctorId(request), appointmentId, req.status());
        return ApiResponse.ok("Status updated", null);
    }

    @DeleteMapping("/appointments/{id}")
    public ApiResponse<Void> deleteAppointment(HttpServletRequest request, @PathVariable("id") int appointmentId) {
        service.deleteAppointment(currentDoctorId(request), appointmentId);
        return ApiResponse.ok("Appointment deleted", null);
    }
}
