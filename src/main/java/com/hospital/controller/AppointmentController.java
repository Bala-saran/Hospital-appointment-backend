package com.hospital.controller;

import com.hospital.dto.ApiResponse;
import com.hospital.dto.AppointmentDtos.AppointmentView;
import com.hospital.dto.AppointmentDtos.BookAppointmentRequest;
import com.hospital.dto.AppointmentDtos.DoctorSummary;
import com.hospital.exception.ApiException;
import com.hospital.service.AppointmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Public patient flow - no authentication, exactly like the old AppointmentHandler.
 * Endpoints:
 *   GET  /api/doctors?date=yyyy-MM-dd          -> doctors available that date
 *   GET  /api/doctors/{id}/slots?date=          -> free time slots
 *   POST /api/appointments                      -> book
 *   GET  /api/appointments?phone=xxxxxxxxxx      -> lookup by phone (patient's "My Appointments")
 */
@RestController
@RequestMapping("/api")
public class AppointmentController {

    private final AppointmentService service;

    public AppointmentController(AppointmentService service) {
        this.service = service;
    }

    @GetMapping("/doctors")
    public ApiResponse<List<DoctorSummary>> doctorsAvailableOn(@RequestParam String date) {
        return ApiResponse.ok(service.doctorsAvailableOn(date));
    }

    @GetMapping("/doctors/{id}/slots")
    public ApiResponse<List<String>> slots(@PathVariable("id") int doctorId, @RequestParam String date) {
        return ApiResponse.ok(service.availableSlots(doctorId, date));
    }

    @PostMapping("/appointments")
    public ApiResponse<Void> book(@Valid @RequestBody BookAppointmentRequest req) {
        service.book(req);
        return ApiResponse.ok("Appointment booked successfully", null);
    }

    @GetMapping("/appointments")
    public ApiResponse<List<AppointmentView>> myAppointments(@RequestParam String phone) {
        if (!phone.matches("[0-9]{10}")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "phone must be exactly 10 digits");
        }
        return ApiResponse.ok(service.findByPhone(phone));
    }
}
