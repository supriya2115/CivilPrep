package com.civilprep.civilprep.service;

import com.civilprep.civilprep.entity.Library;
import com.civilprep.civilprep.repository.LibraryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LibraryServiceTest {

    @Mock
    private LibraryRepository libraryRepository;

    @Test
    void reviewRecordsDecisionAndReviewerOnlyForPendingLibrary() {
        Library library = new Library();
        library.setId(5L);
        library.setApprovalStatus("PENDING");
        when(libraryRepository.findById(5L)).thenReturn(Optional.of(library));
        when(libraryRepository.save(library)).thenReturn(library);

        Library reviewed = new LibraryService(libraryRepository)
                .reviewLibrary(5L, "APPROVED", 19L);

        assertEquals("APPROVED", reviewed.getApprovalStatus());
        assertEquals(19L, reviewed.getReviewedBy());
        org.junit.jupiter.api.Assertions.assertNotNull(reviewed.getReviewedAt());
        verify(libraryRepository).save(library);
    }

    @Test
    void reviewedLibraryCannotBeReviewedAgain() {
        Library library = new Library();
        library.setApprovalStatus("APPROVED");
        when(libraryRepository.findById(5L)).thenReturn(Optional.of(library));

        assertThrows(
                ResponseStatusException.class,
                () -> new LibraryService(libraryRepository).reviewLibrary(5L, "REJECTED", 19L)
        );
    }
}
