package com.bankflow.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AccountAndBankingIntegrationTest extends BaseIntegrationTest {

    @Test
    void fullBankingLifecycleDepositWithdrawTransferHistoryAndClose() throws Exception {
        String aliceToken = registerAndLogin("Alice", "alice@example.com", "Pass1234!");
        String bobToken = registerAndLogin("Bob", "bob@example.com", "Pass1234!");

        long aliceAcc = createAccount(aliceToken);
        long bobAcc = createAccount(bobToken);

        mvc.perform(post("/api/accounts/{id}/deposits", aliceAcc)
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("amount", 1000.00))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("DEPOSIT"))
                .andExpect(jsonPath("$.amount").value(1000.0));

        mvc.perform(post("/api/accounts/{id}/withdrawals", aliceAcc)
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("amount", 150.00))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("WITHDRAWAL"));

        mvc.perform(post("/api/transfers")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "sourceId", aliceAcc,
                                "destinationId", bobAcc,
                                "amount", 250.00))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("TRANSFER"));

        mvc.perform(get("/api/accounts/{id}", aliceAcc)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(600.0))
                .andExpect(jsonPath("$.currency").value("TND"));

        mvc.perform(get("/api/accounts/{id}", bobAcc)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(250.0));

        mvc.perform(get("/api/accounts/{id}/transactions", aliceAcc)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));

        mvc.perform(patch("/api/accounts/{id}/close", bobAcc)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isConflict());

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
    void enforcesOwnershipOnAccountsAndOperations() throws Exception {
        String aliceToken = registerAndLogin("Alice", "alice2@example.com", "Pass1234!");
        String bobToken = registerAndLogin("Bob", "bob2@example.com", "Pass1234!");

        long aliceAcc = createAccount(aliceToken);

        mvc.perform(get("/api/accounts/{id}", aliceAcc)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/accounts/{id}/deposits", aliceAcc)
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("amount", 10.00))))
                .andExpect(status().isForbidden());
    }
}
