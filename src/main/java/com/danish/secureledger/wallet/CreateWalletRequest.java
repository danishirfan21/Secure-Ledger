package com.danish.secureledger.wallet;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreateWalletRequest(
        @NotBlank(message = "ownerName must not be blank")
        String ownerName,

        @NotNull(message = "initialBalance is required")
        @DecimalMin(value = "0.00", inclusive = true, message = "initialBalance must be zero or positive")
        BigDecimal initialBalance
) {
}
