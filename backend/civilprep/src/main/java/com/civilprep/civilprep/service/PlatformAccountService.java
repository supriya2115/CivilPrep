package com.civilprep.civilprep.service;

import com.civilprep.civilprep.dto.PlatformAccountCreateRequest;
import com.civilprep.civilprep.dto.PlatformAccountResponse;
import com.civilprep.civilprep.dto.LibraryOwnerRegistrationRequest;
import com.civilprep.civilprep.dto.LibraryOwnerRegistrationResponse;
import com.civilprep.civilprep.dto.StaffAccountCreateRequest;
import com.civilprep.civilprep.dto.LibraryRegistrationRequest;
import com.civilprep.civilprep.entity.Library;
import com.civilprep.civilprep.entity.PlatformAccount;
import com.civilprep.civilprep.entity.PlatformRole;
import com.civilprep.civilprep.exception.EmailAlreadyExistsException;
import com.civilprep.civilprep.repository.LibraryRepository;
import com.civilprep.civilprep.repository.PlatformAccountRepository;
import com.civilprep.civilprep.repository.StudentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
public class PlatformAccountService {

    private final PlatformAccountRepository accountRepository;
    private final StudentRepository studentRepository;
    private final LibraryRepository libraryRepository;
    private final PasswordEncoder passwordEncoder;

    public PlatformAccountService(
            PlatformAccountRepository accountRepository,
            StudentRepository studentRepository,
            LibraryRepository libraryRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.accountRepository = accountRepository;
        this.studentRepository = studentRepository;
        this.libraryRepository = libraryRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public PlatformAccount authenticate(String email, String password) {
        String normalizedEmail = normalizeEmail(email);
        PlatformAccount account = accountRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password."));

        if (!account.isActive() || !passwordEncoder.matches(password, account.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password.");
        }

        return account;
    }

    @Transactional
    public PlatformAccountResponse createAdmin(PlatformAccountCreateRequest request) {
        PlatformAccount account = createAccount(
                request.getEmail(),
                request.getPassword(),
                request.getFullName(),
                request.getPhoneNumber(),
                PlatformRole.ADMIN,
                null
        );
        return toResponse(accountRepository.save(account));
    }

    @Transactional
    public LibraryOwnerRegistrationResponse registerLibraryOwner(
            LibraryOwnerRegistrationRequest request
    ) {
        PlatformAccount owner = createAccount(
                request.getEmail(),
                request.getPassword(),
                request.getFullName(),
                request.getOwnerPhoneNumber(),
                PlatformRole.OWNER,
                null
        );
        PlatformAccount savedOwner = accountRepository.save(owner);

        Library library = new Library();
        library.setLibraryName(request.getLibraryName().trim());
        library.setAddress(request.getAddress().trim());
        library.setCity(request.getCity().trim());
        library.setState(request.getState().trim());
        library.setPincode(request.getPincode());
        library.setContactNumber(request.getContactNumber());
        library.setDescription(request.getDescription());
        library.setOwnerAccountId(savedOwner.getId());
        library.setApprovalStatus("PENDING");
        Library savedLibrary = libraryRepository.save(library);

        return new LibraryOwnerRegistrationResponse(
                savedOwner.getId(),
                savedOwner.getEmail(),
                savedLibrary.getId(),
                savedLibrary.getApprovalStatus()
        );
    }

    @Transactional(readOnly = true)
    public List<PlatformAccountResponse> getAdmins() {
        return accountRepository.findAllByRoleOrderByCreatedAtDesc(PlatformRole.ADMIN)
                .stream()
                .map(PlatformAccountService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Library> getOwnerLibraries(Long ownerId) {
        return libraryRepository.findAllByOwnerAccountIdOrderByLibraryName(ownerId);
    }

    @Transactional
    public Library updateOwnedLibrary(
            Long ownerId,
            Long libraryId,
            LibraryRegistrationRequest request
    ) {
        Library library = libraryRepository.findByIdAndOwnerAccountId(libraryId, ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Library not found."
                ));
        if (library.getApprovalStatus() != null
                && !"APPROVED".equals(library.getApprovalStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Library details can be changed after approval."
            );
        }

        library.setLibraryName(request.getLibraryName().trim());
        library.setAddress(request.getAddress().trim());
        library.setCity(request.getCity().trim());
        library.setState(request.getState().trim());
        library.setPincode(request.getPincode());
        library.setContactNumber(request.getContactNumber());
        library.setDescription(request.getDescription());
        return libraryRepository.save(library);
    }

    @Transactional
    public PlatformAccountResponse createStaff(
            Long ownerId,
            StaffAccountCreateRequest request
    ) {
        Library library = ownedLibrary(ownerId, request.getLibraryId());
        if (library.getApprovalStatus() != null
                && !"APPROVED".equals(library.getApprovalStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Staff can only be added to an approved library."
            );
        }

        PlatformAccount staff = createAccount(
                request.getEmail(),
                request.getPassword(),
                request.getFullName(),
                request.getPhoneNumber(),
                PlatformRole.STAFF,
                library.getId()
        );
        return toResponse(accountRepository.save(staff));
    }

    @Transactional(readOnly = true)
    public List<PlatformAccountResponse> getStaff(Long ownerId, Long libraryId) {
        ownedLibrary(ownerId, libraryId);
        return accountRepository.findAllByLibraryIdAndRoleOrderByCreatedAtDesc(
                        libraryId,
                        PlatformRole.STAFF
                )
                .stream()
                .map(PlatformAccountService::toResponse)
                .toList();
    }

    @Transactional
    public void setStaffActive(Long ownerId, Long staffId, boolean active) {
        PlatformAccount staff = accountRepository.findById(staffId)
                .filter(account -> account.getRole() == PlatformRole.STAFF)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Staff account not found."
                ));
        ownedLibrary(ownerId, staff.getLibraryId());
        staff.setActive(active);
    }

    @Transactional(readOnly = true)
    public Library getStaffLibrary(Long staffId) {
        PlatformAccount staff = accountRepository.findById(staffId)
                .filter(account -> account.getRole() == PlatformRole.STAFF && account.isActive())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Active staff account required."
                ));
        if (staff.getLibraryId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Staff account is not assigned to a library."
            );
        }
        Library library = libraryRepository.findById(staff.getLibraryId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Assigned library not found."
                ));
        if (library.getApprovalStatus() != null
                && !"APPROVED".equals(library.getApprovalStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "The assigned library is not approved."
            );
        }
        return library;
    }

    @Transactional
    public void setAdminActive(Long accountId, boolean active, Long actorId) {
        PlatformAccount account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Admin account not found."
                ));

        if (account.getRole() != PlatformRole.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Admin account not found."
            );
        }
        if (account.getId().equals(actorId) && !active) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You cannot deactivate your own account."
            );
        }

        account.setActive(active);
    }

    @Transactional(readOnly = true)
    public PlatformAccountResponse getAccount(Long accountId) {
        return accountRepository.findById(accountId)
                .map(PlatformAccountService::toResponse)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Account not found."
                ));
    }

    private PlatformAccount createAccount(
            String email,
            String rawPassword,
            String fullName,
            String phoneNumber,
            PlatformRole role,
            Long libraryId
    ) {
        String normalizedEmail = normalizeEmail(email);
        if (accountRepository.existsByEmailIgnoreCase(normalizedEmail)
                || studentRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new EmailAlreadyExistsException(
                    "An account with this email already exists."
            );
        }

        PlatformAccount account = new PlatformAccount();
        account.setEmail(normalizedEmail);
        account.setPasswordHash(passwordEncoder.encode(rawPassword));
        account.setFullName(fullName.trim());
        account.setPhoneNumber(phoneNumber == null ? null : phoneNumber.trim());
        account.setRole(role);
        account.setActive(true);
        account.setLibraryId(libraryId);
        return account;
    }

    private Library ownedLibrary(Long ownerId, Long libraryId) {
        if (libraryId == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Library not found."
            );
        }
        return libraryRepository.findByIdAndOwnerAccountId(libraryId, ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Library not found."
                ));
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static PlatformAccountResponse toResponse(PlatformAccount account) {
        return new PlatformAccountResponse(
                account.getId(),
                account.getEmail(),
                account.getFullName(),
                account.getRole().name(),
                account.getLibraryId(),
                account.isActive(),
                account.getCreatedAt()
        );
    }
}
