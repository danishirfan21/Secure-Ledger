package com.danish.secureledger.wallet;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WalletControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private WalletRepository walletRepository;

    private String bearerToken;

    @BeforeEach
    void setUp() throws Exception {
        walletRepository.deleteAll();
        bearerToken = loginAndGetBearerToken();
    }

    @Test
    void createWalletSuccessfully() throws Exception {
        mockMvc.perform(post("/wallets")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ownerName": "Danish",
                                  "initialBalance": 1000
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.ownerName").value("Danish"))
                .andExpect(jsonPath("$.balance").value(1000.00))
                .andExpect(jsonPath("$.version").value(0));
    }

    @Test
    void rejectBlankOwnerName() throws Exception {
        mockMvc.perform(post("/wallets")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ownerName": "   ",
                                  "initialBalance": 1000
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation failed"));
    }

    @Test
    void rejectNegativeInitialBalance() throws Exception {
        mockMvc.perform(post("/wallets")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ownerName": "Danish",
                                  "initialBalance": -1
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation failed"));
    }

    @Test
    void fetchExistingWallet() throws Exception {
        Wallet savedWallet = walletRepository.save(new Wallet("Danish", new BigDecimal("250.00")));

        mockMvc.perform(get("/wallets/{id}", savedWallet.getId())
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(savedWallet.getId()))
                .andExpect(jsonPath("$.ownerName").value("Danish"))
                .andExpect(jsonPath("$.balance").value(250.00))
                .andExpect(jsonPath("$.version").value(0));
    }

    @Test
    void return404ForMissingWallet() throws Exception {
        mockMvc.perform(get("/wallets/{id}", 999L)
                        .header("Authorization", bearerToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void rejectCreateWalletWithoutAuthentication() throws Exception {
        mockMvc.perform(post("/wallets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ownerName": "Danish",
                                  "initialBalance": 1000
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectFetchWalletWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/wallets/{id}", 1L))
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
