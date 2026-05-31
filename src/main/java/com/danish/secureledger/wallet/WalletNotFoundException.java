package com.danish.secureledger.wallet;

public class WalletNotFoundException extends RuntimeException {

    public WalletNotFoundException(Long id) {
        super("Wallet not found with id: " + id);
    }
}
