package com.example.shop.events;

import com.example.shop.model.PurchaseOrder;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class OrderEventPublisher {
    private final ApplicationEventPublisher applicationEvents;

    public void orderPlaced(PurchaseOrder order) {
        publish("ORDER_PLACED", order);
    }

    public void orderStatusChanged(PurchaseOrder order) {
        publish("ORDER_STATUS_CHANGED", order);
    }

    private void publish(String eventType, PurchaseOrder order) {
        applicationEvents.publishEvent(new OrderEvent(
                UUID.randomUUID(),
                eventType,
                order.getId(),
                order.getUser().getEmail(),
                order.getTotal(),
                order.getStatus().name(),
                Instant.now()
        ));
    }
}
