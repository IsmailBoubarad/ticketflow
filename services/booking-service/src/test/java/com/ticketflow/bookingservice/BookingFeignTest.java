package com.ticketflow.bookingservice;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Eureka is replaced by the "simple" discovery client: "event-service" is still
 * resolved BY NAME through Spring Cloud LoadBalancer, no URL in @FeignClient.
 */
@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
class BookingFeignTest {

    static final FakeEventService EVENTS;

    static {
        try {
            EVENTS = new FakeEventService();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void eventServiceInstance(DynamicPropertyRegistry r) {
        r.add("spring.cloud.discovery.client.simple.instances.event-service[0].uri", EVENTS::url);
    }

    @AfterAll
    static void stop() {
        EVENTS.stop();
    }

    @Autowired
    MockMvc mvc;

    @Test
    void existingEventCreatesBooking() throws Exception {
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventId\":1,\"customerId\":1,\"quantity\":2}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.eventTitle").value("Concert Gnawa"))
                .andExpect(jsonPath("$.quantity").value(2));
    }

    @Test
    void unknownEventIs404AndNothingIsSaved() throws Exception {
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventId\":999,\"customerId\":1,\"quantity\":2}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Event not found in event-service"));

        mvc.perform(get("/api/bookings"))
                .andExpect(status().isOk());
    }
}
