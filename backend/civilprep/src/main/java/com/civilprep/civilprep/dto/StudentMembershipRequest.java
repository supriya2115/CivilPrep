
package com.civilprep.civilprep.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record StudentMembershipRequest(

        @NotNull(message = "Plan ID is required.")
        @Positive(message = "Plan ID must be positive.")
        Long planId

) {}
