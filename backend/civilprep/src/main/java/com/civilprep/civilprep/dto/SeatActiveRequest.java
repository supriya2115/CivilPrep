package com.civilprep.civilprep.dto;

import jakarta.validation.constraints.NotNull;

public class SeatActiveRequest {

    @NotNull
    private Boolean active;

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
