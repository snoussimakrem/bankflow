package com.bankflow.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BeneficiaryControllerIntegrationTest extends BaseIntegrationTest {

    @Test
    void crudBeneficiariesAndRejectDuplicatesAndInactiveTargets() throws Exception {
        String aliceToken = registerAndLogin("Alice", "alice.b@example.com", "Pass1234!");
        String bobToken = registerAndLogin("Bob", "bob.b@example.com", "Pass1234!");

        long bobActiveAcc = createAccount(bobToken);
        long bobClosedAcc = createAccount(bobToken);
        mvc.perform(patch("/api/accounts/{id}/close", bobClosedAcc)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk());

        // Inactive target account rejected
        mvc.perform(post("/api/beneficiaries")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "targetAccountId", bobClosedAcc,
                                "nickname", "Closed Bob"))))
                .andExpect(status().isConflict());

        // Create beneficiary
        MvcResult created = mvc.perform(post("/api/beneficiaries")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "targetAccountId", bobActiveAcc,
                                "nickname", "Bob Main"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nickname").value("Bob Main"))
                .andExpect(jsonPath("$.targetAccountId").value((int) bobActiveAcc))
                .andReturn();

        long beneficiaryId = json.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // Duplicate beneficiary rejected
        mvc.perform(post("/api/beneficiaries")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "targetAccountId", bobActiveAcc,
                                "nickname", "Bob Duplicate"))))
                .andExpect(status().isConflict());

        // List
        mvc.perform(get("/api/beneficiaries")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // Another user cannot edit/delete Alice's beneficiary
        mvc.perform(delete("/api/beneficiaries/{id}", beneficiaryId)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isNotFound());

        // Edit
        mvc.perform(put("/api/beneficiaries/{id}", beneficiaryId)
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "targetAccountId", bobActiveAcc,
                                "nickname", "Bob Renamed"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("Bob Renamed"));

        // Delete
        mvc.perform(delete("/api/beneficiaries/{id}", beneficiaryId)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/beneficiaries")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }
}
