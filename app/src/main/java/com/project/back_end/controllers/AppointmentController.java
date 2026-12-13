package com.project.back_end.controllers;

import com.project.back_end.models.Appointment;
import com.project.back_end.services.AppointmentService;
import com.project.back_end.services.Service;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final Service service;

    public AppointmentController(AppointmentService appointmentService, Service service) {
        this.appointmentService = appointmentService;
        this.service = service;
    }

    /** A doctor's appointments on a date; patientName may be "null" for all patients. */
    @GetMapping("/{date}/{patientName}/{token}")
    public ResponseEntity<Map<String, Object>> getAppointments(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @PathVariable String patientName,
            @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "doctor");
        if (!check.getBody().isEmpty()) {
            return new ResponseEntity<>(new HashMap<>(check.getBody()), check.getStatusCode());
        }
        return ResponseEntity.ok(appointmentService.getAppointment(patientName, date, token));
    }

    @PostMapping("/{token}")
    public ResponseEntity<Map<String, String>> bookAppointment(@RequestBody @Valid Appointment appointment,
                                                               @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "patient");
        if (!check.getBody().isEmpty()) {
            return check;
        }
        int valid = service.validateAppointment(appointment);
        if (valid == -1) {
            return message(HttpStatus.BAD_REQUEST, "Invalid doctor id");
        }
        if (valid == 0) {
            return message(HttpStatus.CONFLICT, "Appointment time is not available");
        }
        if (appointmentService.bookAppointment(appointment) == 1) {
            return message(HttpStatus.CREATED, "Appointment booked successfully");
        }
        return message(HttpStatus.CONFLICT, "Failed to book appointment");
    }

    @PutMapping("/{token}")
    public ResponseEntity<Map<String, String>> updateAppointment(@RequestBody Appointment appointment,
                                                                 @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "patient");
        if (!check.getBody().isEmpty()) {
            return check;
        }
        return appointmentService.updateAppointment(appointment, token);
    }

    @DeleteMapping("/{id}/{token}")
    public ResponseEntity<Map<String, String>> cancelAppointment(@PathVariable long id, @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "patient");
        if (!check.getBody().isEmpty()) {
            return check;
        }
        return appointmentService.cancelAppointment(id, token);
    }

    private static ResponseEntity<Map<String, String>> message(HttpStatus status, String text) {
        Map<String, String> body = new HashMap<>();
        body.put("message", text);
        return new ResponseEntity<>(body, status);
    }
}
