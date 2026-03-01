package com.remall.dto;

import lombok.Data;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

@Data
public class RechargeDTO {
    @NotNull(message = "Recharge amount cannot be null")
    @DecimalMin(value = "0.01", message = "Recharge amount must be greater than 0")
    private BigDecimal amount;
}
