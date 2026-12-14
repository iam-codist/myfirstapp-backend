package com.myfirstapp.backend.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ServicePracticeControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void returnsZeroFeaturesForMobileService() throws Exception {
        mvc.perform(get("/api/practice/services/mobile/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.featureCount").value(0));
    }

    @Test
    void returnsNotFoundForUnknownService() throws Exception {
        mvc.perform(get("/api/practice/services/missing/summary"))
                .andExpect(status().isNotFound());
    }
}