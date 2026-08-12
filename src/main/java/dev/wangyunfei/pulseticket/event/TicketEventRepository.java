package dev.wangyunfei.pulseticket.event;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TicketEventRepository extends JpaRepository<TicketEvent, UUID> {}
