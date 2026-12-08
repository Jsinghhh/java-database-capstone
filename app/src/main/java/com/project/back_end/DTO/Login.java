package com.project.back_end.DTO;

import com.fasterxml.jackson.annotation.JsonAlias;

/**
 * Carries the credentials submitted by an Admin, Doctor or Patient when logging in.
 *
 * The identifier is the username for an Admin and the email address for a
 * Doctor or a Patient. The front end posts the field as "email" or "username"
 * depending on the role, so both names are accepted when deserializing.
 *
 * This is a plain transfer object: it is never persisted and carries no
 * JPA annotations.
 */
public class Login {

    @JsonAlias({ "email", "username" })
    private String identifier;

    private String password;

    public Login() {
    }

    public Login(String identifier, String password) {
        this.identifier = identifier;
        this.password = password;
    }

    public String getIdentifier() {
        return identifier;
    }

    public void setIdentifier(String identifier) {
        this.identifier = identifier;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
