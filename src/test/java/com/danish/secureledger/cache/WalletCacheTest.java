package com.danish.secureledger.cache;

import com.danish.secureledger.ledger.LedgerEntryRepository;
import com.danish.secureledger.transfer.TransferRequest;
import com.danish.secureledger.transfer.TransferService;
import com.danish.secureledger.wallet.CreateWalletRequest;
import com.danish.secureledger.wallet.Wallet;
import com.danish.secureledger.wallet.WalletRepository;
import com.danish.secureledger.wallet.WalletResponse;
import com.danish.secureledger.wallet.WalletService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class WalletCacheTest {

    @Autowired
    private WalletService walletService;

    @Autowired
    private TransferService transferService;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

    @Autowired
    private CacheManager cacheManager;

    @BeforeEach
    void setUp() {
        clearWalletCache();
        ledgerEntryRepository.deleteAll();
        walletRepository.deleteAll();
    }

    @Test
    void createWalletStoresWalletResponseInCache() {
        WalletResponse createdWallet = walletService.createWallet(
                new CreateWalletRequest("Danish", new BigDecimal("1000.00"))
        );

        WalletResponse cachedWallet = walletCache().get(createdWallet.id(), WalletResponse.class);

        assertThat(cachedWallet).isNotNull();
        assertThat(cachedWallet.id()).isEqualTo(createdWallet.id());
        assertThat(cachedWallet.ownerName()).isEqualTo("Danish");
        assertThat(cachedWallet.balance()).isEqualByComparingTo("1000.00");
    }

    @Test
    void getWalletStoresWalletResponseInCache() {
        Wallet savedWallet = walletRepository.save(new Wallet("Danish", new BigDecimal("250.00")));

        WalletResponse response = walletService.getWallet(savedWallet.getId());

        WalletResponse cachedWallet = walletCache().get(savedWallet.getId(), WalletResponse.class);
        assertThat(cachedWallet).isNotNull();
        assertThat(cachedWallet).isEqualTo(response);
    }

    @Test
    void transferEvictsSourceAndDestinationWalletsFromCache() {
        Wallet sourceWallet = walletRepository.save(new Wallet("Danish", new BigDecimal("1000.00")));
        Wallet destinationWallet = walletRepository.save(new Wallet("Ali", new BigDecimal("250.00")));

        walletService.getWallet(sourceWallet.getId());
        walletService.getWallet(destinationWallet.getId());
        assertThat(walletCache().get(sourceWallet.getId())).isNotNull();
        assertThat(walletCache().get(destinationWallet.getId())).isNotNull();

        transferService.transfer(new TransferRequest(
                sourceWallet.getId(),
                destinationWallet.getId(),
                new BigDecimal("100.00")
        ));

        assertThat(walletCache().get(sourceWallet.getId())).isNull();
        assertThat(walletCache().get(destinationWallet.getId())).isNull();
    }

    private Cache walletCache() {
        Cache cache = cacheManager.getCache(CacheConfig.WALLETS_CACHE);
        assertThat(cache).isNotNull();
        return cache;
    }

    private void clearWalletCache() {
        Cache cache = cacheManager.getCache(CacheConfig.WALLETS_CACHE);
        if (cache != null) {
            cache.clear();
        }
    }
}
