package com.ticketflow.assistant;

import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class MemoryConfig {

    /** Fenêtre glissante : seuls les N derniers messages sont renvoyés au modèle (coût et pertinence). */
    @Bean
    ChatMemory chatMemory(@Value("${ticketflow.assistant.memory-messages:10}") int maxMessages) {
        return MessageWindowChatMemory.builder().maxMessages(maxMessages).build();
    }
}
