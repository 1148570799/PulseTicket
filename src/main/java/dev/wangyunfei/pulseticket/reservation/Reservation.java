package dev.wangyunfei.pulseticket.reservation;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reservations", uniqueConstraints = @UniqueConstraint(name = "uk_reservation_idempotency", columnNames = {"userId", "idempotencyKey"}))
public class Reservation {
    @Id
    private UUID id;
    private UUID eventId;
    private String userId;
    private int quantity;
    private String status;
    private String idempotencyKey;
    private Instant createdAt;

    protected Reservation() {}

    public Reservation(UUID id, UUID eventId, String userId, int quantity, String idempotencyKey) {
        this.id = id;
        this.eventId = eventId;
        this.userId = userId;
        this.quantity = quantity;
        this.status = "CONFIRMED";
        this.idempotencyKey = idempotencyKey;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getEventId() { return eventId; }
    public String getUserId() { return userId; }
    public int getQuantity() { return quantity; }
    public String getStatus() { return status; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public Instant getCreatedAt() { return createdAt; }
}
