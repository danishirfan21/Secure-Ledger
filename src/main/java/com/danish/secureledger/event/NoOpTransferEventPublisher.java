package com.danish.secureledger.event;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnMissingBean(TransferEventPublisher.class)
class NoOpTransferEventPublisher implements TransferEventPublisher {
    @Override
    public void publish(TransferCompletedEvent event) {
        // Intentionally empty. Used when RabbitMQ publishing is disabled, especially in tests.
    }
}
