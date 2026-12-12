package com.myfirstapp.backend.controller;

import com.myfirstapp.backend.repository.ServiceRepository;
import com.myfirstapp.backend.repository.ServiceFeatureRepository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HealthController {

    private final JdbcTemplate jdbcTemplate;
    private final ServiceRepository serviceRepository;
    private final ServiceFeatureRepository serviceFeatureRepository;

    public HealthController(
            JdbcTemplate jdbcTemplate,
            ServiceRepository serviceRepository,
            ServiceFeatureRepository serviceFeatureRepository) {
        this.jdbcTemplate = jdbcTemplate;
        this.serviceRepository = serviceRepository;
        this.serviceFeatureRepository = serviceFeatureRepository;
    }

    @GetMapping("/api/health")
    public Map<String, Object> health() {

        String database = jdbcTemplate.queryForObject(
                "SELECT current_database()",
                String.class);

        return Map.of(
                "status", "UP",
                "database", database,
                "totalServices", serviceRepository.count(),
                "totalFeatures", serviceFeatureRepository.count());
    }
}