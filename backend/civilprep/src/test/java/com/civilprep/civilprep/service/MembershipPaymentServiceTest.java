package com.civilprep.civilprep.service;

import com.civilprep.civilprep.dto.MembershipCreateRequest;
import com.civilprep.civilprep.dto.OfflinePaymentRequest;
import com.civilprep.civilprep.dto.PaymentRecordResponse;
import com.civilprep.civilprep.entity.Library;
import com.civilprep.civilprep.entity.MembershipPlan;
import com.civilprep.civilprep.entity.PaymentRecord;
import com.civilprep.civilprep.entity.PlatformAccount;
import com.civilprep.civilprep.entity.PlatformRole;
import com.civilprep.civilprep.entity.StudentMembership;
import com.civilprep.civilprep.repository.LibraryRepository;
import com.civilprep.civilprep.repository.MembershipPlanRepository;
import com.civilprep.civilprep.repository.PaymentRecordRepository;
import com.civilprep.civilprep.repository.PlatformAccountRepository;
import com.civilprep.civilprep.repository.StudentMembershipRepository;
import com.civilprep.civilprep.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MembershipPaymentServiceTest {

    @Test
    void ownerCannotReadPaymentRecordsForUnassignedLibrary() {
        PlatformAccountRepository accountRepository = mock(PlatformAccountRepository.class);
        LibraryRepository libraryRepository = mock(LibraryRepository.class);
        PaymentRecordRepository paymentRepository = mock(PaymentRecordRepository.class);
        MembershipPaymentService service = service(
                accountRepository,
                libraryRepository,
                mock(MembershipPlanRepository.class),
                mock(StudentMembershipRepository.class),
                paymentRepository,
                mock(StudentRepository.class)
        );
        PlatformAccount owner = new PlatformAccount();
        owner.setActive(true);
        owner.setRole(PlatformRole.OWNER);
        when(accountRepository.findById(7L)).thenReturn(Optional.of(owner));
        when(libraryRepository.findByIdAndOwnerAccountId(21L, 7L))
                .thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> service.getPayments(7L, 21L));
        verify(paymentRepository, never()).findAllByLibraryIdOrderByPaidAtDesc(21L);
    }

    @Test
    void membershipExpiryUsesSelectedPlanDuration() {
        PlatformAccountRepository accountRepository = mock(PlatformAccountRepository.class);
        LibraryRepository libraryRepository = mock(LibraryRepository.class);
        StudentRepository studentRepository = mock(StudentRepository.class);
        MembershipPlanRepository planRepository = mock(MembershipPlanRepository.class);
        StudentMembershipRepository membershipRepository = mock(StudentMembershipRepository.class);
        MembershipPaymentService service = service(
                accountRepository,
                libraryRepository,
                planRepository,
                membershipRepository,
                mock(PaymentRecordRepository.class),
                studentRepository
        );
        PlatformAccount owner = new PlatformAccount();
        owner.setActive(true);
        owner.setRole(PlatformRole.OWNER);
        when(accountRepository.findById(7L)).thenReturn(Optional.of(owner));
        Library library = new Library();
        library.setApprovalStatus("APPROVED");
        when(libraryRepository.findByIdAndOwnerAccountId(21L, 7L))
                .thenReturn(Optional.of(library));
        when(studentRepository.existsById(31L)).thenReturn(true);
        MembershipPlan plan = new MembershipPlan();
        plan.setDurationDays(30);
        plan.setActive(true);
        when(planRepository.findByIdAndLibraryId(41L, 21L))
                .thenReturn(Optional.of(plan));
        when(membershipRepository.save(any(StudentMembership.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LocalDate start = LocalDate.now();
        var result = service.createMembership(
                7L,
                21L,
                new MembershipCreateRequest(31L, 41L, start)
        );

        assertEquals(start.plusDays(29), result.validUntil());
    }

    @Test
    void recordsCashPaymentForAssignedLibrary() {
        assertOfflinePaymentRecorded("CASH");
    }

    @Test
    void recordsUpiPaymentForAssignedLibrary() {
        assertOfflinePaymentRecorded("UPI");
    }

    private static void assertOfflinePaymentRecorded(String method) {
        PlatformAccountRepository accountRepository = mock(PlatformAccountRepository.class);
        LibraryRepository libraryRepository = mock(LibraryRepository.class);
        StudentRepository studentRepository = mock(StudentRepository.class);
        PaymentRecordRepository paymentRepository = mock(PaymentRecordRepository.class);
        MembershipPaymentService service = service(
                accountRepository,
                libraryRepository,
                mock(MembershipPlanRepository.class),
                mock(StudentMembershipRepository.class),
                paymentRepository,
                studentRepository
        );
        PlatformAccount owner = new PlatformAccount();
        owner.setActive(true);
        owner.setRole(PlatformRole.OWNER);
        Library library = new Library();
        library.setApprovalStatus("APPROVED");
        when(accountRepository.findById(7L)).thenReturn(Optional.of(owner));
        when(libraryRepository.findByIdAndOwnerAccountId(21L, 7L))
                .thenReturn(Optional.of(library));
        when(studentRepository.existsById(31L)).thenReturn(true);
        when(paymentRepository.save(any(PaymentRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        LocalDateTime paidAt = LocalDateTime.now().withNano(0);

        PaymentRecordResponse result = service.recordPayment(
                7L,
                21L,
                new OfflinePaymentRequest(
                        31L,
                        null,
                        new java.math.BigDecimal("250.00"),
                        paidAt,
                        method,
                        "PAID",
                        "Desk payment"
                )
        );

        assertEquals(21L, result.libraryId());
        assertEquals(31L, result.studentId());
        assertEquals(method, result.paymentMethod());
        assertEquals("PAID", result.status());
        assertEquals(paidAt, result.paidAt());
    }

    private static MembershipPaymentService service(
            PlatformAccountRepository accountRepository,
            LibraryRepository libraryRepository,
            MembershipPlanRepository planRepository,
            StudentMembershipRepository membershipRepository,
            PaymentRecordRepository paymentRepository,
            StudentRepository studentRepository
    ) {
        return new MembershipPaymentService(
                libraryRepository,
                planRepository,
                membershipRepository,
                paymentRepository,
                accountRepository,
                studentRepository
        );
    }
}
