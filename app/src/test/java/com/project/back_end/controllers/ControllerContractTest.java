package com.project.back_end.controllers;

import com.project.back_end.models.Doctor;
import com.project.back_end.services.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Standalone MockMvc: the paths and body shapes here are the ones the JavaScript frontend uses.
class ControllerContractTest {

    Service service = mock(Service.class);
    DoctorService doctorService = mock(DoctorService.class);
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        DoctorController doctors = new DoctorController(doctorService, service);
        mvc = MockMvcBuilders.standaloneSetup(doctors, new ValidationFailed())
                .addPlaceholderValue("api.path", "/").build();
        when(service.validateToken("good", "admin")).thenReturn(ResponseEntity.ok(new HashMap<>()));
        when(service.validateToken("bad", "admin")).thenReturn(
                new ResponseEntity<>(Map.of("message", "Invalid or expired token"), HttpStatus.UNAUTHORIZED));
    }

    private static final String DOCTOR_JSON = """
            {"name":"Dr. Heart","specialty":"Cardiologist","email":"h@x.com",
             "password":"secret1","phone":"1234567890","availableTimes":["09:00-10:00"]}""";

    @Test
    void listDoctorsHidesPassword() throws Exception {
        Doctor d = new Doctor();
        d.setName("Dr. Heart");
        d.setPassword("secret1");
        when(doctorService.getDoctors()).thenReturn(List.of(d));
        mvc.perform(get("/doctor")).andExpect(status().isOk())
                .andExpect(jsonPath("$.doctors[0].name").value("Dr. Heart"))
                .andExpect(jsonPath("$.doctors[0].password").doesNotExist());
    }

    @Test
    void saveDoctorNeedsAdminToken() throws Exception {
        mvc.perform(post("/doctor/bad").contentType(MediaType.APPLICATION_JSON).content(DOCTOR_JSON))
                .andExpect(status().isUnauthorized());
        verify(doctorService, never()).saveDoctor(any());

        when(doctorService.saveDoctor(any())).thenReturn(1);
        mvc.perform(post("/doctor/good").contentType(MediaType.APPLICATION_JSON).content(DOCTOR_JSON))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.message").value("Doctor added to db"));

        when(doctorService.saveDoctor(any())).thenReturn(-1);
        mvc.perform(post("/doctor/good").contentType(MediaType.APPLICATION_JSON).content(DOCTOR_JSON))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidDoctorGetsValidationMessage() throws Exception {
        mvc.perform(post("/doctor/good").contentType(MediaType.APPLICATION_JSON)
                        .content(DOCTOR_JSON.replace("1234567890", "123")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Phone number must be 10 digits"));
    }

    @Test
    void deleteDoctorMapsResults() throws Exception {
        when(doctorService.deleteDoctor(3L)).thenReturn(1);
        when(doctorService.deleteDoctor(4L)).thenReturn(-1);
        mvc.perform(delete("/doctor/3/good")).andExpect(status().isOk());
        mvc.perform(delete("/doctor/4/good")).andExpect(status().isNotFound());
    }

    @Test
    void filterPassesNullPlaceholders() throws Exception {
        Map<String, Object> result = new HashMap<>();
        result.put("doctors", List.of());
        when(service.filterDoctor("null", "Cardiologist", "09:00-10:00")).thenReturn(result);
        mvc.perform(get("/doctor/filter/null/09:00-10:00/Cardiologist"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.doctors").isArray());
        verify(service).filterDoctor("null", "Cardiologist", "09:00-10:00");
    }
}
