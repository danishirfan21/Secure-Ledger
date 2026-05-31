package com.danish.secureledger.transfer;

public class InsufficientFundsException extends RuntimeException {
    public InsufficientFundsException(Long walletId) {
        super("Wallet " + walletId + " has insufficient funds");
    }
}
