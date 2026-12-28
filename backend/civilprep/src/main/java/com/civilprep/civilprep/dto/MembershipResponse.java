package com.civilprep.civilprep.dto;

import java.time.LocalDate;

public record MembershipResponse(
        Long id,
        Long studentId,
        Long libraryId,
        Long planId,
        LocalDate validFrom,
        LocalDate validUntil,
        String status
) {
}
