package com.civilprep.civilprep.service;

import com.civilprep.civilprep.dto.StaffAccountCreateRequest;
import com.civilprep.civilprep.entity.Library;
import com.civilprep.civilprep.entity.PlatformRole;
import com.civilprep.civilprep.exception.EmailAlreadyExistsException;
import com.civilprep.civilprep.repository.LibraryRepository;
import com.civilprep.civilprep.repository.PlatformAccountRepository;
import com.civilprep.civilprep.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlatformAccountServiceTest {

    @Mock
    private PlatformAccountRepository accountRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private LibraryRepository libraryRepository;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private PlatformAccountService service;

    @BeforeEach
    void setUp() {
        service = new PlatformAccountService(
                accountRepository,
                studentRepository,
                libraryRepository,
                passwordEncoder
        );
    }

    @Test
    void staffAccountIsAssignedOnlyToOwnerLibraryAndPasswordIsHashed() {
        Library library = new Library();
        library.setId(31L);
        library.setApprovalStatus("APPROVED");
        when(libraryRepository.findByIdAndOwnerAccountId(31L, 7L))
                .thenReturn(Optional.of(library));
        when(accountRepository.existsByEmailIgnoreCase("staff@example.com"))
                .thenReturn(false);
        when(studentRepository.existsByEmailIgnoreCase("staff@example.com"))
                .thenReturn(false);
        when(accountRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        StaffAccountCreateRequest request = new StaffAccountCreateRequest();
        request.setEmail(" Staff@Example.com ");
        request.setPassword("strong-password");
        request.setFullName("Library Staff");
        request.setLibraryId(31L);

        var result = service.createStaff(7L, request);

        assertEquals("STAFF", result.role());
        assertEquals(31L, result.libraryId());
        verify(accountRepository).save(org.mockito.ArgumentMatchers.argThat(account ->
                account.getRole() == PlatformRole.STAFF
                        && passwordEncoder.matches("strong-password", account.getPasswordHash())
        ));
    }

    @Test
    void ownerCannotAssignStaffToAnotherOwnersLibrary() {
        StaffAccountCreateRequest request = new StaffAccountCreateRequest();
        request.setEmail("staff@example.com");
        request.setPassword("strong-password");
        request.setFullName("Library Staff");
        request.setLibraryId(55L);
        when(libraryRepository.findByIdAndOwnerAccountId(55L, 7L))
                .thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> service.createStaff(7L, request));
        verify(accountRepository, never()).save(any());
    }

    @Test
    void platformAccountRegistrationRejectsStudentEmailCollision() {
        StaffAccountCreateRequest request = new StaffAccountCreateRequest();
        request.setEmail("student@example.com");
        request.setPassword("strong-password");
        request.setFullName("Library Staff");
        request.setLibraryId(31L);
        Library library = new Library();
        library.setId(31L);
        library.setApprovalStatus("APPROVED");
        when(libraryRepository.findByIdAndOwnerAccountId(31L, 7L))
                .thenReturn(Optional.of(library));
        when(accountRepository.existsByEmailIgnoreCase("student@example.com"))
                .thenReturn(false);
        when(studentRepository.existsByEmailIgnoreCase("student@example.com"))
                .thenReturn(true);

        assertThrows(EmailAlreadyExistsException.class, () -> service.createStaff(7L, request));
        verify(accountRepository, never()).save(any());
    }
}
