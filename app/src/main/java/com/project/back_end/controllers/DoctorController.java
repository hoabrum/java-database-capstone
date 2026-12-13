package com.project.back_end.controllers;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Doctor;
import com.project.back_end.services.DoctorService;
import com.project.back_end.services.Service;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("${api.path}doctor")
public class DoctorController {

    private final DoctorService doctorService;
    private final Service service;

    public DoctorController(DoctorService doctorService, Service service) {
        this.doctorService = doctorService;
        this.service = service;
    }

    /** Free slots of a doctor on a date. {user} is the role of the token holder. */
    @GetMapping("/availability/{user}/{doctorId}/{date}/{token}")
    public ResponseEntity<Map<String, Object>> getDoctorAvailability(
            @PathVariable String user,
            @PathVariable Long doctorId,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, user);
        if (!check.getBody().isEmpty()) {
            return new ResponseEntity<>(new HashMap<>(check.getBody()), check.getStatusCode());
        }
        Map<String, Object> body = new HashMap<>();
        body.put("availability", doctorService.getDoctorAvailability(doctorId, date));
        return ResponseEntity.ok(body);
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getDoctor() {
        Map<String, Object> body = new HashMap<>();
        body.put("doctors", doctorService.getDoctors());
        return ResponseEntity.ok(body);
    }

    @PostMapping("/{token}")
    public ResponseEntity<Map<String, String>> saveDoctor(@RequestBody @Valid Doctor doctor, @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "admin");
        if (!check.getBody().isEmpty()) {
            return check;
        }
        int result = doctorService.saveDoctor(doctor);
        if (result == 1) {
            return message(HttpStatus.CREATED, "Doctor added to db");
        }
        if (result == -1) {
            return message(HttpStatus.CONFLICT, "Doctor already exists");
        }
        return message(HttpStatus.INTERNAL_SERVER_ERROR, "Some internal error occurred");
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> doctorLogin(@RequestBody Login login) {
        return doctorService.validateDoctor(login);
    }

    @PutMapping("/{token}")
    public ResponseEntity<Map<String, String>> updateDoctor(@RequestBody @Valid Doctor doctor, @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "admin");
        if (!check.getBody().isEmpty()) {
            return check;
        }
        int result = doctorService.updateDoctor(doctor);
        if (result == 1) {
            return message(HttpStatus.OK, "Doctor updated");
        }
        if (result == -1) {
            return message(HttpStatus.NOT_FOUND, "Doctor not found");
        }
        return message(HttpStatus.INTERNAL_SERVER_ERROR, "Some internal error occurred");
    }

    @DeleteMapping("/{id}/{token}")
    public ResponseEntity<Map<String, String>> deleteDoctor(@PathVariable long id, @PathVariable String token) {
        ResponseEntity<Map<String, String>> check = service.validateToken(token, "admin");
        if (!check.getBody().isEmpty()) {
            return check;
        }
        int result = doctorService.deleteDoctor(id);
        if (result == 1) {
            return message(HttpStatus.OK, "Doctor deleted successfully");
        }
        if (result == -1) {
            return message(HttpStatus.NOT_FOUND, "Doctor not found with id");
        }
        return message(HttpStatus.INTERNAL_SERVER_ERROR, "Some internal error occurred");
    }

    /** Any of the three parts may be the word "null" to leave it out. */
    @GetMapping("/filter/{name}/{time}/{speciality}")
    public ResponseEntity<Map<String, Object>> filter(@PathVariable String name,
                                                      @PathVariable String time,
                                                      @PathVariable String speciality) {
        return ResponseEntity.ok(service.filterDoctor(name, speciality, time));
    }

    private static ResponseEntity<Map<String, String>> message(HttpStatus status, String text) {
        Map<String, String> body = new HashMap<>();
        body.put("message", text);
        return new ResponseEntity<>(body, status);
    }
}
