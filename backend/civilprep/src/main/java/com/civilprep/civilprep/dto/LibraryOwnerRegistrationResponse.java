package com.civilprep.civilprep.dto;

public record LibraryOwnerRegistrationResponse(
        Long accountId,
        String email,
        Long libraryId,
        String libraryStatus
) {
}
