package com.project.back_end.services;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.project.back_end.DTO.AppointmentDTO;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;

/**
 * Business logic for appointments: booking, rescheduling, cancelling and the
 * day view a doctor sees on their dashboard.
 *
 * Ownership rules live here rather than in the controller - only the patient
 * who booked an appointment may change or cancel it.
 */
@org.springframework.stereotype.Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final TokenService tokenService;
    private final Service service;

    @Autowired
    public AppointmentService(AppointmentRepository appointmentRepository,
                              DoctorRepository doctorRepository,
                              PatientRepository patientRepository,
                              TokenService tokenService,
                              @Lazy Service service) {
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.tokenService = tokenService;
        this.service = service;
    }

    /**
     * Stores a new appointment.
     *
     * @return 1 when it was booked, 0 when the save failed
     */
    public int bookAppointment(Appointment appointment) {
        try {
            appointmentRepository.save(appointment);
            return 1;
        } catch (Exception exception) {
            return 0;
        }
    }

    /**
     * Reschedules an existing appointment after checking that the new slot is
     * free and that the caller is the patient who booked it.
     */
    public ResponseEntity<Map<String, String>> updateAppointment(Appointment appointment) {
        Map<String, String> response = new HashMap<>();

        if (appointment.getId() == null) {
            response.put("message", "Appointment id is required");
            return ResponseEntity.badRequest().body(response);
        }

        Optional<Appointment> existing = appointmentRepository.findById(appointment.getId());

        if (existing.isEmpty()) {
            response.put("message", "Appointment not found");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }

        int valid = service.validateAppointment(appointment);

        if (valid == -1) {
            response.put("message", "Invalid doctor id");
            return ResponseEntity.badRequest().body(response);
        }

        if (valid == 0) {
            response.put("message", "Appointment slot is not available");
            return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
        }

        try {
            appointmentRepository.save(appointment);
            response.put("message", "Appointment updated successfully");
            return ResponseEntity.ok(response);
        } catch (Exception exception) {
            response.put("message", "Some internal error occurred");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Cancels an appointment. The token has to belong to the patient who booked it.
     */
    public ResponseEntity<Map<String, String>> cancelAppointment(long id, String token) {
        Map<String, String> response = new HashMap<>();

        Optional<Appointment> found = appointmentRepository.findById(id);

        if (found.isEmpty()) {
            response.put("message", "Appointment not found");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }

        Appointment appointment = found.get();
        Patient patient = patientRepository.findByEmail(tokenService.extractIdentifier(token));

        if (patient == null
                || appointment.getPatient() == null
                || !appointment.getPatient().getId().equals(patient.getId())) {
            response.put("message", "You are not allowed to cancel this appointment");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        try {
            appointmentRepository.delete(appointment);
            response.put("message", "Appointment cancelled successfully");
            return ResponseEntity.ok(response);
        } catch (Exception exception) {
            response.put("message", "Some internal error occurred");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * The logged in doctor's appointments for one day, optionally narrowed to
     * patients whose name contains the given text.
     *
     * @param pname patient name to search for, or null for everyone
     */
    @org.springframework.transaction.annotation.Transactional
    public Map<String, Object> getAppointment(String pname, LocalDate date, String token) {
        Map<String, Object> response = new HashMap<>();

        Doctor doctor = doctorRepository.findByEmail(tokenService.extractIdentifier(token));

        if (doctor == null) {
            response.put("message", "Doctor not found");
            response.put("appointments", new ArrayList<>());
            return response;
        }

        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.atTime(LocalTime.MAX);

        List<Appointment> appointments = (pname == null || pname.isBlank())
                ? appointmentRepository.findByDoctorIdAndAppointmentTimeBetween(doctor.getId(), start, end)
                : appointmentRepository
                        .findByDoctorIdAndPatient_NameContainingIgnoreCaseAndAppointmentTimeBetween(
                                doctor.getId(), pname, start, end);

        List<AppointmentDTO> dtos = new ArrayList<>();

        for (Appointment appointment : appointments) {
            Patient patient = appointment.getPatient();
            dtos.add(new AppointmentDTO(
                    appointment.getId(),
                    doctor.getId(),
                    doctor.getName(),
                    patient != null ? patient.getId() : null,
                    patient != null ? patient.getName() : null,
                    patient != null ? patient.getEmail() : null,
                    patient != null ? patient.getPhone() : null,
                    patient != null ? patient.getAddress() : null,
                    appointment.getAppointmentTime(),
                    appointment.getStatus()));
        }

        response.put("appointments", dtos);
        return response;
    }
}
