package com.danish.secureledger.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class TransferNotificationHandler {

    private static final Logger log = LoggerFactory.getLogger(TransferNotificationHandler.class);

    public void handle(TransferCompletedEvent event) {
        log.info(
                "Transfer notification handled: transferId={}, sourceWalletId={}, destinationWalletId={}, amount={}",
                event.transferId(),
                event.sourceWalletId(),
                event.destinationWalletId(),
                event.amount()
        );
    }
}
