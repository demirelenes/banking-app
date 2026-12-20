package com.demirelenes.bankingapp.account.controller.dto;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Digits;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class BalanceDTO {

    @NotNull
    @Digits(integer = 17, fraction = 2)
    @Positive(message = "Amount must be positive")
    private BigDecimal amount;
}
