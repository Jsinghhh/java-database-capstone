package com.project.back_end.controllers;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.project.back_end.services.Service;

/**
 * Serves the Thymeleaf dashboard views after validating the caller's token.
 * Acts as a gatekeeper: a valid token renders the role's dashboard, an
 * invalid one sends the user back to the login page.
 */
@Controller
public class DashboardController {

    @Autowired
    private Service service;

    @GetMapping("/adminDashboard/{token}")
    public String adminDashboard(@PathVariable String token) {
        if (isValid(service.validateToken(token, "admin"))) {
            return "admin/adminDashboard";
        }
        return "redirect:/";
    }

    @GetMapping("/doctorDashboard/{token}")
    public String doctorDashboard(@PathVariable String token) {
        if (isValid(service.validateToken(token, "doctor"))) {
            return "doctor/doctorDashboard";
        }
        return "redirect:/";
    }

    /** An empty body means the token passed every check. */
    private boolean isValid(ResponseEntity<Map<String, String>> validation) {
        return validation.getBody() != null && validation.getBody().isEmpty();
    }
}
