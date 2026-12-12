package com.myfirstapp.backend.controller;

import java.time.Duration;
import java.time.Instant;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import com.myfirstapp.backend.service.AdminSessionService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.CacheControl;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    private final AuthenticationManager authenticationManager;

    private final AdminSessionService adminSessionService;

    public AuthController(
            AuthenticationManager authenticationManager,
            AdminSessionService adminSessionService) {
        this.authenticationManager = authenticationManager;
        this.adminSessionService = adminSessionService;
    }

    @GetMapping("/csrf")
    public CsrfToken csrf(CsrfToken token) {
        return token;
    }

    @PostMapping("/login")
    public ResponseEntity<Void> login(@Valid @RequestBody LoginRequest request) {
        Authentication authenticated;

        try {
            authenticated = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(
                            request.username(), request.password()));
        } catch (AuthenticationServiceException exception) {
            logger.error("Admin authentication could not be completed", exception);
            return ResponseEntity.internalServerError().build();
        } catch (AuthenticationException exception) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        boolean isAdmin = authenticated.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));

        if (!isAdmin) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        try {
            var cookie = adminSessionService.startSession(authenticated.getName());

            return ResponseEntity.noContent()
                    .header(HttpHeaders.SET_COOKIE, cookie.toString())
                    .build();
        } catch (BadCredentialsException exception) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    public record LoginRequest(
            @NotBlank String username,
            @NotBlank String password) {
    }

    @GetMapping("/me")
    public ResponseEntity<Void> me(
            @CookieValue(name = "myfirstapp_admin", required = false) String token) {

        long remainingMs = adminSessionService.findSessionExpiry(token)
                .map(expiry -> Duration.between(Instant.now(), expiry).toMillis())
                .orElse(0L);

        if (remainingMs <= 0) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .cacheControl(CacheControl.noStore())
                    .build();
        }

        return ResponseEntity.noContent()
                .cacheControl(CacheControl.noStore())
                .header("X-Session-Remaining-Ms", Long.toString(remainingMs))
                .build();
    }
}
