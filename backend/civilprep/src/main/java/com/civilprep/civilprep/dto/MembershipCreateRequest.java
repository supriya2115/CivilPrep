package com.civilprep.civilprep.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record MembershipCreateRequest(
        @NotNull Long studentId,
        @NotNull Long planId,
        @NotNull LocalDate validFrom
) {
}
