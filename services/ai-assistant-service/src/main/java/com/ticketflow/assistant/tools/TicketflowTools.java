package com.ticketflow.assistant.tools;

import com.ticketflow.assistant.api.TicketflowApi;
import com.ticketflow.assistant.api.TicketflowApi.TicketflowException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

/** Les outils que le modèle peut demander. TOUS en lecture seule. */
@Component
public class TicketflowTools {

    /** Clés du ToolContext : renseignées par AssistantService, jamais vues par le modèle. */
    public static final String AUTHORIZATION = "authorization";
    public static final String SUBJECT = "sub";

    private static final Logger log = LoggerFactory.getLogger(TicketflowTools.class);
    private static final int MAX_RESULTS = 10;
    private static final int MAX_DESCRIPTION = 200;

    public record EventView(Long id, String title, String venue, Instant startsAt, BigDecimal price,
                            String description) {}

    public record AvailabilityView(Long eventId, int capacity, int remaining) {}

    public record BookingView(Long id, Long eventId, String eventTitle, int quantity, BigDecimal totalPrice,
                              String status, Instant createdAt) {}

    private final TicketflowApi api;
    private final Clock clock;

    TicketflowTools(TicketflowApi api, Clock clock) {
        this.api = api;
        this.clock = clock;
    }

    @Tool(description = "Liste les événements publiés à venir que l'on peut réserver : identifiant, titre, lieu, "
            + "date de début (UTC), prix unitaire, description courte. Le mot-clé est facultatif.")
    public List<EventView> searchEvents(
            @ToolParam(description = "Mot-clé cherché dans le titre, le lieu ou la description", required = false)
            String keyword,
            ToolContext context) {
        audit("searchEvents", context);
        String kw = keyword == null ? "" : keyword.toLowerCase(Locale.ROOT).trim();
        Instant now = clock.instant();
        return api.publishedEvents(bearer(context)).stream()
                .filter(e -> e.startsAt() != null && e.startsAt().isAfter(now))
                .filter(e -> kw.isEmpty() || matches(e, kw))
                .sorted(Comparator.comparing(TicketflowApi.EventDto::startsAt))
                .limit(MAX_RESULTS)
                .map(e -> new EventView(e.id(), e.title(), e.venue(), e.startsAt(), e.price(),
                        shorten(e.description())))
                .toList();
    }

    @Tool(description = "Donne la capacité et le nombre de places restantes d'un événement, "
            + "à partir de son identifiant.")
    public AvailabilityView eventAvailability(
            @ToolParam(description = "Identifiant numérique de l'événement, obtenu avec searchEvents") Long eventId,
            ToolContext context) {
        audit("eventAvailability", context);
        var a = api.availability(eventId, bearer(context));
        return new AvailabilityView(a.eventId(), a.capacity(), a.remaining());
    }

    @Tool(description = "Liste les réservations de l'utilisateur connecté (jamais celles d'une autre personne) : "
            + "événement, nombre de places, montant, statut.")
    public List<BookingView> myBookings(ToolContext context) {
        audit("myBookings", context);
        return api.myBookings(bearer(context)).stream()
                .limit(MAX_RESULTS * 2)
                .map(b -> new BookingView(b.id(), b.eventId(), b.eventTitle(), b.quantity(), b.totalPrice(),
                        b.status(), b.createdAt()))
                .toList();
    }

    /** Le jeton vient du ToolContext : pas de contexte de thread, pas de valeur envoyée par le modèle. */
    private static String bearer(ToolContext context) {
        Object value = context.getContext().get(AUTHORIZATION);
        if (value instanceof String s && !s.isBlank()) {
            return s;
        }
        throw new TicketflowException("Utilisateur non authentifié");
    }

    /** Piste d'audit : quel outil, pour quel utilisateur. Jamais le contenu des réponses. */
    private static void audit(String tool, ToolContext context) {
        log.info("tool={} sub={}", tool, context.getContext().get(SUBJECT));
    }

    private static boolean matches(TicketflowApi.EventDto e, String kw) {
        return contains(e.title(), kw) || contains(e.venue(), kw) || contains(e.description(), kw);
    }

    private static boolean contains(String text, String kw) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(kw);
    }

    /** Limite la taille (coût, risque d'injection) et supprime les retours à la ligne. */
    private static String shorten(String text) {
        if (text == null) {
            return "";
        }
        String flat = text.replaceAll("\\s+", " ").trim();
        return flat.length() <= MAX_DESCRIPTION ? flat : flat.substring(0, MAX_DESCRIPTION) + "...";
    }
}
