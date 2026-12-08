package com.project.back_end.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.project.back_end.models.Patient;

/**
 * Data access for patients. Email identifies a patient at login,
 * and the email-or-phone lookup guards against duplicate sign-ups.
 */
@Repository
public interface PatientRepository extends JpaRepository<Patient, Long> {

    /** Returns the patient registered with this email, or null. */
    Patient findByEmail(String email);

    /** Returns a patient matching either the email or the phone number, or null. */
    Patient findByEmailOrPhone(String email, String phone);
}
