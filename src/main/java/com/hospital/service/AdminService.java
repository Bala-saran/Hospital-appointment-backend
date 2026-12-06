package com.hospital.service;

import com.hospital.dto.AppointmentDtos.AppointmentView;
import com.hospital.dto.DoctorDtos.AddDoctorRequest;
import com.hospital.dto.DoctorDtos.AddScheduleRequest;
import com.hospital.dto.DoctorDtos.DoctorView;
import com.hospital.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Ported from AdminHandler.java - doctor CRUD, doctor schedules, viewing/updating all appointments. */
@Service
public class AdminService {

    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;

    public AdminService(JdbcTemplate jdbc, PasswordEncoder encoder) {
        this.jdbc = jdbc;
        this.encoder = encoder;
    }

    public List<DoctorView> listDoctors() {
        return jdbc.query("SELECT * FROM doctors ORDER BY name", (rs, rowNum) -> new DoctorView(
                rs.getInt("doctor_id"), rs.getString("name"), rs.getString("specialization"),
                rs.getString("email"), rs.getString("phone"), rs.getBoolean("is_active")
        ));
    }

    /** Same INSERT as AdminHandler.addDoctor(), but the password is now BCrypt-hashed before it's stored. */
    public void addDoctor(AddDoctorRequest req) {
        String sql = "INSERT INTO doctors (name, specialization, email, phone, username, password) VALUES (?, ?, ?, ?, ?, ?)";
        jdbc.update(sql, req.name(), req.specialization(), req.email().replaceAll("\\s+", ""),
                req.phone(), req.username().replaceAll("\\s+", ""), encoder.encode(req.password()));
    }

    public void removeDoctor(int doctorId) {
        jdbc.update("DELETE FROM doctors WHERE doctor_id = ?", doctorId);
    }

    public void toggleDoctor(int doctorId, boolean isActive) {
        jdbc.update("UPDATE doctors SET is_active = ? WHERE doctor_id = ?", isActive, doctorId);
    }

    /** Same validation + batch INSERT as AdminHandler.addSchedule() (max 7-day range). */
    public void addSchedule(AddScheduleRequest req) {
        if (req.doctorId() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "doctorId is required");
        }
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
            jdbc.update(sql, req.doctorId(), date.toString(), req.startTime(), req.endTime(), duration, lunchStart, lunchEnd);
        }
    }

    /** Same query as AdminHandler.appointmentsPage(). */
    public List<AppointmentView> listAllAppointments() {
        String sql = "SELECT a.*, d.name AS doctor_name, d.specialization FROM appointments a "
                + "JOIN doctors d ON d.doctor_id = a.doctor_id ORDER BY a.appointment_date, a.appointment_time";
        return jdbc.query(sql, (rs, rowNum) -> new AppointmentView(
                rs.getInt("appointment_id"), rs.getString("patient_name"), rs.getString("patient_phone"),
                rs.getString("patient_email"), rs.getInt("doctor_id"), rs.getString("doctor_name"),
                rs.getString("specialization"), rs.getString("appointment_date"), rs.getString("appointment_time"),
                rs.getString("status"), rs.getString("reason")
        ));
    }

    public void updateAppointmentStatus(int appointmentId, String status) {
        jdbc.update("UPDATE appointments SET status = ? WHERE appointment_id = ?", status, appointmentId);
    }
}
