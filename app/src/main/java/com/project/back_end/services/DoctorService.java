package com.project.back_end.services;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorRepository;

/**
 * Business logic for doctors: the admin's create / update / delete operations,
 * doctor login, and the search and filter combinations used by both dashboards.
 *
 * The int-returning methods follow the convention used across this project:
 * 1 means success, -1 means the record was missing or already present, and
 * 0 means an unexpected internal error.
 */
@org.springframework.stereotype.Service
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final TokenService tokenService;

    @Autowired
    public DoctorService(DoctorRepository doctorRepository,
                         AppointmentRepository appointmentRepository,
                         TokenService tokenService) {
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.tokenService = tokenService;
    }

    /**
     * Returns the slots a doctor still has free on a given date: every slot on
     * their profile minus the ones already booked that day.
     */
    public List<String> getDoctorAvailability(Long doctorId, LocalDate date) {
        Optional<Doctor> found = doctorRepository.findById(doctorId);

        if (found.isEmpty()) {
            return new ArrayList<>();
        }

        Doctor doctor = found.get();
        List<String> slots = new ArrayList<>(doctor.getAvailableTimes());

        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.atTime(LocalTime.MAX);

        List<Appointment> booked =
                appointmentRepository.findByDoctorIdAndAppointmentTimeBetween(doctorId, start, end);

        Set<String> takenStarts = new LinkedHashSet<>();
        for (Appointment appointment : booked) {
            if (appointment.getAppointmentTime() != null) {
                takenStarts.add(appointment.getAppointmentTime().toLocalTime().toString().substring(0, 5));
            }
        }

        slots.removeIf(slot -> takenStarts.contains(slotStart(slot)));
        return slots;
    }

    /**
     * Saves a new doctor.
     *
     * @return 1 saved, -1 the email is already registered, 0 internal error
     */
    public int saveDoctor(Doctor doctor) {
        try {
            if (doctorRepository.findByEmail(doctor.getEmail()) != null) {
                return -1;
            }
            doctorRepository.save(doctor);
            return 1;
        } catch (Exception exception) {
            return 0;
        }
    }

    /**
     * Updates an existing doctor.
     *
     * @return 1 updated, -1 no doctor with that id, 0 internal error
     */
    public int updateDoctor(Doctor doctor) {
        try {
            if (doctor.getId() == null || !doctorRepository.existsById(doctor.getId())) {
                return -1;
            }
            doctorRepository.save(doctor);
            return 1;
        } catch (Exception exception) {
            return 0;
        }
    }

    /** Every doctor on file. */
    public List<Doctor> getDoctors() {
        return doctorRepository.findAll();
    }

    /**
     * Deletes a doctor together with the appointments booked with them.
     *
     * @return 1 deleted, -1 no doctor with that id, 0 internal error
     */
    public int deleteDoctor(long id) {
        try {
            if (!doctorRepository.existsById(id)) {
                return -1;
            }
            appointmentRepository.deleteAllByDoctorId(id);
            doctorRepository.deleteById(id);
            return 1;
        } catch (Exception exception) {
            return 0;
        }
    }

    /**
     * Checks a doctor's credentials and hands back a token when they match.
     */
    public ResponseEntity<Map<String, String>> validateDoctor(Login login) {
        Map<String, String> response = new HashMap<>();

        Doctor doctor = login.getIdentifier() == null
                ? null
                : doctorRepository.findByEmail(login.getIdentifier());

        if (doctor == null || !doctor.getPassword().equals(login.getPassword())) {
            response.put("message", "Invalid email or password");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }

        response.put("token", tokenService.generateToken(doctor.getEmail()));
        return ResponseEntity.ok(response);
    }

    /** Doctors whose name contains the given text. */
    public Map<String, Object> findDoctorByName(String name) {
        return wrap(doctorRepository.findByNameLike(name));
    }

    /** Name, specialty and AM/PM availability together. */
    public Map<String, Object> filterDoctorsByNameSpecilityandTime(String name, String specialty, String amOrPm) {
        List<Doctor> doctors =
                doctorRepository.findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(name, specialty);
        return wrap(filterDoctorByTime(doctors, amOrPm));
    }

    /** Name plus AM/PM availability. */
    public Map<String, Object> filterDoctorByNameAndTime(String name, String amOrPm) {
        return wrap(filterDoctorByTime(doctorRepository.findByNameLike(name), amOrPm));
    }

    /** Name plus specialty. */
    public Map<String, Object> filterDoctorByNameAndSpecility(String name, String specilty) {
        return wrap(doctorRepository.findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(name, specilty));
    }

    /** Specialty plus AM/PM availability. */
    public Map<String, Object> filterDoctorByTimeAndSpecility(String specilty, String amOrPm) {
        return wrap(filterDoctorByTime(doctorRepository.findBySpecialtyIgnoreCase(specilty), amOrPm));
    }

    /** Specialty only. */
    public Map<String, Object> filterDoctorBySpecility(String specilty) {
        return wrap(doctorRepository.findBySpecialtyIgnoreCase(specilty));
    }

    /** AM/PM availability only. */
    public Map<String, Object> filterDoctorsByTime(String amOrPm) {
        return wrap(filterDoctorByTime(doctorRepository.findAll(), amOrPm));
    }

    /**
     * Keeps the doctors with at least one slot in the requested half of the day.
     * A slot counts as AM when it starts before noon.
     */
    private List<Doctor> filterDoctorByTime(List<Doctor> doctors, String amOrPm) {
        if (amOrPm == null || amOrPm.isBlank()) {
            return doctors;
        }

        boolean halfDay = amOrPm.equalsIgnoreCase("AM") || amOrPm.equalsIgnoreCase("PM");
        boolean wantAm = amOrPm.equalsIgnoreCase("AM");
        List<Doctor> matching = new ArrayList<>();

        for (Doctor doctor : doctors) {
            for (String slot : doctor.getAvailableTimes()) {
                boolean hit;

                if (halfDay) {
                    Integer hour = startHour(slot);
                    hit = hour != null && (hour < 12) == wantAm;
                } else {
                    // An explicit slot such as "09:00-10:00" was requested.
                    hit = slot != null && slot.trim().equalsIgnoreCase(amOrPm.trim());
                }

                if (hit) {
                    matching.add(doctor);
                    break;
                }
            }
        }
        return matching;
    }

    /** "09:00-10:00" becomes "09:00". */
    private String slotStart(String slot) {
        if (slot == null) {
            return "";
        }
        int dash = slot.indexOf('-');
        return (dash > 0 ? slot.substring(0, dash) : slot).trim();
    }

    /** The hour a slot begins at, or null when the slot cannot be read. */
    private Integer startHour(String slot) {
        try {
            return Integer.parseInt(slotStart(slot).split(":")[0]);
        } catch (Exception exception) {
            return null;
        }
    }

    /** Every filter answers with the same shape so the front end can read it uniformly. */
    private Map<String, Object> wrap(List<Doctor> doctors) {
        Map<String, Object> response = new HashMap<>();
        response.put("doctors", doctors);
        return response;
    }
}
