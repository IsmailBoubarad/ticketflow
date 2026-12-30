package com.ticketflow.assistant;

import com.ticketflow.assistant.security.RateLimiter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/assistant")
class AssistantController {

    record ChatRequest(@NotBlank String message) {}

    record ChatReply(String answer) {}

    record RecommendRequest(@NotBlank String wish) {}

    private final AssistantService assistant;
    private final RateLimiter limiter;
    private final int maxLength;

    AssistantController(AssistantService assistant, RateLimiter limiter,
                        @Value("${ticketflow.assistant.max-message-length:500}") int maxLength) {
        this.assistant = assistant;
        this.limiter = limiter;
        this.maxLength = maxLength;
    }

    /** Conversation : l'identité vient du jeton ("sub"), jamais du corps de la requête. */
    @PostMapping("/chat")
    ChatReply chat(@Valid @RequestBody ChatRequest request, @AuthenticationPrincipal Jwt jwt) {
        limiter.check(jwt.getSubject());
        checkLength(request.message());
        return new ChatReply(assistant.chat(jwt, request.message()));
    }

    /** Sortie structurée : une liste d'événements vérifiés, pas du texte libre. */
    @PostMapping("/recommendations")
    Recommendations recommend(@Valid @RequestBody RecommendRequest request, @AuthenticationPrincipal Jwt jwt) {
        limiter.check(jwt.getSubject());
        checkLength(request.wish());
        return assistant.recommend(jwt, request.wish());
    }

    /** Efface la mémoire de l'utilisateur connecté, et seulement la sienne. */
    @DeleteMapping("/conversation")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void forget(@AuthenticationPrincipal Jwt jwt) {
        assistant.forget(jwt);
    }

    private void checkLength(String text) {
        if (text.length() > maxLength) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Message trop long (maximum " + maxLength + " caractères)");
        }
    }
}
