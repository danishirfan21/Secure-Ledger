package com.danish.secureledger.transfer;

import java.math.BigDecimal;
import java.util.UUID;

public record TransferResponse(
        UUID transferId,
        Long sourceWalletId,
        Long destinationWalletId,
        BigDecimal amount,
        BigDecimal sourceBalance,
        BigDecimal destinationBalance
) {
}
