package com.danish.secureledger.event;

import java.math.BigDecimal;
import java.util.UUID;

public record TransferCompletedEvent(
        UUID transferId,
        Long sourceWalletId,
        Long destinationWalletId,
        BigDecimal amount
) {
}
