package com.bankflow.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdminControllerIntegrationTest extends BaseIntegrationTest {

    @Test
    void adminEndpointsEnforceRoleBlockUnblockAndExposeAuditAndStats() throws Exception {
        String clientToken = registerAndLogin("Client", "client.a@example.com", "Pass1234!");
        String adminToken = registerAdminAndLogin("Admin", "admin.a@example.com", "Pass1234!");

        long accId = createAccount(clientToken);

        // Client cannot access /api/admin/**
        mvc.perform(get("/api/admin/statistics")
                        .header("Authorization", "Bearer " + clientToken))
                .andExpect(status().isForbidden());

        mvc.perform(patch("/api/admin/accounts/{id}/block", accId)
                        .header("Authorization", "Bearer " + clientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("reason", "Attempt"))))
                .andExpect(status().isForbidden());

        // Admin blocks account
        mvc.perform(patch("/api/admin/accounts/{id}/block", accId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("reason", "Suspicious activity"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BLOCKED"));

        // Blocked account cannot receive deposits
        mvc.perform(post("/api/accounts/{id}/deposits", accId)
                        .header("Authorization", "Bearer " + clientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("amount", 100.00))))
                .andExpect(status().isConflict());

        // Admin unblocks account
        mvc.perform(patch("/api/admin/accounts/{id}/unblock", accId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // Deposit succeeds once unblocked
        mvc.perform(post("/api/accounts/{id}/deposits", accId)
                        .header("Authorization", "Bearer " + clientToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("amount", 100.00))))
                .andExpect(status().isCreated());

        // Audit logs & global statistics
        mvc.perform(get("/api/admin/audit-logs")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(4))));

        mvc.perform(get("/api/admin/statistics")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountCount").value(1))
                .andExpect(jsonPath("$.operationCount").value(1));
    }
}
