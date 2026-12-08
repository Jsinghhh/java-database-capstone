package com.project.back_end.controllers;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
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
        Map<String, String> validation = service.validateToken(token, "admin");

        if (validation.isEmpty()) {
            return "admin/adminDashboard";
        }
        return "redirect:http://localhost:8080";
    }

    @GetMapping("/doctorDashboard/{token}")
    public String doctorDashboard(@PathVariable String token) {
        Map<String, String> validation = service.validateToken(token, "doctor");

        if (validation.isEmpty()) {
            return "doctor/doctorDashboard";
        }
        return "redirect:http://localhost:8080";
    }
}
