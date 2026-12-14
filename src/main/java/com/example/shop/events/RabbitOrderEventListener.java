package com.example.shop.events;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class RabbitOrderEventListener {
    private final RabbitTemplate rabbitTemplate;
    @Value("${app.messaging.order-exchange}") private String exchange;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(OrderEvent event) {
        String routingKey = event.eventType().equals("ORDER_PLACED") ? "order.placed" : "order.status.changed";
        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, event);
        } catch (AmqpException ex) {
            log.error("Order event {} was committed but could not be published to RabbitMQ", event.eventId(), ex);
        }
    }
}
