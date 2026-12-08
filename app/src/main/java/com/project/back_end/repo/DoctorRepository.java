package com.project.back_end.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.project.back_end.models.Doctor;

/**
 * Data access for doctors, including the partial and case-insensitive
 * lookups behind the dashboard search and filter controls.
 */
@Repository
public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    /** Returns the doctor registered with this email, or null. */
    Doctor findByEmail(String email);

    /** Partial, case-sensitive match on the doctor's name. */
    @Query("SELECT d FROM Doctor d WHERE d.name LIKE CONCAT('%', :name, '%')")
    List<Doctor> findByNameLike(@Param("name") String name);

    /** Partial name match combined with an exact specialty match, both case-insensitive. */
    @Query("SELECT d FROM Doctor d WHERE LOWER(d.name) LIKE LOWER(CONCAT('%', :name, '%')) "
            + "AND LOWER(d.specialty) = LOWER(:specialty)")
    List<Doctor> findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(@Param("name") String name,
                                                                      @Param("specialty") String specialty);

    /** All doctors with this specialty, ignoring case. */
    List<Doctor> findBySpecialtyIgnoreCase(String specialty);
}
