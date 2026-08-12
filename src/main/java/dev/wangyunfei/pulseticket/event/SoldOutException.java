package dev.wangyunfei.pulseticket.event;

import java.util.UUID;

public class SoldOutException extends RuntimeException {
    public SoldOutException(UUID eventId, int available, int requested) {
        super("event %s has %d tickets available, requested %d".formatted(eventId, available, requested));
    }
}
