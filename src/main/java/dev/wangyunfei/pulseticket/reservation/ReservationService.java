package dev.wangyunfei.pulseticket.reservation;

import dev.wangyunfei.pulseticket.event.TicketEvent;
import dev.wangyunfei.pulseticket.event.TicketEventRepository;
import dev.wangyunfei.pulseticket.outbox.OutboxEvent;
import dev.wangyunfei.pulseticket.outbox.OutboxEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ReservationService {
    private final TicketEventRepository events;
    private final ReservationRepository reservations;
    private final OutboxEventRepository outbox;

    public ReservationService(TicketEventRepository events, ReservationRepository reservations, OutboxEventRepository outbox) {
        this.events = events;
        this.reservations = reservations;
        this.outbox = outbox;
    }

    @Transactional
    public Reservation reserve(UUID eventId, String userId, int quantity, String idempotencyKey) {
        return reservations.findByUserIdAndIdempotencyKey(userId, idempotencyKey).orElseGet(() -> {
            TicketEvent event = events.findById(eventId).orElseThrow(() -> new IllegalArgumentException("event not found"));
            event.reserve(quantity);
            Reservation reservation = reservations.save(new Reservation(UUID.randomUUID(), eventId, userId, quantity, idempotencyKey));
            outbox.save(new OutboxEvent(UUID.randomUUID(), "Reservation", reservation.getId(), "ReservationConfirmed",
                    "{\"reservationId\":\"%s\",\"eventId\":\"%s\",\"quantity\":%d}".formatted(reservation.getId(), eventId, quantity)));
            return reservation;
        });
    }
}
