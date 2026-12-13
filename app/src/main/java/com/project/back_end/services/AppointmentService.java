package com.project.back_end.services;

import com.project.back_end.DTO.AppointmentDTO;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Booking, changing, cancelling and listing appointments. */
@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final DoctorService doctorService;
    private final TokenService tokenService;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              PatientRepository patientRepository,
                              DoctorRepository doctorRepository,
                              DoctorService doctorService,
                              TokenService tokenService) {
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.doctorService = doctorService;
        this.tokenService = tokenService;
    }

    /** Returns 1 if booked, 0 if the doctor or patient does not exist or saving failed. */
    public int bookAppointment(Appointment appointment) {
        try {
            Doctor doctor = lookupDoctor(appointment);
            Patient patient = lookupPatient(appointment);
            if (doctor == null || patient == null) {
                return 0;
            }
            appointment.setId(null);
            appointment.setDoctor(doctor);
            appointment.setPatient(patient);
            appointmentRepository.save(appointment);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    /** Moves an appointment to a new time. Only the patient who booked it may do this. */
    @Transactional
    public ResponseEntity<Map<String, String>> updateAppointment(Appointment appointment, String token) {
        if (appointment.getId() == null) {
            return message(HttpStatus.BAD_REQUEST, "Appointment id is required");
        }
        Appointment existing = appointmentRepository.findById(appointment.getId()).orElse(null);
        if (existing == null) {
            return message(HttpStatus.NOT_FOUND, "Appointment not found");
        }
        if (!ownedBy(existing, token)) {
            return message(HttpStatus.UNAUTHORIZED, "Unauthorized");
        }
        if (appointment.getAppointmentTime() == null) {
            return message(HttpStatus.BAD_REQUEST, "Appointment time is required");
        }
        Doctor doctor = existing.getDoctor();
        LocalDate date = appointment.getAppointmentTime().toLocalDate();
        String start = appointment.getAppointmentTime().toLocalTime().toString();
        boolean sameSlot = existing.getAppointmentTime().equals(appointment.getAppointmentTime());
        boolean free = doctorService.getDoctorAvailability(doctor.getId(), date).stream()
                .anyMatch(s -> s.trim().startsWith(start));
        if (!sameSlot && !free) {
            return message(HttpStatus.CONFLICT, "Time slot is not available");
        }
        existing.setAppointmentTime(appointment.getAppointmentTime());
        appointmentRepository.save(existing);
        return message(HttpStatus.OK, "Appointment updated");
    }

    /** Cancels (deletes) an appointment. Only the patient who booked it may do this. */
    public ResponseEntity<Map<String, String>> cancelAppointment(long id, String token) {
        Appointment existing = appointmentRepository.findById(id).orElse(null);
        if (existing == null) {
            return message(HttpStatus.NOT_FOUND, "Appointment not found");
        }
        if (!ownedBy(existing, token)) {
            return message(HttpStatus.UNAUTHORIZED, "Unauthorized");
        }
        appointmentRepository.delete(existing);
        return message(HttpStatus.OK, "Appointment cancelled");
    }

    /** The logged-in doctor's appointments on a date, optionally narrowed by patient name. */
    @Transactional(readOnly = true)
    public Map<String, Object> getAppointment(String pname, LocalDate date, String token) {
        Map<String, Object> body = new HashMap<>();
        Doctor doctor = doctorRepository.findByEmail(tokenService.extractIdentifier(token));
        if (doctor == null) {
            body.put("message", "Unauthorized");
            return body;
        }
        var start = date.atStartOfDay();
        var end = date.plusDays(1).atStartOfDay().minusNanos(1);
        List<Appointment> found = (pname == null || pname.isBlank() || pname.equals("null"))
                ? appointmentRepository.findByDoctorIdAndAppointmentTimeBetween(doctor.getId(), start, end)
                : appointmentRepository.findByDoctorIdAndPatientNameContainingIgnoreCaseAndAppointmentTimeBetween(
                        doctor.getId(), pname, start, end);
        body.put("appointments", found.stream().map(AppointmentDTO::from).toList());
        return body;
    }

    private Doctor lookupDoctor(Appointment a) {
        return a.getDoctor() == null || a.getDoctor().getId() == null ? null
                : doctorRepository.findById(a.getDoctor().getId()).orElse(null);
    }

    private Patient lookupPatient(Appointment a) {
        return a.getPatient() == null || a.getPatient().getId() == null ? null
                : patientRepository.findById(a.getPatient().getId()).orElse(null);
    }

    private boolean ownedBy(Appointment appointment, String token) {
        try {
            return appointment.getPatient().getEmail().equals(tokenService.extractIdentifier(token));
        } catch (Exception e) {
            return false;
        }
    }

    private static ResponseEntity<Map<String, String>> message(HttpStatus status, String text) {
        Map<String, String> body = new HashMap<>();
        body.put("message", text);
        return new ResponseEntity<>(body, status);
    }
}
