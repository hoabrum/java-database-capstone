package com.project.back_end.services;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Admin;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AdminRepository;
import com.project.back_end.repo.PatientRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Shared logic used by several controllers. */
@org.springframework.stereotype.Service
public class Service {

    private final TokenService tokenService;
    private final AdminRepository adminRepository;
    private final PatientRepository patientRepository;
    private final DoctorService doctorService;
    private final PatientService patientService;

    public Service(TokenService tokenService,
                   AdminRepository adminRepository,
                   PatientRepository patientRepository,
                   DoctorService doctorService,
                   PatientService patientService) {
        this.tokenService = tokenService;
        this.adminRepository = adminRepository;
        this.patientRepository = patientRepository;
        this.doctorService = doctorService;
        this.patientService = patientService;
    }

    /**
     * Checks a token for the given role ("admin", "doctor" or "patient").
     * Valid: 200 with an empty body. Invalid or expired: 401 with a message.
     */
    public ResponseEntity<Map<String, String>> validateToken(String token, String user) {
        Map<String, String> body = new HashMap<>();
        if (!tokenService.validateToken(token, user)) {
            body.put("message", "Invalid or expired token");
            return new ResponseEntity<>(body, HttpStatus.UNAUTHORIZED);
        }
        return new ResponseEntity<>(body, HttpStatus.OK);
    }

    /** Checks an admin login. On success the body holds a token, otherwise a message. */
    public ResponseEntity<Map<String, String>> validateAdmin(Admin receivedAdmin) {
        Map<String, String> body = new HashMap<>();
        try {
            Admin admin = receivedAdmin.getUsername() == null ? null
                    : adminRepository.findByUsername(receivedAdmin.getUsername());
            if (admin == null || receivedAdmin.getPassword() == null
                    || !admin.getPassword().equals(receivedAdmin.getPassword())) {
                body.put("message", "Invalid username or password");
                return new ResponseEntity<>(body, HttpStatus.UNAUTHORIZED);
            }
            body.put("token", tokenService.generateToken(admin.getUsername()));
            return new ResponseEntity<>(body, HttpStatus.OK);
        } catch (Exception e) {
            body.put("message", "Internal server error");
            return new ResponseEntity<>(body, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /** Applies the doctor search filters. A null, blank or "null" value means "not set". */
    public Map<String, Object> filterDoctor(String name, String specialty, String time) {
        boolean hasName = isSet(name);
        boolean hasSpecialty = isSet(specialty);
        boolean hasTime = isSet(time);
        if (hasName && hasSpecialty && hasTime) {
            return doctorService.filterDoctorsByNameSpecilityandTime(name, specialty, time);
        } else if (hasName && hasTime) {
            return doctorService.filterDoctorByNameAndTime(name, time);
        } else if (hasName && hasSpecialty) {
            return doctorService.filterDoctorByNameAndSpecility(name, specialty);
        } else if (hasSpecialty && hasTime) {
            return doctorService.filterDoctorByTimeAndSpecility(specialty, time);
        } else if (hasName) {
            return doctorService.findDoctorByName(name);
        } else if (hasSpecialty) {
            return doctorService.filterDoctorBySpecility(specialty);
        } else if (hasTime) {
            return doctorService.filterDoctorsByTime(time);
        }
        Map<String, Object> all = new HashMap<>();
        all.put("doctors", doctorService.getDoctors());
        return all;
    }

    /** 1 if the appointment time is one of the doctor's free slots, 0 if not, -1 if the doctor does not exist. */
    public int validateAppointment(Appointment appointment) {
        if (appointment.getDoctor() == null || appointment.getDoctor().getId() == null
                || appointment.getAppointmentTime() == null) {
            return -1;
        }
        Long doctorId = appointment.getDoctor().getId();
        if (doctorService.getDoctors().stream().noneMatch(d -> d.getId().equals(doctorId))) {
            return -1;
        }
        String start = appointment.getAppointmentTime().toLocalTime().toString();
        List<String> free = doctorService.getDoctorAvailability(doctorId, appointment.getAppointmentTime().toLocalDate());
        return free.stream().anyMatch(slot -> slot.trim().startsWith(start)) ? 1 : 0;
    }

    /** True if no patient already has this email or phone number. */
    public boolean validatePatient(Patient patient) {
        return patientRepository.findByEmailOrPhone(patient.getEmail(), patient.getPhone()) == null;
    }

    /** Checks a patient's login. On success the body holds a token, otherwise a message. */
    public ResponseEntity<Map<String, String>> validatePatientLogin(Login login) {
        Map<String, String> body = new HashMap<>();
        try {
            Patient patient = login.getIdentifier() == null ? null : patientRepository.findByEmail(login.getIdentifier());
            if (patient == null || login.getPassword() == null || !patient.getPassword().equals(login.getPassword())) {
                body.put("message", "Invalid email or password");
                return new ResponseEntity<>(body, HttpStatus.UNAUTHORIZED);
            }
            body.put("token", tokenService.generateToken(patient.getEmail()));
            return new ResponseEntity<>(body, HttpStatus.OK);
        } catch (Exception e) {
            body.put("message", "Internal server error");
            return new ResponseEntity<>(body, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /** Filters the logged-in patient's appointments by condition ("past"/"future") and doctor name. */
    public ResponseEntity<Map<String, Object>> filterPatient(String condition, String name, String token) {
        Patient patient = patientService.patientFromToken(token);
        if (patient == null) {
            Map<String, Object> body = new HashMap<>();
            body.put("message", "Unauthorized");
            return new ResponseEntity<>(body, HttpStatus.UNAUTHORIZED);
        }
        boolean hasCondition = isSet(condition);
        boolean hasName = isSet(name);
        if (hasCondition && hasName) {
            return patientService.filterByDoctorAndCondition(condition, name, patient.getId());
        } else if (hasCondition) {
            return patientService.filterByCondition(condition, patient.getId());
        } else if (hasName) {
            return patientService.filterByDoctor(name, patient.getId());
        }
        return patientService.getPatientAppointment(patient.getId(), token);
    }

    private static boolean isSet(String value) {
        return value != null && !value.isBlank() && !value.equals("null");
    }
}
