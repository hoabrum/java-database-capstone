package com.project.back_end.services;

import com.project.back_end.models.Admin;
import com.project.back_end.models.Doctor;
import com.project.back_end.repo.AdminRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TokenServiceTest {

    private final AdminRepository admins = mock(AdminRepository.class);
    private final DoctorRepository doctors = mock(DoctorRepository.class);
    private final PatientRepository patients = mock(PatientRepository.class);
    private TokenService tokens;

    @BeforeEach
    void setUp() {
        tokens = new TokenService(admins, doctors, patients);
        ReflectionTestUtils.setField(tokens, "jwtSecret", "a-test-secret-that-is-at-least-32-bytes-long");
    }

    @Test
    void tokenIsValidOnlyForTheRoleOfItsUser() {
        when(admins.findByUsername("root")).thenReturn(new Admin());
        String token = tokens.generateToken("root");

        assertTrue(tokens.validateToken(token, "admin"));
        assertFalse(tokens.validateToken(token, "doctor"));
    }

    @Test
    void doctorTokenIsValidForDoctor() {
        when(doctors.findByEmail("d@example.com")).thenReturn(new Doctor());
        assertTrue(tokens.validateToken(tokens.generateToken("d@example.com"), "doctor"));
    }

    @Test
    void tokenForUnknownUserIsRejected() {
        assertFalse(tokens.validateToken(tokens.generateToken("ghost"), "admin"));
    }

    @Test
    void garbageTamperedAndExpiredTokensAreRejected() {
        when(admins.findByUsername("root")).thenReturn(new Admin());
        String good = tokens.generateToken("root");

        assertFalse(tokens.validateToken("not-a-token", "admin"));
        assertFalse(tokens.validateToken(good + "x", "admin"));

        String expired = Jwts.builder().subject("root")
                .expiration(new Date(System.currentTimeMillis() - 1000))
                .signWith(tokens.getSigningKey()).compact();
        assertFalse(tokens.validateToken(expired, "admin"));
    }

    @Test
    void unknownRoleIsRejected() {
        assertFalse(tokens.validateToken(tokens.generateToken("root"), "superuser"));
    }
}
