package com.civilprep.civilprep.dto;

import jakarta.validation.constraints.NotNull;

public class StaffAccountCreateRequest extends PlatformAccountCreateRequest {

    @NotNull
    private Long libraryId;

    public Long getLibraryId() {
        return libraryId;
    }

    public void setLibraryId(Long libraryId) {
        this.libraryId = libraryId;
    }
}
