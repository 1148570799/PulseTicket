package dev.wangyunfei.pulseticket.event;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.util.UUID;

@Entity
@Table(name = "ticket_events")
public class TicketEvent {
    @Id
    private UUID id;
    private String name;
    private int capacity;
    private int available;
    @Version
    private long version;

    protected TicketEvent() {}

    public TicketEvent(UUID id, String name, int capacity) {
        this.id = id;
        this.name = name;
        this.capacity = capacity;
        this.available = capacity;
    }

    public void reserve(int quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("quantity must be positive");
        if (available < quantity) throw new SoldOutException(id, available, quantity);
        available -= quantity;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public int getCapacity() { return capacity; }
    public int getAvailable() { return available; }
    public long getVersion() { return version; }
}
