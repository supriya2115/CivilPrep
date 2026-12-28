package com.civilprep.civilprep.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OfflinePaymentRequest(
        @NotNull Long studentId,
        Long membershipId,
        @NotNull @DecimalMin("0.01") @Digits(integer = 8, fraction = 2) BigDecimal amount,
        @NotNull LocalDateTime paidAt,
        @NotBlank @Pattern(regexp = "CASH|UPI") String paymentMethod,
        @NotBlank @Pattern(regexp = "PAID|PENDING|FAILED|REFUNDED") String status,
        @Size(max = 255) String note
) {
}
