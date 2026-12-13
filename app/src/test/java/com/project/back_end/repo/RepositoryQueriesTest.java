package com.project.back_end.repo;

import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.models.Patient;
import com.project.testconfig.JpaOnlyTestConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Runs the derived queries against in-memory H2, using a JPA-only configuration.
@DataJpaTest(properties = "spring.jpa.open-in-view=false")
@ContextConfiguration(classes = JpaOnlyTestConfig.class)
class RepositoryQueriesTest {

    @Autowired DoctorRepository doctors;
    @Autowired PatientRepository patients;
    @Autowired AppointmentRepository appointments;

    Doctor cardio;
    Patient ann;

    @BeforeEach
    void setUp() {
        cardio = doctor("Dr. Heart", "Cardiologist", "heart@x.com", List.of("09:00-10:00", "14:00-15:00"));
        doctor("Dr. Skin", "Dermatologist", "skin@x.com", List.of("10:00-11:00"));
        ann = new Patient();
        ann.setName("Ann Lee");
        ann.setEmail("ann@x.com");
        ann.setPassword("secret1");
        ann.setPhone("1234567890");
        ann.setAddress("1 Main St");
        ann = patients.save(ann);
    }

    private Doctor doctor(String name, String specialty, String email, List<String> times) {
        Doctor d = new Doctor();
        d.setName(name);
        d.setSpecialty(specialty);
        d.setEmail(email);
        d.setPassword("secret1");
        d.setPhone("1112223333");
        d.setAvailableTimes(times);
        return doctors.save(d);
    }

    private Appointment book(LocalDateTime time, int status) {
        Appointment a = new Appointment();
        a.setDoctor(cardio);
        a.setPatient(ann);
        a.setAppointmentTime(time);
        a.setStatus(status);
        return appointments.save(a);
    }

    @Test
    void doctorSearchIsCaseInsensitiveAndPartial() {
        assertEquals(1, doctors.findByNameContainingIgnoreCase("hEaR").size());
        assertEquals(1, doctors.findBySpecialtyIgnoreCase("cardiologist").size());
        assertEquals(0, doctors.findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase("heart", "Dermatologist").size());
        assertNotNull(doctors.findByEmail("skin@x.com"));
    }

    @Test
    void patientLookupByEmailOrPhone() {
        assertNotNull(patients.findByEmailOrPhone("nobody@x.com", "1234567890"));
        assertNull(patients.findByEmailOrPhone("nobody@x.com", "0000000000"));
    }

    @Test
    void appointmentQueries() {
        LocalDate day = LocalDate.now().plusDays(3);
        book(day.atTime(9, 0), 0);
        book(day.plusDays(1).atTime(9, 0), 1);

        var start = day.atStartOfDay();
        var end = day.plusDays(1).atStartOfDay().minusNanos(1);
        assertEquals(1, appointments.findByDoctorIdAndAppointmentTimeBetween(cardio.getId(), start, end).size());
        assertEquals(1, appointments.findByDoctorIdAndPatientNameContainingIgnoreCaseAndAppointmentTimeBetween(
                cardio.getId(), "ann", start, end).size());
        assertEquals(2, appointments.findByPatientIdOrderByAppointmentTimeAsc(ann.getId()).size());
        assertEquals(1, appointments.findByPatientIdAndStatusOrderByAppointmentTimeAsc(ann.getId(), 1).size());
        assertEquals(2, appointments.findByPatientIdAndDoctorNameContainingIgnoreCaseOrderByAppointmentTimeAsc(
                ann.getId(), "heart").size());
        assertEquals(1, appointments.findByPatientIdAndDoctorNameContainingIgnoreCaseAndStatusOrderByAppointmentTimeAsc(
                ann.getId(), "heart", 0).size());
    }

    @Test
    void deletingADoctorsAppointments() {
        book(LocalDate.now().plusDays(3).atTime(9, 0), 0);
        appointments.deleteAllByDoctorId(cardio.getId());
        assertEquals(0, appointments.count());
    }
}
