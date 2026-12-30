package com.ticketflow.assistant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** L'API de l'assistant. Le modèle est remplacé par un faux : on teste le code qui l'entoure. */
@SpringBootTest
@AutoConfigureMockMvc
class AssistantControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    AssistantService assistant;

    /** Un utilisateur connecté : l'identité est le "sub" du jeton. */
    private static RequestPostProcessor as(String sub) {
        return jwt().jwt(j -> j.subject(sub));
    }

    private ResultActions chat(String sub, String message) throws Exception {
        return mvc.perform(post("/api/assistant/chat").with(as(sub))
                .contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"" + message + "\"}"));
    }

    @Test
    void requiresAToken() throws Exception {
        mvc.perform(post("/api/assistant/chat")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"salut\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void answersAndUsesTheIdentityOfTheToken() throws Exception {
        when(assistant.chat(argThat((Jwt j) -> j != null && "sub-ok".equals(j.getSubject())), eq("salut")))
                .thenReturn("Bonjour !");
        chat("sub-ok", "salut")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("Bonjour !"));
    }

    @Test
    void rejectsBlankAndTooLongMessages() throws Exception {
        chat("sub-400a", " ").andExpect(status().isBadRequest());
        chat("sub-400b", "x".repeat(101)).andExpect(status().isBadRequest()); // la limite de test est 100
    }

    @Test
    void limitsTheNumberOfQuestionsPerUser() throws Exception {
        when(assistant.chat(any(Jwt.class), any())).thenReturn("ok");
        for (int i = 0; i < 3; i++) { // la limite de test est 3 par minute
            chat("sub-greedy", "salut").andExpect(status().isOk());
        }
        chat("sub-greedy", "salut").andExpect(status().isTooManyRequests());
        chat("sub-calm", "salut").andExpect(status().isOk()); // un autre utilisateur n'est pas affecté
    }

    @Test
    void forgetsTheMemoryOfTheCaller() throws Exception {
        mvc.perform(delete("/api/assistant/conversation").with(as("sub-forget")))
                .andExpect(status().isNoContent());
        verify(assistant).forget(any(Jwt.class));
    }

    @Test
    void routesWithoutAnExplicitRuleAreDenied() throws Exception {
        mvc.perform(post("/api/other").with(as("sub-x"))).andExpect(status().isForbidden());
    }
}
