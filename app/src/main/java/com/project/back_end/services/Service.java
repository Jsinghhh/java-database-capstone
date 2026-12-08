package com.project.back_end.services;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Admin;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AdminRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;

/**
 * Shared service sitting between the controllers and the role specific
 * services. It owns the cross cutting concerns: token checks, admin and
 * patient login, and the filter combinations that have to pick which of the
 * narrower service methods to call.
 *
 * Contract for validateToken: an EMPTY body means the token is good. A
 * non-empty body carries the reason it was rejected.
 */
@org.springframework.stereotype.Service
public class Service {

    private final TokenService tokenService;
    private final AdminRepository adminRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final DoctorService doctorService;
    private final PatientService patientService;

    @Autowired
    public Service(TokenService tokenService,
                   AdminRepository adminRepository,
                   DoctorRepository doctorRepository,
                   PatientRepository patientRepository,
                   DoctorService doctorService,
                   PatientService patientService) {
        this.tokenService = tokenService;
        this.adminRepository = adminRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.doctorService = doctorService;
        this.patientService = patientService;
    }

    /**
     * Checks a token against the role the caller claims to hold.
     *
     * @return 200 with an empty body when valid, 401 with a message when not
     */
    public ResponseEntity<Map<String, String>> validateToken(String token, String user) {
        Map<String, String> response = new HashMap<>();

        if (token == null || token.isBlank()) {
            response.put("message", "Token is missing");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        if (!tokenService.validateToken(token, user)) {
            response.put("message", "Invalid or expired token");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        return ResponseEntity.ok(response);
    }

    /** Checks an admin's username and password and issues a token when they match. */
    public ResponseEntity<Map<String, String>> validateAdmin(Admin receivedAdmin) {
        Map<String, String> response = new HashMap<>();

        try {
            Admin admin = receivedAdmin.getUsername() == null
                    ? null
                    : adminRepository.findByUsername(receivedAdmin.getUsername());

            if (admin == null || !admin.getPassword().equals(receivedAdmin.getPassword())) {
                response.put("message", "Invalid username or password");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            response.put("token", tokenService.generateToken(admin.getUsername()));
            return ResponseEntity.ok(response);
        } catch (Exception exception) {
            response.put("message", "Some internal error occurred");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Picks the right DoctorService filter for whichever criteria were supplied.
     * Unset values arrive from the front end as the literal "null".
     */
    public Map<String, Object> filterDoctor(String name, String specialty, String time) {
        String doctorName = clean(name);
        String doctorSpecialty = clean(specialty);
        String amOrPm = clean(time);

        if (doctorName != null && doctorSpecialty != null && amOrPm != null) {
            return doctorService.filterDoctorsByNameSpecilityandTime(doctorName, doctorSpecialty, amOrPm);
        }
        if (doctorName != null && doctorSpecialty != null) {
            return doctorService.filterDoctorByNameAndSpecility(doctorName, doctorSpecialty);
        }
        if (doctorName != null && amOrPm != null) {
            return doctorService.filterDoctorByNameAndTime(doctorName, amOrPm);
        }
        if (doctorSpecialty != null && amOrPm != null) {
            return doctorService.filterDoctorByTimeAndSpecility(doctorSpecialty, amOrPm);
        }
        if (doctorName != null) {
            return doctorService.findDoctorByName(doctorName);
        }
        if (doctorSpecialty != null) {
            return doctorService.filterDoctorBySpecility(doctorSpecialty);
        }
        if (amOrPm != null) {
            return doctorService.filterDoctorsByTime(amOrPm);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("doctors", doctorService.getDoctors());
        return response;
    }

    /**
     * Checks that a requested appointment slot can actually be booked.
     *
     * @return 1 the slot is free, 0 the slot is unavailable, -1 no such doctor
     */
    public int validateAppointment(Appointment appointment) {
        if (appointment.getDoctor() == null || appointment.getDoctor().getId() == null) {
            return -1;
        }

        Doctor doctor = doctorRepository.findById(appointment.getDoctor().getId()).orElse(null);

        if (doctor == null) {
            return -1;
        }

        if (appointment.getAppointmentTime() == null) {
            return 0;
        }

        LocalDate date = appointment.getAppointmentTime().toLocalDate();
        String requested = appointment.getAppointmentTime().toLocalTime().toString().substring(0, 5);

        List<String> available = doctorService.getDoctorAvailability(doctor.getId(), date);

        for (String slot : available) {
            if (slot != null && slot.trim().startsWith(requested)) {
                return 1;
            }
        }
        return 0;
    }

    /**
     * Confirms a patient is new.
     *
     * @return true when no account uses this email or phone, false when one does
     */
    public boolean validatePatient(Patient patient) {
        return patientRepository.findByEmailOrPhone(patient.getEmail(), patient.getPhone()) == null;
    }

    /** Checks a patient's email and password and issues a token when they match. */
    public ResponseEntity<Map<String, String>> validatePatientLogin(Login login) {
        Map<String, String> response = new HashMap<>();

        Patient patient = login.getIdentifier() == null
                ? null
                : patientRepository.findByEmail(login.getIdentifier());

        if (patient == null || !patient.getPassword().equals(login.getPassword())) {
            response.put("message", "Invalid email or password");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        response.put("token", tokenService.generateToken(patient.getEmail()));
        return ResponseEntity.ok(response);
    }

    /**
     * Works out who the caller is from their token, then applies whichever of
     * the patient appointment filters the supplied criteria call for.
     */
    public ResponseEntity<Map<String, Object>> filterPatient(String condition, String name, String token) {
        Map<String, Object> response = new HashMap<>();

        Patient patient = patientService.patientFromToken(token);

        if (patient == null) {
            response.put("message", "Unauthorized access");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        String doctorName = clean(name);
        String filterCondition = clean(condition);

        if (doctorName != null && filterCondition != null) {
            return patientService.filterByDoctorAndCondition(filterCondition, doctorName, patient.getId());
        }
        if (doctorName != null) {
            return patientService.filterByDoctor(doctorName, patient.getId());
        }
        if (filterCondition != null) {
            return patientService.filterByCondition(filterCondition, patient.getId());
        }

        return patientService.getPatientAppointment(patient.getId(), token);
    }

    /** Treats blanks and the literal string "null" sent by the front end as no filter. */
    private String clean(String value) {
        if (value == null || value.isBlank() || "null".equalsIgnoreCase(value.trim())) {
            return null;
        }
        return value.trim();
    }
}
