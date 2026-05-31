package com.danish.secureledger.wallet;

import java.math.BigDecimal;

public record WalletResponse(
        Long id,
        String ownerName,
        BigDecimal balance,
        Long version
) {
    public static WalletResponse from(Wallet wallet) {
        return new WalletResponse(
                wallet.getId(),
                wallet.getOwnerName(),
                wallet.getBalance(),
                wallet.getVersion()
        );
    }
}
