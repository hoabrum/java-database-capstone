package com.project.back_end.services;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DoctorAndAppointmentServiceTest {

    DoctorRepository doctorRepo = mock(DoctorRepository.class);
    AppointmentRepository apptRepo = mock(AppointmentRepository.class);
    PatientRepository patientRepo = mock(PatientRepository.class);
    AdminRepository adminRepo = mock(AdminRepository.class);
    TokenService tokens = new TokenService(adminRepo, doctorRepo, patientRepo);
    DoctorService doctorService = new DoctorService(doctorRepo, apptRepo, tokens);
    AppointmentService appointmentService =
            new AppointmentService(apptRepo, patientRepo, doctorRepo, doctorService, tokens);
    Service service = new Service(tokens, adminRepo, patientRepo, doctorService, new PatientService(patientRepo, apptRepo, tokens));

    Doctor heart = doctor(1L, "Dr. Heart", "Cardiologist", "09:00-10:00", "14:00-15:00");
    Doctor skin = doctor(2L, "Dr. Skin", "Dermatologist", "10:00-11:00");
    Patient ann = new Patient();

    static Doctor doctor(Long id, String name, String specialty, String... times) {
        Doctor d = new Doctor();
        d.setId(id);
        d.setName(name);
        d.setSpecialty(specialty);
        d.setEmail(name.replace(" ", "").toLowerCase() + "@x.com");
        d.setPassword("secret1");
        d.setAvailableTimes(List.of(times));
        return d;
    }

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(tokens, "jwtSecret", "test-secret-test-secret-test-secret-123456");
        ann.setId(7L);
        ann.setEmail("ann@x.com");
        ann.setName("Ann Lee");
        when(doctorRepo.findAll()).thenReturn(List.of(heart, skin));
        when(doctorRepo.findById(1L)).thenReturn(Optional.of(heart));
        when(doctorRepo.findById(2L)).thenReturn(Optional.of(skin));
        when(patientRepo.findById(7L)).thenReturn(Optional.of(ann));
        when(patientRepo.findByEmail("ann@x.com")).thenReturn(ann);
    }

    private Appointment appointmentAt(LocalDateTime time) {
        Appointment a = new Appointment();
        a.setDoctor(heart);
        a.setPatient(ann);
        a.setAppointmentTime(time);
        return a;
    }

    @Test
    void availabilityHidesBookedSlots() {
        LocalDate day = LocalDate.now().plusDays(2);
        when(apptRepo.findByDoctorIdAndAppointmentTimeBetween(eq(1L), any(), any()))
                .thenReturn(List.of(appointmentAt(day.atTime(9, 0))));
        assertEquals(List.of("14:00-15:00"), doctorService.getDoctorAvailability(1L, day));
    }

    @Test
    void timeFilterAcceptsAmPmAndExactSlot() {
        assertEquals(1, ((List<?>) service.filterDoctor("null", "null", "AM").get("doctors")).size() - 1);
        assertEquals(List.of(heart), service.filterDoctor("null", "null", "14:00-15:00").get("doctors"));
        assertEquals(List.of(heart), service.filterDoctor("null", "null", "PM").get("doctors"));
        assertEquals(List.of(heart, skin), service.filterDoctor("null", "null", "null").get("doctors"));
    }

    @Test
    void doctorLogin() {
        when(doctorRepo.findByEmail(heart.getEmail())).thenReturn(heart);
        Login ok = new Login();
        ok.setIdentifier(heart.getEmail());
        ok.setPassword("secret1");
        ResponseEntity<Map<String, String>> good = doctorService.validateDoctor(ok);
        assertEquals(HttpStatus.OK, good.getStatusCode());
        assertTrue(tokens.validateToken(good.getBody().get("token"), "doctor"));
        ok.setPassword("wrong!");
        assertEquals(HttpStatus.UNAUTHORIZED, doctorService.validateDoctor(ok).getStatusCode());
    }

    @Test
    void validateAppointmentChecksDoctorAndSlot() {
        LocalDate day = LocalDate.now().plusDays(2);
        when(apptRepo.findByDoctorIdAndAppointmentTimeBetween(any(), any(), any())).thenReturn(List.of());
        assertEquals(1, service.validateAppointment(appointmentAt(day.atTime(9, 0))));
        assertEquals(0, service.validateAppointment(appointmentAt(day.atTime(11, 0))));
        Appointment ghost = appointmentAt(day.atTime(9, 0));
        Doctor missing = new Doctor();
        missing.setId(99L);
        ghost.setDoctor(missing);
        assertEquals(-1, service.validateAppointment(ghost));
    }

    @Test
    void bookingAndCancelling() {
        Appointment a = appointmentAt(LocalDate.now().plusDays(2).atTime(9, 0));
        assertEquals(1, appointmentService.bookAppointment(a));
        verify(apptRepo).save(a);

        a.setId(5L);
        when(apptRepo.findById(5L)).thenReturn(Optional.of(a));
        String mine = tokens.generateToken("ann@x.com");
        String other = tokens.generateToken("bob@x.com");
        assertEquals(HttpStatus.UNAUTHORIZED, appointmentService.cancelAppointment(5L, other).getStatusCode());
        assertEquals(HttpStatus.OK, appointmentService.cancelAppointment(5L, mine).getStatusCode());
        verify(apptRepo).delete(a);
        assertEquals(HttpStatus.NOT_FOUND, appointmentService.cancelAppointment(6L, mine).getStatusCode());
    }

    @Test
    void updateRejectsTakenSlot() {
        LocalDate day = LocalDate.now().plusDays(2);
        Appointment existing = appointmentAt(day.atTime(9, 0));
        existing.setId(5L);
        when(apptRepo.findById(5L)).thenReturn(Optional.of(existing));
        when(apptRepo.findByDoctorIdAndAppointmentTimeBetween(eq(1L), any(), any()))
                .thenReturn(List.of(existing));
        Appointment change = new Appointment();
        change.setId(5L);
        change.setAppointmentTime(day.atTime(14, 0));
        String mine = tokens.generateToken("ann@x.com");
        assertEquals(HttpStatus.OK, appointmentService.updateAppointment(change, mine).getStatusCode());
        assertEquals(day.atTime(14, 0), existing.getAppointmentTime());
        change.setAppointmentTime(day.atTime(11, 0));
        assertEquals(HttpStatus.CONFLICT, appointmentService.updateAppointment(change, mine).getStatusCode());
    }
}
