package com.ticketflow.assistant.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/** Appels HTTP vers TicketFlow, toujours avec le jeton de l'utilisateur. Lecture seule : que des GET. */
@Component
public class TicketflowApi {

    /** Ce qu'on lit : les champs inconnus sont ignorés, pour ne pas casser si un service évolue. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EventDto(Long id, String title, String description, String venue, Instant startsAt,
                           BigDecimal price, int capacity, String status) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AvailabilityDto(Long eventId, int capacity, int held, int remaining) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record BookingDto(Long id, Long eventId, String eventTitle, int quantity, BigDecimal totalPrice,
                             String status, Instant createdAt) {}

    /** Erreur sans détail technique : son message peut être lu par le modèle. */
    public static class TicketflowException extends RuntimeException {
        public TicketflowException(String message) {
            super(message);
        }
    }

    private final RestClient events;
    private final RestClient bookings;

    public TicketflowApi(@LoadBalanced RestClient.Builder builder) {
        this.events = builder.clone().baseUrl("http://event-service").build();
        this.bookings = builder.clone().baseUrl("http://booking-service").build();
    }

    public List<EventDto> publishedEvents(String authorization) {
        return get(events, "/api/events", authorization, new ParameterizedTypeReference<List<EventDto>>() {});
    }

    public AvailabilityDto availability(Long eventId, String authorization) {
        return get(bookings, "/api/bookings/events/" + eventId + "/availability", authorization,
                new ParameterizedTypeReference<AvailabilityDto>() {});
    }

    /** Le serveur ne renvoie que les réservations du propriétaire du jeton (comparaison sur "sub"). */
    public List<BookingDto> myBookings(String authorization) {
        return get(bookings, "/api/bookings", authorization, new ParameterizedTypeReference<List<BookingDto>>() {});
    }

    private <T> T get(RestClient client, String uri, String authorization, ParameterizedTypeReference<T> type) {
        try {
            return client.get().uri(uri).header(HttpHeaders.AUTHORIZATION, authorization).retrieve().body(type);
        } catch (RestClientResponseException e) {
            throw new TicketflowException(
                    "TicketFlow a refusé ou échoué la demande (HTTP " + e.getStatusCode().value() + ")");
        } catch (ResourceAccessException e) {
            throw new TicketflowException("TicketFlow est momentanément injoignable");
        }
    }
}
