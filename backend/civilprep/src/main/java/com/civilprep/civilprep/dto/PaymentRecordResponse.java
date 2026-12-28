package com.civilprep.civilprep.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentRecordResponse(
        Long id,
        Long libraryId,
        Long studentId,
        Long membershipId,
        Long recordedBy,
        BigDecimal amount,
        LocalDateTime paidAt,
        String paymentMethod,
        String status,
        String note
) {
}
