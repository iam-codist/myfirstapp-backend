package com.myfirstapp.backend.config;

import com.myfirstapp.backend.entity.User;
import com.myfirstapp.backend.repository.UserRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Configuration
public class AdminBootstrap {

    @Bean
    ApplicationRunner createFirstAdmin(UserRepository users, Environment environment) {
        return args -> {
            String password = environment.getProperty("MYFIRSTAPP_ADMIN_PASSWORD");

            if (password == null || password.isBlank()) {
                return;
            }

            if (users.findByUsername("admin").isPresent()) {
                return;
            }

            String passwordHash = new BCryptPasswordEncoder().encode(password);
            users.save(new User("admin", passwordHash, "ADMIN"));
        };
    }
}