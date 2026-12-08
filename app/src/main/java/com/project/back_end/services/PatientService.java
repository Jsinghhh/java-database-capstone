package com.project.back_end.services;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.project.back_end.DTO.AppointmentDTO;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.PatientRepository;

/**
 * Business logic for patients: registration, the patient's own profile, and the
 * views of their appointment history used by the patient dashboard.
 *
 * Appointments always leave this class as AppointmentDTO objects so that the
 * doctor's and patient's password fields never reach the browser.
 */
@org.springframework.stereotype.Service
public class PatientService {

    /** Status stored against an appointment that has already taken place. */
    private static final int STATUS_PAST = 1;

    /** Status stored against an appointment still to come. */
    private static final int STATUS_FUTURE = 0;

    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final TokenService tokenService;

    @Autowired
    public PatientService(PatientRepository patientRepository,
                          AppointmentRepository appointmentRepository,
                          TokenService tokenService) {
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.tokenService = tokenService;
    }

    /**
     * Registers a new patient.
     *
     * @return 1 on success, 0 when the save fails
     */
    public int createPatient(Patient patient) {
        try {
            patientRepository.save(patient);
            return 1;
        } catch (Exception exception) {
            return 0;
        }
    }

    /**
     * Returns a patient's appointments, but only to that patient: the id in the
     * URL has to match the account the token was issued for.
     */
    public ResponseEntity<Map<String, Object>> getPatientAppointment(Long id, String token) {
        Map<String, Object> response = new HashMap<>();

        Patient patient = patientFromToken(token);

        if (patient == null || !patient.getId().equals(id)) {
            response.put("message", "Unauthorized access");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        response.put("appointments", toDTOs(appointmentRepository.findByPatientId(id)));
        return ResponseEntity.ok(response);
    }

    /**
     * Splits a patient's appointments into those already past and those still to come.
     *
     * @param condition "past" or "future"
     */
    public ResponseEntity<Map<String, Object>> filterByCondition(String condition, Long id) {
        Map<String, Object> response = new HashMap<>();

        Integer status = statusFor(condition);

        if (status == null) {
            response.put("message", "Invalid condition, use past or future");
            return ResponseEntity.badRequest().body(response);
        }

        List<Appointment> appointments =
                appointmentRepository.findByPatient_IdAndStatusOrderByAppointmentTimeAsc(id, status);

        response.put("appointments", toDTOs(appointments));
        return ResponseEntity.ok(response);
    }

    /** A patient's appointments with doctors whose name contains the given text. */
    public ResponseEntity<Map<String, Object>> filterByDoctor(String name, Long patientId) {
        Map<String, Object> response = new HashMap<>();

        List<Appointment> appointments =
                appointmentRepository.filterByDoctorNameAndPatientId(name, patientId);

        response.put("appointments", toDTOs(appointments));
        return ResponseEntity.ok(response);
    }

    /** Both filters at once: doctor name and past / future. */
    public ResponseEntity<Map<String, Object>> filterByDoctorAndCondition(String condition,
                                                                          String name,
                                                                          long patientId) {
        Map<String, Object> response = new HashMap<>();

        Integer status = statusFor(condition);

        if (status == null) {
            response.put("message", "Invalid condition, use past or future");
            return ResponseEntity.badRequest().body(response);
        }

        List<Appointment> appointments =
                appointmentRepository.filterByDoctorNameAndPatientIdAndStatus(name, patientId, status);

        response.put("appointments", toDTOs(appointments));
        return ResponseEntity.ok(response);
    }

    /** The profile of whoever the token was issued to. */
    public ResponseEntity<Map<String, Object>> getPatientDetails(String token) {
        Map<String, Object> response = new HashMap<>();

        Patient patient = patientFromToken(token);

        if (patient == null) {
            response.put("message", "Patient not found");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        response.put("patient", patient);
        return ResponseEntity.ok(response);
    }

    /** Resolves the patient a token belongs to, or null. */
    public Patient patientFromToken(String token) {
        String email = tokenService.extractIdentifier(token);
        return email == null ? null : patientRepository.findByEmail(email);
    }

    /** Maps the words the front end sends onto the status column. */
    private Integer statusFor(String condition) {
        if (condition == null) {
            return null;
        }
        return switch (condition.toLowerCase()) {
            case "past", "consulted" -> STATUS_PAST;
            case "future", "upcoming", "pending" -> STATUS_FUTURE;
            default -> null;
        };
    }

    /** Flattens entities into the transfer objects the browser receives. */
    private List<AppointmentDTO> toDTOs(List<Appointment> appointments) {
        List<AppointmentDTO> dtos = new ArrayList<>();

        for (Appointment appointment : appointments) {
            dtos.add(new AppointmentDTO(
                    appointment.getId(),
                    appointment.getDoctor() != null ? appointment.getDoctor().getId() : null,
                    appointment.getDoctor() != null ? appointment.getDoctor().getName() : null,
                    appointment.getPatient() != null ? appointment.getPatient().getId() : null,
                    appointment.getPatient() != null ? appointment.getPatient().getName() : null,
                    appointment.getPatient() != null ? appointment.getPatient().getEmail() : null,
                    appointment.getPatient() != null ? appointment.getPatient().getPhone() : null,
                    appointment.getPatient() != null ? appointment.getPatient().getAddress() : null,
                    appointment.getAppointmentTime(),
                    appointment.getStatus()));
        }
        return dtos;
    }
}
