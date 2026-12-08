package com.project.back_end.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.project.back_end.models.Admin;

/**
 * Data access for the Admin table. Only a username lookup is needed,
 * which the login flow uses to resolve the account before checking the password.
 */
@Repository
public interface AdminRepository extends JpaRepository<Admin, Long> {

    /** Returns the admin with this username, or null when there is none. */
    Admin findByUsername(String username);
}
