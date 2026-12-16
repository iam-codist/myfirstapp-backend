package com.myfirstapp.backend.config;

import com.myfirstapp.backend.repository.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(UserRepository users) {
        return username -> users.findByUsername(username)
                .map(user -> org.springframework.security.core.userdetails.User
                        .withUsername(user.getUsername())
                        .password(user.getPasswordHash())
                        .roles(user.getRole())
                        .disabled(!user.isEnabled())
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }

    @Bean
    AuthenticationManager authenticationManager(
            UserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder) {

        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);

        provider.setPasswordEncoder(passwordEncoder);

        return new ProviderManager(provider);
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf
                        .csrfTokenRepository(new CookieCsrfTokenRepository()))
                .authorizeHttpRequests(routes -> routes
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/health",
                                "/api/services",
                                "/api/services/*",
                                "/api/practice/services/*/summary",
                                "/api/auth/csrf",
                                "/api/auth/me",
                                "/api/project-review/teams",
                                "/api/project-review/teams/*",
                                "/api/project-review/results",
                                "/api/project-review/judge",
                                "/api/project-review/judge/export")
                        .permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login",
                                "/api/project-review/judge/roster",
                                "/api/project-review/judge/students/*",
                                "/api/project-review/judge/publish",
                                "/api/project-review/judge/presentations/*").permitAll()
                        .anyRequest().denyAll())
                .build();
    }
}
