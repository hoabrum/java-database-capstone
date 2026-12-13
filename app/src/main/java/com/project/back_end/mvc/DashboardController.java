package com.project.back_end.mvc;

import com.project.back_end.services.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

/**
 * Gatekeeper for the Thymeleaf dashboards: a view is returned only when the
 * token in the URL is valid for the matching role.
 */
@Controller
public class DashboardController {

    @Autowired
    private Service service;

    @GetMapping("/adminDashboard/{token}")
    public String adminDashboard(@PathVariable String token) {
        return isValid(token, "admin") ? "admin/adminDashboard" : "redirect:/";
    }

    @GetMapping("/doctorDashboard/{token}")
    public String doctorDashboard(@PathVariable String token) {
        return isValid(token, "doctor") ? "doctor/doctorDashboard" : "redirect:/";
    }

    // validateToken returns an empty map when the token is valid, otherwise an error message.
    private boolean isValid(String token, String user) {
        Map<String, String> errors = service.validateToken(token, user).getBody();
        return errors == null || errors.isEmpty();
    }
}
