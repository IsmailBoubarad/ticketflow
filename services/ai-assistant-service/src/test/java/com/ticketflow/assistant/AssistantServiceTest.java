package com.ticketflow.assistant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.ticketflow.assistant.api.TicketflowApi;
import com.ticketflow.assistant.api.TicketflowApi.EventDto;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** Le vrai AssistantService, avec un faux modèle qui note tout ce qu'on lui envoie. */
@SpringBootTest
class AssistantServiceTest {

    @Autowired
    AssistantService assistant;

    @MockitoBean
    ChatModel model;

    @MockitoBean
    TicketflowApi api;

    private final List<String> sent = new ArrayList<>();
    private String reply = "ok";

    @BeforeEach
    void setUp() {
        when(model.getOptions()).thenReturn(ChatOptions.builder().build());
        when(model.call(any(Prompt.class))).thenAnswer(call -> {
            sent.add(call.getArgument(0, Prompt.class).getContents());
            return new ChatResponse(List.of(new Generation(new AssistantMessage(reply))));
        });
    }

    private static Jwt user(String sub) {
        return Jwt.withTokenValue("SECRET-TOKEN-" + sub).header("alg", "none").subject(sub).build();
    }

    @Test
    void memoryIsSeparatedByUserAndCanBeForgotten() {
        assistant.chat(user("salma"), "mon numéro est 42 {accolades}");
        assistant.chat(user("youssef"), "quel est mon numéro ?");
        assertThat(sent.getLast()).doesNotContain("42");

        assistant.chat(user("salma"), "quel est mon numéro ?");
        assertThat(sent.getLast()).contains("42");

        assistant.forget(user("salma"));
        assistant.chat(user("salma"), "quel est mon numéro ?");
        assertThat(sent.getLast()).doesNotContain("42");

        assertThat(sent).noneMatch(prompt -> prompt.contains("SECRET-TOKEN")); // le jeton ne part jamais au modèle
    }

    @Test
    void inventedEventsAreRemovedFromRecommendations() {
        when(api.publishedEvents(any())).thenReturn(List.of(
                new EventDto(1L, "Jazz", "", "Rabat", Instant.now().plusSeconds(86400), BigDecimal.TEN, 10, "PUBLISHED")));
        reply = """
                {"picks":[{"eventId":1,"title":"Faux titre","reason":"r"},{"eventId":1,"title":"Doublon","reason":"r"},{"eventId":999,"title":"Inventé","reason":"r"}]}
                """;

        assertThat(assistant.recommend(user("reco"), "du {jazz}").picks())
                .containsExactly(new Recommendations.Pick(1L, "Jazz", "r"));
        assertThat(sent.getLast()).contains("du {jazz}").contains("Rabat");
    }

    @Test
    void providerFailureIsHiddenBehindAGenericMessage() {
        when(model.call(any(Prompt.class))).thenThrow(new IllegalStateException("api-key=XYZ refused"));

        assertThatThrownBy(() -> assistant.chat(user("down"), "salut"))
                .isInstanceOf(AssistantService.AssistantUnavailableException.class)
                .hasMessageNotContaining("XYZ");
    }
}
