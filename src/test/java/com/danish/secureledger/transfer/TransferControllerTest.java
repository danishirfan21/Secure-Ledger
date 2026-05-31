package com.danish.secureledger.transfer;

import com.danish.secureledger.event.TransferCompletedEvent;
import com.danish.secureledger.event.TransferEventPublisher;
import com.danish.secureledger.ledger.LedgerEntryRepository;
import com.danish.secureledger.ledger.LedgerEntryType;
import com.danish.secureledger.wallet.Wallet;
import com.danish.secureledger.wallet.WalletRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TransferControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

    @MockBean
    private TransferEventPublisher transferEventPublisher;

    private String bearerToken;

    @BeforeEach
    void setUp() throws Exception {
        ledgerEntryRepository.deleteAll();
        walletRepository.deleteAll();
        bearerToken = loginAndGetBearerToken();
    }

    @Test
    void transferSuccessfullyDebitsSourceCreditsDestinationAndCreatesLedgerEntries() throws Exception {
        Wallet sourceWallet = walletRepository.save(new Wallet("Danish", new BigDecimal("1000.00")));
        Wallet destinationWallet = walletRepository.save(new Wallet("Ali", new BigDecimal("250.00")));

        String response = mockMvc.perform(post("/transfers")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sourceWalletId": %d,
                                  "destinationWalletId": %d,
                                  "amount": 150.00
                                }
                                """.formatted(sourceWallet.getId(), destinationWallet.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sourceWalletId").value(sourceWallet.getId()))
                .andExpect(jsonPath("$.destinationWalletId").value(destinationWallet.getId()))
                .andExpect(jsonPath("$.amount").value(150.00))
                .andExpect(jsonPath("$.sourceBalance").value(850.00))
                .andExpect(jsonPath("$.destinationBalance").value(400.00))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Wallet updatedSource = walletRepository.findById(sourceWallet.getId()).orElseThrow();
        Wallet updatedDestination = walletRepository.findById(destinationWallet.getId()).orElseThrow();
        assertThat(updatedSource.getBalance()).isEqualByComparingTo("850.00");
        assertThat(updatedDestination.getBalance()).isEqualByComparingTo("400.00");
        assertThat(updatedSource.getVersion()).isEqualTo(1L);
        assertThat(updatedDestination.getVersion()).isEqualTo(1L);

        UUID transferId = UUID.fromString(objectMapper.readTree(response).get("transferId").asText());
        var entries = ledgerEntryRepository.findByTransferId(transferId);
        assertThat(entries).hasSize(2);
        assertThat(entries).extracting("type")
                .containsExactlyInAnyOrder(LedgerEntryType.DEBIT, LedgerEntryType.CREDIT);

        verify(transferEventPublisher).publish(any(TransferCompletedEvent.class));
    }

    @Test
    void rejectTransferWhenSourceHasInsufficientFunds() throws Exception {
        Wallet sourceWallet = walletRepository.save(new Wallet("Danish", new BigDecimal("50.00")));
        Wallet destinationWallet = walletRepository.save(new Wallet("Ali", new BigDecimal("250.00")));

        mockMvc.perform(post("/transfers")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sourceWalletId": %d,
                                  "destinationWalletId": %d,
                                  "amount": 100.00
                                }
                                """.formatted(sourceWallet.getId(), destinationWallet.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));

        assertThat(walletRepository.findById(sourceWallet.getId()).orElseThrow().getBalance())
                .isEqualByComparingTo("50.00");
        assertThat(ledgerEntryRepository.findAll()).isEmpty();
        verify(transferEventPublisher, never()).publish(any(TransferCompletedEvent.class));
    }

    @Test
    void return404WhenSourceWalletIsMissing() throws Exception {
        Wallet destinationWallet = walletRepository.save(new Wallet("Ali", new BigDecimal("250.00")));

        mockMvc.perform(post("/transfers")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sourceWalletId": 999,
                                  "destinationWalletId": %d,
                                  "amount": 100.00
                                }
                                """.formatted(destinationWallet.getId())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void return404WhenDestinationWalletIsMissing() throws Exception {
        Wallet sourceWallet = walletRepository.save(new Wallet("Danish", new BigDecimal("1000.00")));

        mockMvc.perform(post("/transfers")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sourceWalletId": %d,
                                  "destinationWalletId": 999,
                                  "amount": 100.00
                                }
                                """.formatted(sourceWallet.getId())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void rejectTransferWithoutAuthentication() throws Exception {
        mockMvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sourceWalletId": 1,
                                  "destinationWalletId": 2,
                                  "amount": 100.00
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }

    private String loginAndGetBearerToken() throws Exception {
        String response = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "demo-user",
                                  "password": "demo-password"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode json = objectMapper.readTree(response);
        return json.get("tokenType").asText() + " " + json.get("accessToken").asText();
    }
}
