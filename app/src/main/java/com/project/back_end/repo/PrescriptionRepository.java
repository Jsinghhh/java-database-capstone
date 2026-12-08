package com.project.back_end.repo;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import com.project.back_end.models.Prescription;

/**
 * Data access for prescriptions. These live in MongoDB rather than MySQL,
 * so this extends MongoRepository and the document id is a String.
 */
@Repository
public interface PrescriptionRepository extends MongoRepository<Prescription, String> {

    /** All prescriptions issued for a given appointment. */
    List<Prescription> findByAppointmentId(Long appointmentId);
}
