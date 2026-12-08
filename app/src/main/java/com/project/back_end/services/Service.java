package com.project.back_end.services;

import java.util.HashMap;
import java.util.Map;

/**
 * Shared service used by the MVC layer to validate access tokens.
 *
 * NOTE: placeholder implementation for the "Creating an MVC for Login" lab.
 * It is replaced by the full token/repository-backed logic in the
 * service-layer module of the capstone.
 *
 * Contract: an EMPTY map means the token is valid. A non-empty map carries
 * the reason the token was rejected.
 */
@org.springframework.stereotype.Service
public class Service {

    public Map<String, String> validateToken(String token, String role) {
        Map<String, String> response = new HashMap<>();

        if (token == null || token.isBlank()) {
            response.put("message", "Token is missing");
            return response;
        }

        if (role == null || role.isBlank()) {
            response.put("message", "Role is missing");
            return response;
        }

        return response;
    }
}
