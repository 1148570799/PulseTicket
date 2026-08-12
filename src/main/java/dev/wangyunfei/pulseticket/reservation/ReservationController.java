package dev.wangyunfei.pulseticket.reservation;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/events/{eventId}/reservations")
public class ReservationController {
    private final ReservationService service;

    public ReservationController(ReservationService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponse reserve(@PathVariable UUID eventId,
                                       @RequestHeader("Idempotency-Key") @NotBlank String idempotencyKey,
                                       @Valid @RequestBody ReserveRequest request,
                                       Authentication authentication) {
        Reservation result = service.reserve(eventId, authentication.getName(), request.quantity(), idempotencyKey);
        return new ReservationResponse(result.getId(), result.getEventId(), result.getQuantity(), result.getStatus(), result.getCreatedAt());
    }

    public record ReserveRequest(@Min(1) @Max(10) int quantity) {}
    public record ReservationResponse(UUID id, UUID eventId, int quantity, String status, Instant createdAt) {}
}
