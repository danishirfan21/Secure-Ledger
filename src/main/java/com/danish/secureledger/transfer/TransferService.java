package com.danish.secureledger.transfer;

import com.danish.secureledger.cache.CacheConfig;
import com.danish.secureledger.event.TransferCompletedEvent;
import com.danish.secureledger.event.TransferEventPublisher;
import com.danish.secureledger.ledger.LedgerEntry;
import com.danish.secureledger.ledger.LedgerEntryRepository;
import com.danish.secureledger.wallet.Wallet;
import com.danish.secureledger.wallet.WalletNotFoundException;
import com.danish.secureledger.wallet.WalletRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class TransferService {

    private final WalletRepository walletRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final TransferEventPublisher transferEventPublisher;

    public TransferService(
            WalletRepository walletRepository,
            LedgerEntryRepository ledgerEntryRepository,
            TransferEventPublisher transferEventPublisher
    ) {
        this.walletRepository = walletRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.transferEventPublisher = transferEventPublisher;
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CacheConfig.WALLETS_CACHE, key = "#request.sourceWalletId()"),
            @CacheEvict(value = CacheConfig.WALLETS_CACHE, key = "#request.destinationWalletId()")
    })
    public TransferResponse transfer(TransferRequest request) {
        if (request.sourceWalletId().equals(request.destinationWalletId())) {
            throw new SameWalletTransferException();
        }

        Wallet sourceWallet = walletRepository.findById(request.sourceWalletId())
                .orElseThrow(() -> new WalletNotFoundException(request.sourceWalletId()));
        Wallet destinationWallet = walletRepository.findById(request.destinationWalletId())
                .orElseThrow(() -> new WalletNotFoundException(request.destinationWalletId()));

        if (!sourceWallet.hasAtLeast(request.amount())) {
            throw new InsufficientFundsException(sourceWallet.getId());
        }

        UUID transferId = UUID.randomUUID();
        sourceWallet.debit(request.amount());
        destinationWallet.credit(request.amount());

        ledgerEntryRepository.save(LedgerEntry.debit(sourceWallet.getId(), transferId, request.amount()));
        ledgerEntryRepository.save(LedgerEntry.credit(destinationWallet.getId(), transferId, request.amount()));

        transferEventPublisher.publish(new TransferCompletedEvent(
                transferId,
                sourceWallet.getId(),
                destinationWallet.getId(),
                request.amount()
        ));

        return new TransferResponse(
                transferId,
                sourceWallet.getId(),
                destinationWallet.getId(),
                request.amount(),
                sourceWallet.getBalance(),
                destinationWallet.getBalance()
        );
    }
}
