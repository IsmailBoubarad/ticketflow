package com.ticketflow.eventservice;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EventControllerTest {

    @Autowired
    MockMvc mvc;

    @Test
    void createThenGet() throws Exception {
        mvc.perform(post("/api/events").with(organizer()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Jazz Night","venue":"Rabat","date":"2030-01-01T20:00:00","capacity":100}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists());

        mvc.perform(get("/api/events/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Jazz Night"));
    }

    @Test
    void unknownEventIs404() throws Exception {
        mvc.perform(get("/api/events/999")).andExpect(status().isNotFound());
    }

    @Test
    void onlyOrganizersCreateEventsAndDraftsStayHidden() throws Exception {
        String draft = """
                {"title":"Secret","venue":"Fes","date":"2030-01-01T20:00:00","capacity":10,"status":"DRAFT"}
                """;
        mvc.perform(post("/api/events").contentType(MediaType.APPLICATION_JSON).content(draft))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/events").with(jwt()).contentType(MediaType.APPLICATION_JSON).content(draft))
                .andExpect(status().isForbidden());
        String location = mvc.perform(post("/api/events").with(organizer())
                        .contentType(MediaType.APPLICATION_JSON).content(draft))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
        mvc.perform(get(location)).andExpect(status().isNotFound());
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor organizer() {
        return jwt().authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ORGANIZER"));
    }
}
