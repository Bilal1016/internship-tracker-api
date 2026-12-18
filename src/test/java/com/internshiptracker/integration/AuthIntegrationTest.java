package com.internshiptracker.integration;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.hamcrest.Matchers.emptyString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthIntegrationTest extends IntegrationTestSupport {

    @Test
    void registerLoginAndFetchCurrentUser() throws Exception {
        perform(post("/api/auth/register"), null,
                Map.of("email", "Mehmet@Example.com", "password", "password123", "fullName", "Mehmet Demir"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.accessToken", not(emptyString())))
                .andExpect(jsonPath("$.user.email").value("mehmet@example.com"));

        String loginBody = perform(post("/api/auth/login"), null,
                Map.of("email", "MEHMET@example.com", "password", "password123"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(loginBody).get("accessToken").asText();

        perform(get("/api/auth/me"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Mehmet Demir"));
    }

    @Test
    void duplicateEmailIsRejected() throws Exception {
        Map<String, String> body = Map.of("email", "dup@example.com", "password", "password123", "fullName", "A");
        perform(post("/api/auth/register"), null, body).andExpect(status().isCreated());

        perform(post("/api/auth/register"), null, body)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Email is already registered"));
    }

    @Test
    void wrongPasswordReturns401() throws Exception {
        perform(post("/api/auth/register"), null,
                Map.of("email", "zeynep@example.com", "password", "password123", "fullName", "Zeynep"))
                .andExpect(status().isCreated());

        perform(post("/api/auth/login"), null, Map.of("email", "zeynep@example.com", "password", "wrong-pass"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void invalidRegistrationReturnsFieldErrors() throws Exception {
        perform(post("/api/auth/register"), null,
                Map.of("email", "not-an-email", "password", "short", "fullName", ""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists());
    }

    @Test
    void protectedEndpointsRequireValidToken() throws Exception {
        perform(get("/api/applications"), null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        perform(get("/api/applications"), "not.a.valid.token")
                .andExpect(status().isUnauthorized());
    }

    @Test
    void healthAndApiDocsArePublic() throws Exception {
        perform(get("/actuator/health"), null).andExpect(status().isOk());
        perform(get("/v3/api-docs"), null).andExpect(status().isOk());
    }
}
