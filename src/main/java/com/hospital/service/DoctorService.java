package com.hospital.service;

import com.hospital.dto.AppointmentDtos.AppointmentView;
import com.hospital.dto.DoctorDtos.AddScheduleRequest;
import com.hospital.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Ported from DoctorHandler.java. Every method takes the doctorId that came
 * from the verified JWT (see JwtAuthInterceptor) - never trust a doctorId
 * sent in the request body, always use the one from the token. This is what
 * enforces "a doctor can only manage their own appointments/schedule".
 */
@Service
public class DoctorService {

    private final JdbcTemplate jdbc;

    public DoctorService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Same validation + batch INSERT as DoctorHandler.addSchedule(). */
    public void addOwnSchedule(int doctorId, AddScheduleRequest req) {
        LocalDate from = LocalDate.parse(req.dateFrom());
        LocalDate to = LocalDate.parse(req.dateTo());
        LocalTime start = LocalTime.parse(req.startTime());
        LocalTime end = LocalTime.parse(req.endTime());
        String lunchStart = req.lunchStart() == null ? "12:30" : req.lunchStart();
        String lunchEnd = req.lunchEnd() == null ? "13:30" : req.lunchEnd();
        LocalTime lStart = LocalTime.parse(lunchStart);
        LocalTime lEnd = LocalTime.parse(lunchEnd);
        int duration = req.slotDuration() == null ? 30 : req.slotDuration();

        if (to.isBefore(from) || from.plusDays(6).isBefore(to) || !end.isAfter(start) || !lEnd.isAfter(lStart)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Use a maximum 7-day range and valid times.");
        }

        String sql = "INSERT INTO doctor_schedules (doctor_id, available_date, start_time, end_time, slot_duration, lunch_start, lunch_end) VALUES (?, ?, ?, ?, ?, ?, ?)";
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            jdbc.update(sql, doctorId, date.toString(), req.startTime(), req.endTime(), duration, lunchStart, lunchEnd);
        }
    }

    /** Same query as DoctorHandler.appointments(). */
    public List<AppointmentView> myAppointments(int doctorId) {
        String sql = "SELECT a.* FROM appointments a WHERE a.doctor_id = ? ORDER BY a.appointment_date, a.appointment_time";
        return jdbc.query(sql, (rs, rowNum) -> new AppointmentView(
                rs.getInt("appointment_id"), rs.getString("patient_name"), rs.getString("patient_phone"),
                rs.getString("patient_email"), doctorId, null, null,
                rs.getString("appointment_date"), rs.getString("appointment_time"),
                rs.getString("status"), rs.getString("reason")
        ), doctorId);
    }

    /** Same WHERE clause (doctor_id = ? AND appointment_id = ?) as DoctorHandler - a doctor can only touch their own appointments. */
    public void updateStatus(int doctorId, int appointmentId, String status) {
        int rows = jdbc.update("UPDATE appointments SET status = ? WHERE appointment_id = ? AND doctor_id = ?",
                status, appointmentId, doctorId);
        if (rows == 0) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Appointment not found for this doctor");
        }
    }

    public void deleteAppointment(int doctorId, int appointmentId) {
        int rows = jdbc.update("DELETE FROM appointments WHERE appointment_id = ? AND doctor_id = ?", appointmentId, doctorId);
        if (rows == 0) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Appointment not found for this doctor");
        }
    }
}
