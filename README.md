# Hospital Appointment System - Spring Boot REST Backend

This replaces the old Core Java `com.sun.net.httpserver` backend (`src/Main.java` etc.)
with a Spring Boot REST API, so an Android app (or any client) can talk to it over HTTP/JSON.

**Your MySQL database is untouched** - same `hospital_appointment_system` DB, same
tables/columns. This backend only adds a `is_active`, `username`, `password`, etc.
columns automatically at first run if missing, exactly like the old `DBConnection.ensureDoctorStatusColumn()` did (see `application.properties` - actually this version assumes those columns already exist from your old runs; if you're pointing this at a fresh DB, run the ALTER statements from your old `database.sql` first, or ask me and I'll add the auto-check back in).

## 1. Requirements

- JDK 17+ (`java -version` to check)
- Maven (`mvn -version` to check) - or use Android Studio / IntelliJ's bundled Maven
- Your existing MySQL server running with the `hospital_appointment_system` database

## 2. Run it locally

```bash
cd hospital-backend

# Set your DB password as an environment variable (don't hardcode it in files you commit)
export DB_PASSWORD=your_mysql_password_here

mvn spring-boot:run
```

**Expected output:** near the end you should see something like:
```
Tomcat started on port 3000 (http) ...
Started HospitalBackendApplication in X.XXX seconds
```

That means it's running at `http://localhost:3000` - same port as your old server.

## 3. Test the APIs

With the server running, open a new terminal and try:

```bash
# Doctors available on a date (use a date you've already added a schedule for)
curl "http://localhost:3000/api/doctors?date=2026-09-10"

# Admin login (use your existing admin username/password from the `admin` table)
curl -X POST http://localhost:3000/api/admin/login \
  -H "Content-Type: application/json" \
  -d '{"username":"youradminuser","password":"youradminpass"}'

# Use the token from above to list all doctors as admin
curl http://localhost:3000/api/admin/doctors \
  -H "Authorization: Bearer PASTE_TOKEN_HERE"
```

**Expected output** for the admin login call:
```json
{"success":true,"message":"OK","data":{"token":"eyJhbGciOi...","id":1,"role":"ADMIN"}}
```

If you get `{"success":false,"message":"Invalid admin credentials"}` - double check the
username/password match a row in your `admin` table exactly (case-sensitive).

## 4. Password security

Admin and doctor passwords are now hashed with **BCrypt**. Your existing `database.sql`
seed passwords (`admin123`, `arun123`, etc.) are plain text — the first time you run
this app, `PasswordMigrationRunner` automatically hashes every plain-text password it
finds in `admin` and `doctors` **in place**, using the same value (so `admin`/`admin123`
still logs in — it's just stored as a BCrypt hash now). You'll see log lines like:
```
[password-migration] hashed plain-text password for admin id=1
[password-migration] hashed plain-text password for doctors id=1
...
```
This only happens once — on every later startup it finds nothing left to hash and does
nothing. New doctors added via `POST /api/admin/doctors` are hashed on creation automatically.

## 5. What's NOT built yet (next steps)

- Android Studio project (Java + XML + Retrofit) - Step 9 onward
- Production deployment (cloud MySQL, HTTPS, public server) - Step 16
- Play Store packaging (AAB, signing) - Step 17

## Endpoint reference

| Method | Path | Auth | Notes |
|---|---|---|---|
| GET | /api/doctors?date= | none | doctors available on a date |
| GET | /api/doctors/{id}/slots?date= | none | free time slots |
| POST | /api/appointments | none | book (body: doctorId, appointmentDate, appointmentTime, patientName, patientPhone, patientEmail, reason) |
| GET | /api/appointments?phone= | none | patient's own appointments by phone |
| POST | /api/admin/login | none | body: username, password |
| GET | /api/admin/doctors | ADMIN | |
| POST | /api/admin/doctors | ADMIN | add doctor |
| DELETE | /api/admin/doctors/{id} | ADMIN | |
| PATCH | /api/admin/doctors/{id}/status | ADMIN | body: {"isActive": true/false} |
| POST | /api/admin/schedules | ADMIN | body includes doctorId |
| GET | /api/admin/appointments | ADMIN | all appointments |
| PUT | /api/admin/appointments/{id}/status | ADMIN | body: {"status": "Confirmed"} |
| POST | /api/doctor/login | none | body: username (or email), password |
| POST | /api/doctor/schedule | DOCTOR | for the logged-in doctor |
| GET | /api/doctor/appointments | DOCTOR | for the logged-in doctor |
| PUT | /api/doctor/appointments/{id}/status | DOCTOR | |
| DELETE | /api/doctor/appointments/{id} | DOCTOR | |
