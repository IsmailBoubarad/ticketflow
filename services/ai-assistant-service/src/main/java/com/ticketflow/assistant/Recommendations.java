package com.ticketflow.assistant;

import java.util.List;

/** Forme de la réponse « recommandations » : ce que le modèle doit remplir. */
public record Recommendations(List<Pick> picks) {

    /** Un événement conseillé, avec la raison en une phrase. */
    public record Pick(Long eventId, String title, String reason) {}
}
