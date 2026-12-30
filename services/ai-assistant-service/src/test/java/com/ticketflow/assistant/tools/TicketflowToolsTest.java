package com.ticketflow.assistant.tools;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.ticketflow.assistant.api.TicketflowApi;
import com.ticketflow.assistant.api.TicketflowApi.TicketflowException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** Les outils parlent à un FAUX TicketFlow : aucun réseau, aucun modèle. */
class TicketflowToolsTest {

    private static final String EVENTS = """
            [
              {"id":3,"title":"Théâtre","description":"Une pièce","venue":"Rabat",
               "startsAt":"2027-02-01T20:00:00Z","price":80,"capacity":50,"status":"PUBLISHED"},
              {"id":1,"title":"Soirée Jazz","description":"Un concert\\ndans la nuit","venue":"Casablanca",
               "startsAt":"2027-01-10T20:00:00Z","price":150,"capacity":100,"status":"PUBLISHED"},
              {"id":2,"title":"Concert passé","description":"déjà fini","venue":"Rabat",
               "startsAt":"2026-01-01T20:00:00Z","price":50,"capacity":10,"status":"PUBLISHED"}
            ]
            """;

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-22T10:00:00Z"), ZoneOffset.UTC);
    private MockRestServiceServer server;
    private TicketflowTools tools;

    private static ToolContext as(String authorization) {
        return new ToolContext(Map.of(TicketflowTools.AUTHORIZATION, authorization, TicketflowTools.SUBJECT, "sub-1"));
    }

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        tools = new TicketflowTools(new TicketflowApi(builder), clock);
    }

    @Test
    void keepsOnlyUpcomingEventsSortedByDate() {
        server.expect(requestTo("http://event-service/api/events"))
                .andExpect(header("Authorization", "Bearer abc")) // le jeton de l'utilisateur est transmis
                .andRespond(withSuccess(EVENTS, MediaType.APPLICATION_JSON));

        var result = tools.searchEvents(null, as("Bearer abc"));

        assertThat(result).extracting(TicketflowTools.EventView::id).containsExactly(1L, 3L); // 2 est passé
        server.verify();
    }

    @Test
    void filtersByKeywordAndFlattensTheDescription() {
        server.expect(requestTo("http://event-service/api/events"))
                .andRespond(withSuccess(EVENTS, MediaType.APPLICATION_JSON));

        var result = tools.searchEvents("JAZZ", as("Bearer abc"));

        assertThat(result).hasSize(1);
        assertThat(result.get(0).description()).isEqualTo("Un concert dans la nuit"); // plus de retour à la ligne
    }

    @Test
    void refusesToRunWithoutAToken() {
        assertThatThrownBy(() -> tools.searchEvents(null, new ToolContext(Map.of())))
                .isInstanceOf(TicketflowException.class);
        server.verify(); // et aucun appel HTTP n'est parti
    }

    @Test
    void errorMessageNeverContainsTheResponseBody() {
        server.expect(requestTo("http://booking-service/api/bookings"))
                .andRespond(withStatus(HttpStatus.FORBIDDEN).body("SECRET-DETAIL").contentType(MediaType.TEXT_PLAIN));

        assertThatThrownBy(() -> tools.myBookings(as("Bearer abc")))
                .isInstanceOf(TicketflowException.class)
                .hasMessageContaining("403")
                .hasMessageNotContaining("SECRET-DETAIL");
    }
}
