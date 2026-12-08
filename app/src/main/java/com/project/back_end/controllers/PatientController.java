package com.project.back_end.controllers;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Patient;
import com.project.back_end.services.PatientService;
import com.project.back_end.services.Service;

/**
 * Patient endpoints: sign-up, login, the patient's own profile and the
 * views of their appointments.
 */
@RestController
@RequestMapping("/patient")
public class PatientController {

    private final PatientService patientService;
    private final Service service;

    @Autowired
    public PatientController(PatientService patientService, Service service) {
        this.patientService = patientService;
        this.service = service;
    }

    /** The profile of the patient the token belongs to. */
    @GetMapping("/{token}")
    public ResponseEntity<Map<String, Object>> getPatient(@PathVariable String token) {
        ResponseEntity<Map<String, String>> validation = service.validateToken(token, "patient");

        if (!validation.getBody().isEmpty()) {
            return ResponseEntity.status(validation.getStatusCode()).body(new HashMap<>(validation.getBody()));
        }
        return patientService.getPatientDetails(token);
    }

    /** Registers a new patient, provided the email and phone are not already in use. */
    @PostMapping
    public ResponseEntity<Map<String, String>> createPatient(@RequestBody Patient patient) {
        Map<String, String> response = new HashMap<>();

        if (!service.validatePatient(patient)) {
            response.put("message", "Patient with email id or phone no already exist");
            return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
        }

        if (patientService.createPatient(patient) == 1) {
            response.put("message", "Signup successful");
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        }

        response.put("message", "Internal server error");
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    /** Patient login, returns a token on success. */
    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> patientLogin(@RequestBody Login login) {
        return service.validatePatientLogin(login);
    }

    /**
     * A patient's appointments.
     *
     * @param user the role making the request, as sent by the dashboards
     */
    @GetMapping("/{id}/{user}/{token}")
    public ResponseEntity<Map<String, Object>> getPatientAppointments(@PathVariable Long id,
                                                                      @PathVariable String user,
                                                                      @PathVariable String token) {
        ResponseEntity<Map<String, String>> validation = service.validateToken(token, user);

        if (!validation.getBody().isEmpty()) {
            return ResponseEntity.status(validation.getStatusCode()).body(new HashMap<>(validation.getBody()));
        }
        return patientService.getPatientAppointment(id, token);
    }

    /** Filters the patient's appointments by condition and doctor name. */
    @GetMapping("/filter/{condition}/{name}/{token}")
    public ResponseEntity<Map<String, Object>> filterPatientAppointments(@PathVariable String condition,
                                                                         @PathVariable String name,
                                                                         @PathVariable String token) {
        ResponseEntity<Map<String, String>> validation = service.validateToken(token, "patient");

        if (!validation.getBody().isEmpty()) {
            return ResponseEntity.status(validation.getStatusCode()).body(new HashMap<>(validation.getBody()));
        }
        return service.filterPatient(condition, name, token);
    }
}
