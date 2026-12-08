package com.project.back_end.controllers;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.project.back_end.models.Appointment;
import com.project.back_end.services.AppointmentService;
import com.project.back_end.services.Service;

/**
 * Appointment endpoints. Reading the day view is a doctor action, while
 * booking, rescheduling and cancelling are patient actions, so each method
 * validates the token against the role it expects before doing any work.
 */
@RestController
@RequestMapping("/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final Service service;

    @Autowired
    public AppointmentController(AppointmentService appointmentService, Service service) {
        this.appointmentService = appointmentService;
        this.service = service;
    }

    /** The logged in doctor's appointments for one date, optionally by patient name. */
    @GetMapping("/{date}/{patientName}/{token}")
    public ResponseEntity<Map<String, Object>> getAppointments(@PathVariable String date,
                                                               @PathVariable String patientName,
                                                               @PathVariable String token) {
        ResponseEntity<Map<String, String>> validation = service.validateToken(token, "doctor");

        if (!validation.getBody().isEmpty()) {
            return ResponseEntity.status(validation.getStatusCode()).body(asObjectMap(validation.getBody()));
        }

        LocalDate day;
        try {
            day = LocalDate.parse(date);
        } catch (Exception exception) {
            return ResponseEntity.badRequest().body(message("Invalid date, expected yyyy-MM-dd"));
        }

        String name = clean(patientName);
        return ResponseEntity.ok(appointmentService.getAppointment(name, day, token));
    }

    /** Books a new appointment for the patient the token belongs to. */
    @PostMapping("/{token}")
    public ResponseEntity<Map<String, String>> bookAppointment(@RequestBody Appointment appointment,
                                                               @PathVariable String token) {
        ResponseEntity<Map<String, String>> validation = service.validateToken(token, "patient");

        if (!validation.getBody().isEmpty()) {
            return validation;
        }

        int valid = service.validateAppointment(appointment);

        if (valid == -1) {
            return ResponseEntity.badRequest().body(stringMessage("Invalid doctor id"));
        }
        if (valid == 0) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(stringMessage("Appointment slot is not available"));
        }

        if (appointmentService.bookAppointment(appointment) == 1) {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(stringMessage("Appointment booked successfully"));
        }

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(stringMessage("Some internal error occurred"));
    }

    /** Reschedules an appointment the patient already holds. */
    @PutMapping("/{token}")
    public ResponseEntity<Map<String, String>> updateAppointment(@RequestBody Appointment appointment,
                                                                 @PathVariable String token) {
        ResponseEntity<Map<String, String>> validation = service.validateToken(token, "patient");

        if (!validation.getBody().isEmpty()) {
            return validation;
        }
        return appointmentService.updateAppointment(appointment);
    }

    /** Cancels one of the patient's own appointments. */
    @DeleteMapping("/{id}/{token}")
    public ResponseEntity<Map<String, String>> cancelAppointment(@PathVariable long id,
                                                                 @PathVariable String token) {
        ResponseEntity<Map<String, String>> validation = service.validateToken(token, "patient");

        if (!validation.getBody().isEmpty()) {
            return validation;
        }
        return appointmentService.cancelAppointment(id, token);
    }

    private Map<String, Object> asObjectMap(Map<String, String> source) {
        return new HashMap<>(source);
    }

    private Map<String, Object> message(String text) {
        Map<String, Object> response = new HashMap<>();
        response.put("message", text);
        return response;
    }

    private Map<String, String> stringMessage(String text) {
        Map<String, String> response = new HashMap<>();
        response.put("message", text);
        return response;
    }

    private String clean(String value) {
        if (value == null || value.isBlank() || "null".equalsIgnoreCase(value.trim())) {
            return null;
        }
        return value.trim();
    }
}
