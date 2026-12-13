package com.project.back_end.services;

import com.project.back_end.DTO.AppointmentDTO;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.PatientRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Patient accounts and the appointments they can see. Past is status 1, future is status 0. */
@Service
public class PatientService {

    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final TokenService tokenService;

    public PatientService(PatientRepository patientRepository,
                          AppointmentRepository appointmentRepository,
                          TokenService tokenService) {
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.tokenService = tokenService;
    }

    /** Returns 1 if saved, 0 on an error. */
    public int createPatient(Patient patient) {
        try {
            patientRepository.save(patient);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    /** All appointments of patient {id}; the token must belong to that patient. */
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getPatientAppointment(Long id, String token) {
        Patient patient = patientFromToken(token);
        if (patient == null || !patient.getId().equals(id)) {
            return error(HttpStatus.UNAUTHORIZED, "Unauthorized");
        }
        return appointments(appointmentRepository.findByPatientIdOrderByAppointmentTimeAsc(id));
    }

    /** All appointments of a patient, for a logged-in doctor (the caller has checked the doctor token). */
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getAppointmentsForDoctor(Long patientId) {
        return appointments(appointmentRepository.findByPatientIdOrderByAppointmentTimeAsc(patientId));
    }

    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> filterByCondition(String condition, Long id) {
        Integer status = statusOf(condition);
        if (status == null) {
            return error(HttpStatus.BAD_REQUEST, "Condition must be 'past' or 'future'");
        }
        return appointments(appointmentRepository.findByPatientIdAndStatusOrderByAppointmentTimeAsc(id, status));
    }

    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> filterByDoctor(String name, Long patientId) {
        return appointments(appointmentRepository
                .findByPatientIdAndDoctorNameContainingIgnoreCaseOrderByAppointmentTimeAsc(patientId, name));
    }

    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> filterByDoctorAndCondition(String condition, String name, long patientId) {
        Integer status = statusOf(condition);
        if (status == null) {
            return error(HttpStatus.BAD_REQUEST, "Condition must be 'past' or 'future'");
        }
        return appointments(appointmentRepository
                .findByPatientIdAndDoctorNameContainingIgnoreCaseAndStatusOrderByAppointmentTimeAsc(patientId, name, status));
    }

    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getPatientDetails(String token) {
        Patient patient = patientFromToken(token);
        if (patient == null) {
            return error(HttpStatus.UNAUTHORIZED, "Unauthorized");
        }
        Map<String, Object> body = new HashMap<>();
        body.put("patient", patient);
        return new ResponseEntity<>(body, HttpStatus.OK);
    }

    /** The patient a valid token belongs to, or null. */
    public Patient patientFromToken(String token) {
        try {
            return patientRepository.findByEmail(tokenService.extractIdentifier(token));
        } catch (Exception e) {
            return null;
        }
    }

    private static Integer statusOf(String condition) {
        if ("past".equalsIgnoreCase(condition)) {
            return 1;
        }
        if ("future".equalsIgnoreCase(condition)) {
            return 0;
        }
        return null;
    }

    private static ResponseEntity<Map<String, Object>> appointments(List<Appointment> list) {
        Map<String, Object> body = new HashMap<>();
        body.put("appointments", list.stream().map(AppointmentDTO::from).toList());
        return new ResponseEntity<>(body, HttpStatus.OK);
    }

    private static ResponseEntity<Map<String, Object>> error(HttpStatus status, String message) {
        Map<String, Object> body = new HashMap<>();
        body.put("message", message);
        return new ResponseEntity<>(body, status);
    }
}
