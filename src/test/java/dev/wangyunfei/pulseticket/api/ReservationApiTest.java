package dev.wangyunfei.pulseticket.api;

import com.jayway.jsonpath.JsonPath;
import dev.wangyunfei.pulseticket.event.TicketEventRepository;
import dev.wangyunfei.pulseticket.outbox.OutboxEventRepository;
import dev.wangyunfei.pulseticket.reservation.ReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class ReservationApiTest {
    @Autowired WebApplicationContext context;
    @Autowired TicketEventRepository events;
    @Autowired ReservationRepository reservations;
    @Autowired OutboxEventRepository outbox;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        outbox.deleteAll();
        reservations.deleteAll();
        events.deleteAll();
    }

    @Test
    void authenticatedReservationCanBeReplayedSafelyThroughHttp() throws Exception {
        String loginBody = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"demo123\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(loginBody, "$.accessToken");

        String eventBody = mvc.perform(post("/api/events")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Java Backend Meetup\",\"capacity\":2}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String eventId = JsonPath.read(eventBody, "$.id");

        String first = mvc.perform(post("/api/events/{eventId}/reservations", eventId)
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "api-smoke-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andReturn().getResponse().getContentAsString();
        String replay = mvc.perform(post("/api/events/{eventId}/reservations", eventId)
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "api-smoke-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":1}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        assertThat(JsonPath.<String>read(replay, "$.id")).isEqualTo(JsonPath.read(first, "$.id"));
        mvc.perform(get("/api/events").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].available").value(1));
    }
}
