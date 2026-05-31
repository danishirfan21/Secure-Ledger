package com.danish.secureledger.event;

public interface TransferEventPublisher {
    void publish(TransferCompletedEvent event);
}
