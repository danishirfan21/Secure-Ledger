package com.danish.secureledger.event;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RabbitTransferEventPublisherTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    @Test
    void publishesTransferCompletedEventToRabbitMqExchange() {
        RabbitTransferEventPublisher publisher = new RabbitTransferEventPublisher(rabbitTemplate);
        TransferCompletedEvent event = new TransferCompletedEvent(
                UUID.randomUUID(),
                1L,
                2L,
                new BigDecimal("150.00")
        );

        publisher.publish(event);

        verify(rabbitTemplate).convertAndSend(
                RabbitMqConfig.TRANSFER_EXCHANGE,
                RabbitMqConfig.TRANSFER_COMPLETED_ROUTING_KEY,
                event
        );
    }
}
