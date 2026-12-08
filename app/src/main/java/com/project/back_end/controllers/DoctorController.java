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

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Doctor;
import com.project.back_end.services.DoctorService;
import com.project.back_end.services.Service;

/**
 * Doctor endpoints. Listing and filtering are open to anyone browsing the
 * clinic, while creating, updating and deleting a doctor are admin actions.
 */
@RestController
@RequestMapping("${api.path}" + "doctor")
public class DoctorController {

    private final DoctorService doctorService;
    private final Service service;

    @Autowired
    public DoctorController(DoctorService doctorService, Service service) {
        this.doctorService = doctorService;
        this.service = service;
    }

    /** Free slots for a doctor on a date, visible to a signed in doctor or patient. */
    @GetMapping("/availability/{user}/{doctorId}/{date}/{token}")
    public ResponseEntity<Map<String, Object>> getDoctorAvailability(@PathVariable String user,
                                                                     @PathVariable Long doctorId,
                                                                     @PathVariable String date,
                                                                     @PathVariable String token) {
        ResponseEntity<Map<String, String>> validation = service.validateToken(token, user);

        if (!validation.getBody().isEmpty()) {
            return ResponseEntity.status(validation.getStatusCode()).body(new HashMap<>(validation.getBody()));
        }

        LocalDate day;
        try {
            day = LocalDate.parse(date);
        } catch (Exception exception) {
            return ResponseEntity.badRequest().body(message("Invalid date, expected yyyy-MM-dd"));
        }

        Map<String, Object> response = new HashMap<>();
        response.put("availableTimes", doctorService.getDoctorAvailability(doctorId, day));
        return ResponseEntity.ok(response);
    }

    /** Every doctor in the clinic. */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getDoctors() {
        Map<String, Object> response = new HashMap<>();
        response.put("doctors", doctorService.getDoctors());
        return ResponseEntity.ok(response);
    }

    /** Adds a doctor. Admin only. */
    @PostMapping("/{token}")
    public ResponseEntity<Map<String, String>> saveDoctor(@RequestBody Doctor doctor,
                                                          @PathVariable String token) {
        ResponseEntity<Map<String, String>> validation = service.validateToken(token, "admin");

        if (!validation.getBody().isEmpty()) {
            return validation;
        }

        return switch (doctorService.saveDoctor(doctor)) {
            case 1 -> ResponseEntity.status(HttpStatus.CREATED).body(message2("Doctor added to db"));
            case -1 -> ResponseEntity.status(HttpStatus.CONFLICT).body(message2("Doctor already exists"));
            default -> ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(message2("Some internal error occurred"));
        };
    }

    /** Doctor login, returns a token on success. */
    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> doctorLogin(@RequestBody Login login) {
        return doctorService.validateDoctor(login);
    }

    /** Updates a doctor. Admin only. */
    @PutMapping("/{token}")
    public ResponseEntity<Map<String, String>> updateDoctor(@RequestBody Doctor doctor,
                                                            @PathVariable String token) {
        ResponseEntity<Map<String, String>> validation = service.validateToken(token, "admin");

        if (!validation.getBody().isEmpty()) {
            return validation;
        }

        return switch (doctorService.updateDoctor(doctor)) {
            case 1 -> ResponseEntity.ok(message2("Doctor updated"));
            case -1 -> ResponseEntity.status(HttpStatus.NOT_FOUND).body(message2("Doctor not found"));
            default -> ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(message2("Some internal error occurred"));
        };
    }

    /** Deletes a doctor and their appointments. Admin only. */
    @DeleteMapping("/{id}/{token}")
    public ResponseEntity<Map<String, String>> deleteDoctor(@PathVariable long id,
                                                            @PathVariable String token) {
        ResponseEntity<Map<String, String>> validation = service.validateToken(token, "admin");

        if (!validation.getBody().isEmpty()) {
            return validation;
        }

        return switch (doctorService.deleteDoctor(id)) {
            case 1 -> ResponseEntity.ok(message2("Doctor deleted successfully"));
            case -1 -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(message2("Doctor not found with id " + id));
            default -> ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(message2("Some internal error occurred"));
        };
    }

    /** Name, time of day and specialty filter used by both dashboards. */
    @GetMapping("/filter/{name}/{time}/{speciality}")
    public ResponseEntity<Map<String, Object>> filterDoctors(@PathVariable String name,
                                                             @PathVariable String time,
                                                             @PathVariable String speciality) {
        return ResponseEntity.ok(service.filterDoctor(name, speciality, time));
    }

    private Map<String, Object> message(String text) {
        Map<String, Object> response = new HashMap<>();
        response.put("message", text);
        return response;
    }

    private Map<String, String> message2(String text) {
        Map<String, String> response = new HashMap<>();
        response.put("message", text);
        return response;
    }
}
