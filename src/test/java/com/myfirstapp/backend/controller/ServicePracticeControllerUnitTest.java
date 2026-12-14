package com.myfirstapp.backend.controller;

import com.myfirstapp.backend.dto.ServiceSummary;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ServicePracticeControllerUnitTest {

    @Test
    void returnsSummaryWhenServiceIsFound() {
        // Arrange - Prepare the controller and fake the resultx
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        var controller = new ServicePracticeController(jdbc);

        when(jdbc.query(
                anyString(),
                org.mockito.ArgumentMatchers.<RowMapper<ServiceSummary>>any(),
                eq("web"))).thenReturn(List.of(new ServiceSummary("web", "Web Development", 2)));

        // Act - Call the controller method
        var response = controller.getSummary("web");

        // Assert - Check the status and body
        assertEquals(200, response.getStatusCode().value());
        assertEquals(new ServiceSummary("web", "Web Development", 2), response.getBody());
    }
}