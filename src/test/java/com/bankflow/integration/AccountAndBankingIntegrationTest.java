package com.bankflow.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AccountAndBankingIntegrationTest extends BaseIntegrationTest {

    @Test
    void fullBankingLifecycleWithIdempotencyNotificationsAndClose() throws Exception {
        String aliceToken = registerAndLogin("Alice", "alice@example.com", "Pass1234!");
        String bobToken = registerAndLogin("Bob", "bob@example.com", "Pass1234!");

        long aliceAcc = createAccount(aliceToken);
        long bobAcc = createAccount(bobToken);

        // Deposit into Alice's account
        mvc.perform(post("/api/accounts/{id}/deposits", aliceAcc)
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("amount", 1000.00))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("DEPOSIT"))
                .andExpect(jsonPath("$.amount").value(1000.0));

        // Withdraw from Alice's account
        mvc.perform(post("/api/accounts/{id}/withdrawals", aliceAcc)
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("amount", 150.00))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("WITHDRAWAL"));

        // Transfer from Alice to Bob with Idempotency-Key
        MvcResult txResult = mvc.perform(post("/api/transfers")
                        .header("Authorization", "Bearer " + aliceToken)
                        .header("Idempotency-Key", "tx-key-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "sourceId", aliceAcc,
                                "destinationId", bobAcc,
                                "amount", 250.00))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("TRANSFER"))
                .andReturn();

        String txRef = json.readTree(txResult.getResponse().getContentAsString()).get("reference").asText();

        // Idempotent replay returns same reference without double-debiting
        mvc.perform(post("/api/transfers")
                        .header("Authorization", "Bearer " + aliceToken)
                        .header("Idempotency-Key", "tx-key-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "sourceId", aliceAcc,
                                "destinationId", bobAcc,
                                "amount", 250.00))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reference").value(txRef));

        // Reusing Idempotency-Key with different payload returns 409 Conflict
        mvc.perform(post("/api/transfers")
                        .header("Authorization", "Bearer " + aliceToken)
                        .header("Idempotency-Key", "tx-key-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "sourceId", aliceAcc,
                                "destinationId", bobAcc,
                                "amount", 300.00))))
                .andExpect(status().isConflict());

        // Check balances: Alice = 1000 - 150 - 250 = 600, Bob = 250
        mvc.perform(get("/api/accounts/{id}/balance", aliceAcc)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(600.0))
                .andExpect(jsonPath("$.currency").value("TND"));

        mvc.perform(get("/api/accounts/{id}/balance", bobAcc)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(250.0));

        // History, transaction lookup by reference, and statistics
        mvc.perform(get("/api/accounts/{id}/transactions", aliceAcc)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));

        mvc.perform(get("/api/transactions/{ref}", txRef)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reference").value(txRef));

        mvc.perform(get("/api/accounts/{id}/statistics", aliceAcc)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operationCount").value(3))
                .andExpect(jsonPath("$.incoming").value(1000.0))
                .andExpect(jsonPath("$.outgoing").value(400.0));

        // Notifications committed AFTER_COMMIT: Alice got 3 (deposit, withdrawal, transfer sent), Bob got 1 (transfer received)
        MvcResult bobNotifs = mvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].read").value(false))
                .andReturn();

        long notifId = json.readTree(bobNotifs.getResponse().getContentAsString()).get(0).get("id").asLong();

        mvc.perform(patch("/api/notifications/{id}/read", notifId)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read").value(true));

        // Cannot close funded account
        mvc.perform(patch("/api/accounts/{id}/close", bobAcc)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isConflict());

        // Withdraw remaining balance and close Bob's account
        mvc.perform(post("/api/accounts/{id}/withdrawals", bobAcc)
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("amount", 250.00))))
                .andExpect(status().isCreated());

        mvc.perform(patch("/api/accounts/{id}/close", bobAcc)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    void enforcesOwnershipAndAdminOnlyLimits() throws Exception {
        String aliceToken = registerAndLogin("Alice", "alice2@example.com", "Pass1234!");
        String bobToken = registerAndLogin("Bob", "bob2@example.com", "Pass1234!");
        String adminToken = registerAdminAndLogin("Admin", "admin2@example.com", "Pass1234!");

        long aliceAcc = createAccount(aliceToken);

        mvc.perform(get("/api/accounts/{id}", aliceAcc)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/accounts/{id}/deposits", aliceAcc)
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("amount", 10.00))))
                .andExpect(status().isForbidden());

        mvc.perform(put("/api/accounts/{id}/limits", aliceAcc)
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "withdrawalLimit", 2000.00,
                                "transferLimit", 9000.00))))
                .andExpect(status().isForbidden());

        mvc.perform(put("/api/accounts/{id}/limits", aliceAcc)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "withdrawalLimit", 2000.00,
                                "transferLimit", 9000.00))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.withdrawalLimit").value(2000.0))
                .andExpect(jsonPath("$.transferLimit").value(9000.0));

        mvc.perform(get("/api/accounts/{id}/limits", aliceAcc)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.withdrawalLimit").value(2000.0))
                .andExpect(jsonPath("$.transferLimit").value(9000.0));
    }
}
