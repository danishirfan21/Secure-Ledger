package com.danish.secureledger.event;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.messaging.rabbitmq.enabled", havingValue = "true", matchIfMissing = true)
public class TransferCompletedConsumer {

    private final TransferNotificationHandler notificationHandler;

    public TransferCompletedConsumer(TransferNotificationHandler notificationHandler) {
        this.notificationHandler = notificationHandler;
    }

    @RabbitListener(queues = RabbitMqConfig.TRANSFER_COMPLETED_QUEUE)
    public void consume(TransferCompletedEvent event) {
        notificationHandler.handle(event);
    }
}
