package com.bankflow.integration;

import com.bankflow.model.AppUser;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthControllerIntegrationTest extends BaseIntegrationTest {

    @Test
    void registerNormalizesEmailAndRejectsDuplicatesAndInvalidPayload() throws Exception {
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "fullName", "Alice Demo",
                                "email", "  Alice.Demo@Example.COM ",
                                "password", "StrongPass1!"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("alice.demo@example.com"))
                .andExpect(jsonPath("$.role").value("CLIENT"));

        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "fullName", "Alice Two",
                                "email", "alice.demo@example.com",
                                "password", "StrongPass1!"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Email already registered"));

        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "fullName", "",
                                "email", "not-an-email",
                                "password", "short"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation failed"))
                .andExpect(jsonPath("$.fields", hasItem(org.hamcrest.Matchers.containsString("password"))));
    }

    @Test
    void loginRejectsWrongPasswordAndDisabledUsers() throws Exception {
        registerAndLogin("Bob User", "bob@example.com", "Secret123!");

        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "email", "bob@example.com",
                                "password", "WrongPass1!"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Invalid credentials"));

        AppUser bob = users.findByEmail("bob@example.com").orElseThrow();
        bob.enabled = false;
        users.save(bob);

        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "email", "bob@example.com",
                                "password", "Secret123!"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void profileAndPasswordEndpointsRequireAuthAndUpdateUser() throws Exception {
        mvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());

        String token = registerAndLogin("Clara User", "clara@example.com", "OldPass123!");

        mvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Clara User"));

        mvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("fullName", "Clara Updated"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Clara Updated"));

        mvc.perform(put("/api/users/me/password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "currentPassword", "WrongCurrent",
                                "newPassword", "NewPass123!"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Incorrect current password"));

        mvc.perform(put("/api/users/me/password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "currentPassword", "OldPass123!",
                                "newPassword", "NewPass123!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Password updated"));

        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "email", "clara@example.com",
                                "password", "NewPass123!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken", notNullValue()));
    }
}
