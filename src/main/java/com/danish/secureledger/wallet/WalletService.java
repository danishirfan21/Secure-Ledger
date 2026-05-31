package com.danish.secureledger.wallet;

import com.danish.secureledger.cache.CacheConfig;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WalletService {

    private final WalletRepository walletRepository;

    public WalletService(WalletRepository walletRepository) {
        this.walletRepository = walletRepository;
    }

    @Transactional
    @CachePut(value = CacheConfig.WALLETS_CACHE, key = "#result.id()")
    public WalletResponse createWallet(CreateWalletRequest request) {
        Wallet wallet = new Wallet(request.ownerName().trim(), request.initialBalance());
        Wallet savedWallet = walletRepository.save(wallet);
        return WalletResponse.from(savedWallet);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = CacheConfig.WALLETS_CACHE, key = "#id")
    public WalletResponse getWallet(Long id) {
        Wallet wallet = walletRepository.findById(id)
                .orElseThrow(() -> new WalletNotFoundException(id));
        return WalletResponse.from(wallet);
    }
}
