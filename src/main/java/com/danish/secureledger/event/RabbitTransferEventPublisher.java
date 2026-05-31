package com.danish.secureledger.event;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.messaging.rabbitmq.enabled", havingValue = "true", matchIfMissing = true)
public class RabbitTransferEventPublisher implements TransferEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public RabbitTransferEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void publish(TransferCompletedEvent event) {
        rabbitTemplate.convertAndSend(
                RabbitMqConfig.TRANSFER_EXCHANGE,
                RabbitMqConfig.TRANSFER_COMPLETED_ROUTING_KEY,
                event
        );
    }
}
