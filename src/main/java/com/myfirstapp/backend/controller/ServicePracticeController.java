package com.myfirstapp.backend.controller;

import com.myfirstapp.backend.dto.ServiceSummary;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/practice/services")
public class ServicePracticeController {

    private final JdbcTemplate jdbc;

    public ServicePracticeController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/{slug}/summary")
    public ResponseEntity<ServiceSummary> getSummary(@PathVariable("slug") String slug) {
        var rows = jdbc.query(
                """
                        SELECT slug, title, feature_count
                        FROM public.testing_services
                        WHERE slug = ?
                        """,
                (row, rowNumber) -> new ServiceSummary(
                        row.getString("slug"),
                        row.getString("title"),
                        row.getInt("feature_count")),
                slug);

        if (rows.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(rows.get(0));
    }

}
