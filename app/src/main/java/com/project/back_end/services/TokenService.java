package com.project.back_end.services;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.project.back_end.repo.AdminRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/**
 * Issues and checks the JSON Web Tokens used to authenticate every role.
 *
 * A token carries one piece of information: the subject, which is the admin's
 * username or the doctor's / patient's email address. Validation therefore
 * means two things - the signature and expiry must hold, and the subject must
 * still resolve to an account of the expected role.
 */
@Component
public class TokenService {

    /** Seven days, in milliseconds. */
    private static final long EXPIRATION_MILLIS = 7L * 24 * 60 * 60 * 1000;

    private final AdminRepository adminRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;

    /** Signing secret, supplied by application.properties. */
    @Value("${secret}")
    private String secret;

    @Autowired
    public TokenService(AdminRepository adminRepository,
                        DoctorRepository doctorRepository,
                        PatientRepository patientRepository) {
        this.adminRepository = adminRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
    }

    /**
     * Builds the HMAC-SHA key the tokens are signed with.
     */
    public SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Creates a token for the given identifier that expires in seven days.
     *
     * @param identifier username for an admin, email address for a doctor or patient
     */
    public String generateToken(String identifier) {
        Date now = new Date();

        return Jwts.builder()
                .subject(identifier)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + EXPIRATION_MILLIS))
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * Reads the subject out of a token.
     *
     * @return the identifier, or null when the token cannot be parsed
     */
    public String extractIdentifier(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload()
                    .getSubject();
        } catch (Exception exception) {
            return null;
        }
    }

    /**
     * Checks that a token is well formed, unexpired and belongs to an account
     * of the expected role.
     *
     * @param user one of "admin", "doctor" or "patient"
     */
    public boolean validateToken(String token, String user) {
        String identifier = extractIdentifier(token);

        if (identifier == null || user == null) {
            return false;
        }

        return switch (user.toLowerCase()) {
            case "admin" -> adminRepository.findByUsername(identifier) != null;
            case "doctor" -> doctorRepository.findByEmail(identifier) != null;
            case "patient" -> patientRepository.findByEmail(identifier) != null;
            default -> false;
        };
    }
}
