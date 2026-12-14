package com.example.shop.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderEvent(
        UUID eventId,
        String eventType,
        Long orderId,
        String customerEmail,
        BigDecimal total,
        String status,
        Instant occurredAt
) {}
