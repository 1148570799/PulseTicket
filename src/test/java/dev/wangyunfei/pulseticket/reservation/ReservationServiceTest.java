package dev.wangyunfei.pulseticket.reservation;

import dev.wangyunfei.pulseticket.event.SoldOutException;
import dev.wangyunfei.pulseticket.event.TicketEvent;
import dev.wangyunfei.pulseticket.event.TicketEventRepository;
import dev.wangyunfei.pulseticket.outbox.OutboxEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class ReservationServiceTest {
    @Autowired ReservationService service;
    @Autowired TicketEventRepository events;
    @Autowired ReservationRepository reservations;
    @Autowired OutboxEventRepository outbox;
    UUID eventId;

    @BeforeEach
    void setUp() {
        outbox.deleteAll();
        reservations.deleteAll();
        events.deleteAll();
        eventId = UUID.randomUUID();
        events.save(new TicketEvent(eventId, "Java Developer Conference", 3));
    }

    @Test
    void sameIdempotencyKeyReturnsSameReservationWithoutDoubleDeduction() {
        Reservation first = service.reserve(eventId, "user-1", 2, "request-001");
        Reservation replay = service.reserve(eventId, "user-1", 2, "request-001");

        assertThat(replay.getId()).isEqualTo(first.getId());
        assertThat(events.findById(eventId).orElseThrow().getAvailable()).isEqualTo(1);
        assertThat(reservations.count()).isEqualTo(1);
        assertThat(outbox.count()).isEqualTo(1);
    }

    @Test
    void rejectsReservationBeyondAvailableInventory() {
        assertThatThrownBy(() -> service.reserve(eventId, "user-2", 4, "request-002"))
                .isInstanceOf(SoldOutException.class);
        assertThat(events.findById(eventId).orElseThrow().getAvailable()).isEqualTo(3);
        assertThat(reservations.count()).isZero();
        assertThat(outbox.count()).isZero();
    }

    @Test
    void concurrentRequestsNeverOversellInventory() throws Exception {
        events.deleteAll();
        eventId = UUID.randomUUID();
        events.saveAndFlush(new TicketEvent(eventId, "Last Ticket", 1));
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        var successes = new AtomicInteger();

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 2; i++) {
                String userId = "concurrent-user-" + i;
                executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    try {
                        service.reserve(eventId, userId, 1, "request-" + userId);
                        successes.incrementAndGet();
                    } catch (RuntimeException ignored) {
                        // A sold-out or optimistic-lock conflict is the expected losing outcome.
                    }
                    return null;
                });
            }
            assertThat(ready.await(2, TimeUnit.SECONDS)).isTrue();
            start.countDown();
        }

        assertThat(successes.get()).isEqualTo(1);
        assertThat(events.findById(eventId).orElseThrow().getAvailable()).isZero();
        assertThat(reservations.count()).isEqualTo(1);
        assertThat(outbox.count()).isEqualTo(1);
    }
}
