package com.danish.secureledger.transfer;

public class SameWalletTransferException extends RuntimeException {
    public SameWalletTransferException() {
        super("sourceWalletId and destinationWalletId must be different");
    }
}
