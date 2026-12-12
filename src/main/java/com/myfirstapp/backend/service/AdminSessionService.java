package com.myfirstapp.backend.service;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import com.myfirstapp.backend.entity.AdminSession;
import com.myfirstapp.backend.repository.AdminSessionRepository;
import com.myfirstapp.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.convert.DurationStyle;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import java.util.Optional;

@Service
public class AdminSessionService {

        private final UserRepository users;
        private final AdminSessionRepository sessions;
        private final JwtEncoder jwtEncoder;
        private final JwtDecoder jwtDecoder;
        private final Duration sessionTtl;
        private final boolean secureCookie;

        public AdminSessionService(
                        UserRepository users,
                        AdminSessionRepository sessions,
                        JwtEncoder jwtEncoder,
                        JwtDecoder jwtDecoder,
                        @Value("${app.auth.session-ttl}") String sessionTtl,
                        @Value("${AUTH_COOKIE_SECURE:true}") boolean secureCookie) {
                this.users = users;
                this.sessions = sessions;
                this.jwtEncoder = jwtEncoder;
                this.jwtDecoder = jwtDecoder;
                this.sessionTtl = DurationStyle.detectAndParse(sessionTtl);
                this.secureCookie = secureCookie;

                if (this.sessionTtl.toSeconds() < 1 || this.sessionTtl.getNano() != 0) {
                        throw new IllegalArgumentException("Session TTL must be a positive whole number of seconds");
                }
        }

        @Transactional
        public ResponseCookie startSession(String username) {
                var user = users.findByUsername(username)
                                .filter(account -> account.isEnabled() && "ADMIN".equals(account.getRole()))
                                .orElseThrow(() -> new BadCredentialsException("Invalid admin account"));

                Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
                Instant expiresAt = now.plus(sessionTtl);

                AdminSession session = sessions.save(new AdminSession(user, now, expiresAt));

                JwtClaimsSet claims = JwtClaimsSet.builder()
                                .issuer("myfirstapp")
                                .subject(user.getUsername())
                                .issuedAt(now)
                                .expiresAt(expiresAt)
                                .claim("sid", session.getId().toString())
                                .build();

                JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
                String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims))
                                .getTokenValue();

                return ResponseCookie.from("myfirstapp_admin", token)
                                .httpOnly(true)
                                .secure(secureCookie)
                                .sameSite("Lax")
                                .path("/api")
                                .maxAge(sessionTtl)
                                .build();
        }

        @Transactional(readOnly = true)
        public Optional<Instant> findSessionExpiry(String token) {
                if (token == null || token.isBlank()) {
                        return Optional.empty();
                }

                try {
                        var jwt = jwtDecoder.decode(token);
                        Instant now = Instant.now();
                        String sessionId = jwt.getClaimAsString("sid");

                        if (sessionId == null || jwt.getExpiresAt() == null
                                        || !now.isBefore(jwt.getExpiresAt())) {
                                return Optional.empty();
                        }

                        return sessions.findById(UUID.fromString(sessionId))
                                        .filter(session -> session.isActiveAt(now))
                                        .filter(session -> session.getUser().isEnabled())
                                        .filter(session -> "ADMIN".equals(session.getUser().getRole()))
                                        .filter(session -> session.getUser().getUsername().equals(jwt.getSubject()))
                                        .map(session -> session.getExpiresAt().isBefore(jwt.getExpiresAt())
                                                        ? session.getExpiresAt() : jwt.getExpiresAt());
                } catch (JwtException | IllegalArgumentException exception) {
                        return Optional.empty();
                }
        }
}