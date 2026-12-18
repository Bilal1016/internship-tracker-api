package com.internshiptracker.integration;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApplicationFlowIntegrationTest extends IntegrationTestSupport {

    @Test
    void fullApplicationLifecycle() throws Exception {
        String token = registerAndGetToken();
        long companyId = createCompany(token, "Trendyol");

        String created = perform(post("/api/applications"), token, Map.of(
                "companyId", companyId,
                "jobTitle", "Backend Intern",
                "followUpDate", LocalDate.now().plusDays(3).toString()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/applications/")))
                .andExpect(jsonPath("$.status").value("APPLIED"))
                .andExpect(jsonPath("$.companyName").value("Trendyol"))
                .andExpect(jsonPath("$.appliedDate").value(LocalDate.now().toString()))
                .andExpect(jsonPath("$.allowedNextStatuses", containsInAnyOrder(
                        "INTERVIEW", "OFFER", "REJECTED", "WITHDRAWN")))
                .andReturn().getResponse().getContentAsString();
        long appId = objectMapper.readTree(created).get("id").asLong();

        perform(patch("/api/applications/{id}/status", appId), token,
                Map.of("status", "INTERVIEW", "note", "Technical interview on Monday"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INTERVIEW"));

        perform(patch("/api/applications/{id}/status", appId), token, Map.of("status", "OFFER"))
                .andExpect(status().isOk());

        // OFFER -> REJECTED is not a valid transition
        perform(patch("/api/applications/{id}/status", appId), token, Map.of("status", "REJECTED"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message", containsString("Cannot move an application from OFFER")));

        perform(get("/api/applications/{id}/history", appId), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].toStatus").value("APPLIED"))
                .andExpect(jsonPath("$[1].note").value("Technical interview on Monday"))
                .andExpect(jsonPath("$[2].toStatus").value("OFFER"));

        perform(get("/api/stats"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalApplications").value(1))
                .andExpect(jsonPath("$.byStatus.OFFER").value(1))
                .andExpect(jsonPath("$.responseRate").value(100.0))
                .andExpect(jsonPath("$.interviewRate").value(100.0))
                .andExpect(jsonPath("$.upcomingFollowUps").value(1));
    }

    @Test
    void searchFiltersByStatusTextAndPaginates() throws Exception {
        String token = registerAndGetToken();
        long aselsan = createCompany(token, "Aselsan");
        long getir = createCompany(token, "Getir");
        createApplication(token, aselsan, "Embedded Software Intern");
        createApplication(token, aselsan, "Java Backend Intern");
        long getirApp = createApplication(token, getir, "Mobile Intern");
        perform(patch("/api/applications/{id}/status", getirApp), token, Map.of("status", "INTERVIEW"))
                .andExpect(status().isOk());

        perform(get("/api/applications").param("q", "backend"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].jobTitle").value("Java Backend Intern"));

        // text search also matches the company name
        perform(get("/api/applications").param("q", "getir"), token)
                .andExpect(jsonPath("$.totalElements").value(1));

        perform(get("/api/applications").param("status", "INTERVIEW"), token)
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].companyName").value("Getir"));

        perform(get("/api/applications").param("companyId", String.valueOf(aselsan)), token)
                .andExpect(jsonPath("$.totalElements").value(2));

        perform(get("/api/applications").param("size", "2").param("page", "1").param("sort", "jobTitle,asc"), token)
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content[0].jobTitle").value("Mobile Intern"));

        perform(get("/api/applications").param("sort", "doesNotExist"), token)
                .andExpect(status().isBadRequest());
    }

    @Test
    void usersCannotSeeOrModifyEachOthersData() throws Exception {
        String alice = registerAndGetToken();
        String bob = registerAndGetToken();
        long aliceCompany = createCompany(alice, "Havelsan");
        long aliceApp = createApplication(alice, aliceCompany, "Intern");

        perform(get("/api/applications/{id}", aliceApp), bob).andExpect(status().isNotFound());
        perform(patch("/api/applications/{id}/status", aliceApp), bob, Map.of("status", "REJECTED"))
                .andExpect(status().isNotFound());
        perform(delete("/api/applications/{id}", aliceApp), bob).andExpect(status().isNotFound());
        perform(get("/api/companies/{id}", aliceCompany), bob).andExpect(status().isNotFound());

        // Bob cannot attach an application to Alice's company either
        perform(post("/api/applications"), bob, Map.of("companyId", aliceCompany, "jobTitle", "Intern"))
                .andExpect(status().isNotFound());

        perform(get("/api/applications"), bob).andExpect(jsonPath("$.totalElements").value(0));
        perform(get("/api/applications/{id}", aliceApp), alice).andExpect(status().isOk());
    }

    @Test
    void companyRulesAreEnforced() throws Exception {
        String token = registerAndGetToken();
        long companyId = createCompany(token, "Turkcell");

        perform(post("/api/companies"), token, Map.of("name", "turkcell"))
                .andExpect(status().isConflict());

        perform(put("/api/companies/{id}", companyId), token,
                Map.of("name", "Turkcell", "location", "İstanbul", "website", "https://www.turkcell.com.tr"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.location").value("İstanbul"));

        long appId = createApplication(token, companyId, "Intern");
        perform(delete("/api/companies/{id}", companyId), token)
                .andExpect(status().isConflict());

        perform(delete("/api/applications/{id}", appId), token).andExpect(status().isNoContent());
        perform(delete("/api/companies/{id}", companyId), token).andExpect(status().isNoContent());
    }

    @Test
    void invalidInputIsRejected() throws Exception {
        String token = registerAndGetToken();
        long companyId = createCompany(token, "Baykar");

        perform(post("/api/applications"), token, Map.of("companyId", companyId, "jobTitle", "Intern",
                "status", "OFFER"))
                .andExpect(status().isUnprocessableEntity());

        perform(post("/api/applications"), token, Map.of("companyId", companyId, "jobTitle", "Intern",
                "status", "NOT_A_STATUS"))
                .andExpect(status().isBadRequest());

        perform(post("/api/applications"), token, Map.of("companyId", companyId, "jobTitle", "",
                "jobUrl", "not a url"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.jobTitle").exists())
                .andExpect(jsonPath("$.fieldErrors.jobUrl").exists());
    }

    @Test
    void followUpsListOnlyActiveApplicationsDueSoon() throws Exception {
        String token = registerAndGetToken();
        long companyId = createCompany(token, "Papara");
        LocalDate today = LocalDate.now();

        perform(post("/api/applications"), token, Map.of("companyId", companyId, "jobTitle", "Due soon",
                "followUpDate", today.plusDays(2).toString())).andExpect(status().isCreated());
        perform(post("/api/applications"), token, Map.of("companyId", companyId, "jobTitle", "Far away",
                "followUpDate", today.plusDays(30).toString())).andExpect(status().isCreated());
        String rejected = perform(post("/api/applications"), token, Map.of("companyId", companyId,
                "jobTitle", "Rejected", "followUpDate", today.plusDays(1).toString()))
                .andReturn().getResponse().getContentAsString();
        perform(patch("/api/applications/{id}/status", objectMapper.readTree(rejected).get("id").asLong()),
                token, Map.of("status", "REJECTED")).andExpect(status().isOk());

        perform(get("/api/applications/follow-ups").param("days", "7"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].jobTitle").value("Due soon"));
    }
}
