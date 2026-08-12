package dev.wangyunfei.pulseticket.event;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/events")
public class TicketEventController {
    private final TicketEventRepository repository;

    public TicketEventController(TicketEventRepository repository) { this.repository = repository; }

    @GetMapping
    public List<TicketEventResponse> all() {
        return repository.findAll().stream().map(TicketEventResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('SCOPE_admin')")
    public TicketEventResponse create(@Valid @RequestBody CreateEventRequest request) {
        return TicketEventResponse.from(repository.save(new TicketEvent(UUID.randomUUID(), request.name(), request.capacity())));
    }

    public record CreateEventRequest(@NotBlank String name, @Min(1) @Max(1000000) int capacity) {}
    public record TicketEventResponse(UUID id, String name, int capacity, int available, long version) {
        static TicketEventResponse from(TicketEvent event) {
            return new TicketEventResponse(event.getId(), event.getName(), event.getCapacity(), event.getAvailable(), event.getVersion());
        }
    }
}
