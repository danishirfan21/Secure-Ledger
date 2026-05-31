package com.danish.secureledger.event;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TransferCompletedConsumerTest {

    @Mock
    private TransferNotificationHandler notificationHandler;

    @Test
    void delegatesConsumedEventToNotificationHandler() {
        TransferCompletedConsumer consumer = new TransferCompletedConsumer(notificationHandler);
        TransferCompletedEvent event = new TransferCompletedEvent(
                UUID.randomUUID(),
                1L,
                2L,
                new BigDecimal("150.00")
        );

        consumer.consume(event);

        verify(notificationHandler).handle(event);
    }
}
