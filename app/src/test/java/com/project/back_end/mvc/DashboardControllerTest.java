package com.project.back_end.mvc;

import com.project.back_end.services.Service;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Standalone setup: the application class' @ComponentScan would pull database beans into a web slice test.
class DashboardControllerTest {

    private final Service service = Mockito.mock(Service.class);
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        DashboardController controller = new DashboardController();
        ReflectionTestUtils.setField(controller, "service", service);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    private void tokenIs(String token, String role, boolean valid) {
        ResponseEntity<Map<String, String>> response = valid
                ? ResponseEntity.ok(Map.of())
                : ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid or expired token"));
        when(service.validateToken(token, role)).thenReturn(response);
    }

    @Test
    void validAdminTokenRendersAdminDashboard() throws Exception {
        tokenIs("good", "admin", true);
        mockMvc.perform(get("/adminDashboard/good"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/adminDashboard"));
    }

    @Test
    void invalidAdminTokenRedirectsToLogin() throws Exception {
        tokenIs("bad", "admin", false);
        mockMvc.perform(get("/adminDashboard/bad"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void validDoctorTokenRendersDoctorDashboard() throws Exception {
        tokenIs("good", "doctor", true);
        mockMvc.perform(get("/doctorDashboard/good"))
                .andExpect(status().isOk())
                .andExpect(view().name("doctor/doctorDashboard"));
    }

    @Test
    void invalidDoctorTokenRedirectsToLogin() throws Exception {
        tokenIs("bad", "doctor", false);
        mockMvc.perform(get("/doctorDashboard/bad"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }
}
