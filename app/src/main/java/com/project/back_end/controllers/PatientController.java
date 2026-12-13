package com.project.back_end.controllers;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Patient;
import com.project.back_end.services.PatientService;
import com.project.back_end.services.Service;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/patient")
public class PatientController {

    private final PatientService patientService;
    private final Service service;

    public PatientController(PatientService patientService, Service service) {
        this.patientService = patientService;
        this.service = service;
    }

    @GetMapping("/{token}")
    public ResponseEntity<Map<String, Object>> getPatient(@PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "patient");
        if (!check.getBody().isEmpty()) {
            return new ResponseEntity<>(new HashMap<>(check.getBody()), check.getStatusCode());
        }
        return patientService.getPatientDetails(token);
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> createPatient(@RequestBody @Valid Patient patient) {
        if (!service.validatePatient(patient)) {
            return message(HttpStatus.CONFLICT, "Patient with email id or phone no already exist");
        }
        if (patientService.createPatient(patient) == 1) {
            return message(HttpStatus.CREATED, "Signup successful");
        }
        return message(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error");
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody Login login) {
        return service.validatePatientLogin(login);
    }

    /** A patient reads their own appointments; a doctor may read a patient's. */
    @GetMapping("/{id}/{user}/{token}")
    public ResponseEntity<Map<String, Object>> getPatientAppointment(@PathVariable Long id,
                                                                     @PathVariable String user,
                                                                     @PathVariable String token) {
        if (!user.equals("patient") && !user.equals("doctor")) {
            return error(HttpStatus.BAD_REQUEST, "Unknown user type");
        }
        ResponseEntity<Map<String, String>> check = service.validateToken(token, user);
        if (!check.getBody().isEmpty()) {
            return new ResponseEntity<>(new HashMap<>(check.getBody()), check.getStatusCode());
        }
        return user.equals("patient")
                ? patientService.getPatientAppointment(id, token)
                : patientService.getAppointmentsForDoctor(id);
    }

    @GetMapping("/filter/{condition}/{name}/{token}")
    public ResponseEntity<Map<String, Object>> filterPatientAppointment(@PathVariable String condition,
                                                                        @PathVariable String name,
                                                                        @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "patient");
        if (!check.getBody().isEmpty()) {
            return new ResponseEntity<>(new HashMap<>(check.getBody()), check.getStatusCode());
        }
        return service.filterPatient(condition, name, token);
    }

    private static ResponseEntity<Map<String, String>> message(HttpStatus status, String text) {
        Map<String, String> body = new HashMap<>();
        body.put("message", text);
        return new ResponseEntity<>(body, status);
    }

    private static ResponseEntity<Map<String, Object>> error(HttpStatus status, String text) {
        Map<String, Object> body = new HashMap<>();
        body.put("message", text);
        return new ResponseEntity<>(body, status);
    }
}
