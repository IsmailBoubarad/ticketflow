package com.ticketflow.assistant.api;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
class HttpClientsConfig {

    /**
     * "@LoadBalanced" : l'adresse http://event-service est résolue par Eureka, comme pour Feign.
     * defaultCandidate = false : ce builder n'est injecté que là où @LoadBalanced est demandé. Sinon Spring AI
     * le prendrait aussi pour appeler Ollama, et "localhost" serait cherché dans Eureka.
     */
    @Bean(defaultCandidate = false)
    @LoadBalanced
    RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }
}
