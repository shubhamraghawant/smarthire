package com.smarthire.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SmartHireBackendIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullAuthApplicationAndDashboardFlowShouldSucceed() throws Exception {
        String registerPayload = """
                {
                  "name": "Shubham Test",
                  "email": "shubham.opt@example.com",
                  "password": "password123"
                }
                """;

        MvcResult regResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regResult.getResponse().getContentAsString());
        String token = regJson.get("token").asText();
        assertThat(token).isNotBlank();

        // Duplicate registration returns 400 with message field for UI
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Email already registered: shubham.opt@example.com"));

        // Login succeeds and returns token
        String loginPayload = """
                {
                  "email": "shubham.opt@example.com",
                  "password": "password123"
                }
                """;
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        // Create job application
        String createPayload = """
                {
                  "companyName": "Stripe",
                  "role": "Senior Java Engineer",
                  "jobDescription": "Java Spring Boot Kafka PostgreSQL Docker",
                  "resumeSnapshot": "Java Spring Boot PostgreSQL Docker Kubernetes"
                }
                """;
        MvcResult createResult = mockMvc.perform(post("/api/v1/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.companyName").value("Stripe"))
                .andReturn();

        String appId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asText();

        // Analyze match
        mockMvc.perform(post("/api/v1/applications/{id}/analyze", appId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matchScore").value(83))
                .andExpect(jsonPath("$.missingSkills[0]").value("kafka"));

        // Update status
        mockMvc.perform(patch("/api/v1/applications/{id}/status", appId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INTERVIEW_SCHEDULED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INTERVIEW_SCHEDULED"));

        // Dashboard stats single aggregate query
        mockMvc.perform(get("/api/v1/dashboard/stats")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.interviewScheduled").value(1))
                .andExpect(jsonPath("$.avgMatchScore").value(83.0))
                .andExpect(jsonPath("$.appliedThisWeek").value(1));
    }
}
