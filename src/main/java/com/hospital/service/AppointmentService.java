package com.hospital.service;

import com.hospital.dto.AppointmentDtos.AppointmentView;
import com.hospital.dto.AppointmentDtos.BookAppointmentRequest;
import com.hospital.dto.AppointmentDtos.DoctorSummary;
import com.hospital.exception.ApiException;
import com.hospital.util.SlotUtil;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Direct port of AppointmentHandler.java's SQL logic into REST-friendly methods.
 * No login here - same as before, patients are identified by phone number only.
 */
@Service
public class AppointmentService {

    private final JdbcTemplate jdbc;

    public AppointmentService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Same query as showNewAppointmentPage() in AppointmentHandler. */
    public List<DoctorSummary> doctorsAvailableOn(String date) {
        String sql = "SELECT DISTINCT d.doctor_id, d.name, d.specialization FROM doctor_schedules s "
                + "JOIN doctors d ON d.doctor_id = s.doctor_id "
                + "WHERE s.available_date = ? AND s.is_active = TRUE AND d.is_active = TRUE ORDER BY d.name";
        return jdbc.query(sql, (rs, rowNum) -> new DoctorSummary(
                rs.getInt("doctor_id"), rs.getString("name"), rs.getString("specialization")
        ), date);
    }

    /** Same query + slot-generation logic as showSlots() in AppointmentHandler. */
    public List<String> availableSlots(int doctorId, String date) {
        Set<String> booked = new HashSet<>(jdbc.query(
                "SELECT appointment_time FROM appointments WHERE doctor_id = ? AND appointment_date = ? AND status != 'Cancelled'",
                (rs, rowNum) -> rs.getString("appointment_time"), doctorId, date));

        List<String> available = new java.util.ArrayList<>();
        jdbc.query(
                "SELECT start_time, end_time, slot_duration, lunch_start, lunch_end FROM doctor_schedules s "
                        + "JOIN doctors d ON d.doctor_id = s.doctor_id "
                        + "WHERE s.doctor_id = ? AND s.available_date = ? AND s.is_active = TRUE AND d.is_active = TRUE",
                rs -> {
                    for (String slot : SlotUtil.generateSlots(rs.getString("start_time"), rs.getString("end_time"), rs.getInt("slot_duration"))) {
                        boolean lunch = SlotUtil.isLunchBreak(slot, rs.getString("lunch_start"), rs.getString("lunch_end"));
                        if (!lunch && !booked.contains(slot) && !booked.contains(slot + ":00")) {
                            available.add(slot);
                        }
                    }
                }, doctorId, date);
        return available;
    }

    /**
     * Same INSERT as bookAppointment() in AppointmentHandler, but the lunch-break
     * check now looks up the DOCTOR'S ACTUAL SCHEDULE ROW for that date instead of
     * a hardcoded 12:30-13:30 - different doctors/dates can have different lunch
     * windows (see doctor_schedules.lunch_start/lunch_end), and the old hardcoded
     * check silently ignored that. Also now checks the time falls within that
     * day's start_time/end_time, which wasn't validated server-side before.
     */
    public void book(BookAppointmentRequest req) {
        int doctorId = Integer.parseInt(req.doctorId());
        List<java.util.Map<String, Object>> schedules = jdbc.queryForList(
                "SELECT start_time, end_time, lunch_start, lunch_end FROM doctor_schedules s "
                        + "JOIN doctors d ON d.doctor_id = s.doctor_id "
                        + "WHERE s.doctor_id = ? AND s.available_date = ? AND s.is_active = TRUE AND d.is_active = TRUE",
                doctorId, req.appointmentDate());

        if (schedules.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This doctor has no schedule for the selected date.");
        }

        String time = req.appointmentTime();
        java.time.LocalTime slotTime = java.time.LocalTime.parse(time.length() == 5 ? time : time.substring(0, 5));
        boolean fitsSomeWindow = false;
        for (java.util.Map<String, Object> row : schedules) {
            java.time.LocalTime start = toLocalTime(row.get("start_time"));
            java.time.LocalTime end = toLocalTime(row.get("end_time"));
            boolean inRange = !slotTime.isBefore(start) && slotTime.isBefore(end);
            boolean onLunch = SlotUtil.isLunchBreak(time, row.get("lunch_start").toString(), row.get("lunch_end").toString());
            if (inRange && !onLunch) {
                fitsSomeWindow = true;
                break;
            }
        }
        if (!fitsSomeWindow) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Please choose a time within the doctor's working hours and outside the lunch break.");
        }

        String sql = "INSERT INTO appointments (patient_name, patient_email, patient_phone, doctor_id, appointment_date, appointment_time, reason) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        jdbc.update(sql,
                req.patientName(), req.patientEmail(), req.patientPhone(),
                doctorId, req.appointmentDate(), req.appointmentTime(),
                req.reason() == null ? "" : req.reason());
        // If the slot is already taken, the DB's UNIQUE(doctor_id, appointment_date, appointment_time)
        // constraint throws DuplicateKeyException - caught centrally by GlobalExceptionHandler -> HTTP 409.
    }

    private java.time.LocalTime toLocalTime(Object sqlTime) {
        // JdbcTemplate hands back java.sql.Time for TIME columns; its toString() is "HH:mm:ss".
        return java.time.LocalTime.parse(sqlTime.toString());
    }

    /** Same query as myAppointments() in AppointmentHandler. */
    public List<AppointmentView> findByPhone(String phone) {
        String sql = "SELECT a.*, d.name AS doctor_name, d.specialization FROM appointments a "
                + "JOIN doctors d ON d.doctor_id = a.doctor_id WHERE a.patient_phone = ? "
                + "ORDER BY a.appointment_date, a.appointment_time";
        return jdbc.query(sql, (rs, rowNum) -> new AppointmentView(
                rs.getInt("appointment_id"), rs.getString("patient_name"), rs.getString("patient_phone"),
                rs.getString("patient_email"), rs.getInt("doctor_id"), rs.getString("doctor_name"),
                rs.getString("specialization"), rs.getString("appointment_date"), rs.getString("appointment_time"),
                rs.getString("status"), rs.getString("reason")
        ), phone);
    }
}
