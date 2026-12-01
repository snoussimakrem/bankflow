package com.bankflow.integration;

import com.bankflow.model.AppUser;
import com.bankflow.model.Enums;
import com.bankflow.repo.AccountRepository;
import com.bankflow.repo.AuditRepository;
import com.bankflow.repo.BeneficiaryRepository;
import com.bankflow.repo.EntryRepository;
import com.bankflow.repo.IdempotencyRepository;
import com.bankflow.repo.NotificationRepository;
import com.bankflow.repo.OperationRepository;
import com.bankflow.repo.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class BaseIntegrationTest {

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper json;

    @Autowired
    protected UserRepository users;

    @Autowired
    protected AccountRepository accounts;

    @Autowired
    protected OperationRepository operations;

    @Autowired
    protected EntryRepository entries;

    @Autowired
    protected IdempotencyRepository idempotency;

    @Autowired
    protected BeneficiaryRepository beneficiaries;

    @Autowired
    protected NotificationRepository notifications;

    @Autowired
    protected AuditRepository audits;

    @BeforeEach
    void cleanDatabase() {
        entries.deleteAllInBatch();
        idempotency.deleteAllInBatch();
        operations.deleteAllInBatch();
        beneficiaries.deleteAllInBatch();
        notifications.deleteAllInBatch();
        audits.deleteAllInBatch();
        accounts.deleteAllInBatch();
        users.deleteAllInBatch();
    }

    protected String registerAndLogin(String fullName, String email, String password) throws Exception {
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "fullName", fullName,
                                "email", email,
                                "password", password))))
                .andExpect(status().isCreated());

        return login(email, password);
    }

    protected String login(String email, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "email", email,
                                "password", password))))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = json.readTree(result.getResponse().getContentAsString());
        return body.get("accessToken").asText();
    }

    protected String registerAdminAndLogin(String fullName, String email, String password) throws Exception {
        String token = registerAndLogin(fullName, email, password);
        AppUser u = users.findByEmail(email.toLowerCase()).orElseThrow();
        u.role = Enums.Role.ADMIN;
        users.save(u);
        return token;
    }

    protected long createAccount(String token) throws Exception {
        MvcResult result = mvc.perform(post("/api/accounts")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andReturn();

        return json.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
