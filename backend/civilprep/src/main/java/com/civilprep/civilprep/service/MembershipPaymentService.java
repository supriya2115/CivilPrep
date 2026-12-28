
package com.civilprep.civilprep.service;

import com.civilprep.civilprep.dto.MembershipCreateRequest;
import com.civilprep.civilprep.dto.MembershipPlanRequest;
import com.civilprep.civilprep.dto.MembershipResponse;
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
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Service
public class MembershipPaymentService {

    private final LibraryRepository libraryRepository;
    private final MembershipPlanRepository planRepository;
    private final StudentMembershipRepository membershipRepository;
    private final PaymentRecordRepository paymentRepository;
    private final PlatformAccountRepository accountRepository;
    private final StudentRepository studentRepository;

    public MembershipPaymentService(
            LibraryRepository libraryRepository,
            MembershipPlanRepository planRepository,
            StudentMembershipRepository membershipRepository,
            PaymentRecordRepository paymentRepository,
            PlatformAccountRepository accountRepository,
            StudentRepository studentRepository
    ) {
        this.libraryRepository = libraryRepository;
        this.planRepository = planRepository;
        this.membershipRepository = membershipRepository;
        this.paymentRepository = paymentRepository;
        this.accountRepository = accountRepository;
        this.studentRepository = studentRepository;
    }

    @Transactional(readOnly = true)
    public List<MembershipPlan> getPlans(Long accountId, Long libraryId) {
        assertLibraryAccess(accountId, libraryId);
        return planRepository.findAllByLibraryIdOrderByName(libraryId);
    }

    @Transactional
    public MembershipPlan createPlan(Long ownerId, Long libraryId,
                                     MembershipPlanRequest request) {
        Library library = libraryRepository.findByIdAndOwnerAccountId(libraryId, ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Library is not assigned to this owner."
                ));

        if (!"APPROVED".equals(library.getApprovalStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Library is not approved."
            );
        }

        String planName = request.name().trim();

        if (planRepository.existsByLibraryIdAndNameIgnoreCase(libraryId, planName)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Membership plan already exists."
            );
        }

        MembershipPlan plan = new MembershipPlan();
        plan.setLibraryId(libraryId);
        plan.setName(planName);
        plan.setDurationDays(request.durationDays());
        plan.setPrice(request.price());

        return planRepository.save(plan);
    }

    @Transactional
    public void setPlanActive(Long ownerId, Long planId, boolean active) {
        MembershipPlan plan = planRepository.findById(planId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Plan not found."
                ));

        libraryRepository.findByIdAndOwnerAccountId(plan.getLibraryId(), ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Plan is not assigned to this owner."
                ));

        plan.setActive(active);
    }

    @Transactional(readOnly = true)
    public List<MembershipResponse> getMemberships(Long accountId, Long libraryId) {
        assertLibraryAccess(accountId, libraryId);

        return membershipRepository.findAllByLibraryIdOrderByValidUntilDesc(libraryId)
                .stream()
                .map(MembershipPaymentService::toResponse)
                .toList();
    }

    @Transactional
    public MembershipResponse createMembership(
            Long accountId,
            Long libraryId,
            MembershipCreateRequest request
    ) {
        assertLibraryAccess(accountId, libraryId);

        if (!studentRepository.existsById(request.studentId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Student not found."
            );
        }

        MembershipPlan plan = planRepository.findByIdAndLibraryId(
                        request.planId(), libraryId
                )
                .filter(MembershipPlan::isActive)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Active plan not found."
                ));

        StudentMembership membership = new StudentMembership();
        membership.setStudentId(request.studentId());
        membership.setLibraryId(libraryId);
        membership.setPlanId(plan.getId());
        membership.setValidFrom(request.validFrom());

        LocalDate validUntil = request.validFrom()
                .plusDays(plan.getDurationDays() - 1L);

        membership.setValidUntil(validUntil);

        membership.setStatus(
                validUntil.isBefore(LocalDate.now()) ? "EXPIRED" : "PENDING"
        );

        return toResponse(membershipRepository.save(membership));
    }

    @Transactional(readOnly = true)
    public List<PaymentRecordResponse> getPayments(Long accountId, Long libraryId) {
        assertLibraryAccess(accountId, libraryId);

        return paymentRepository.findAllByLibraryIdOrderByPaidAtDesc(libraryId)
                .stream()
                .map(MembershipPaymentService::toResponse)
                .toList();
    }

    @Transactional
    public PaymentRecordResponse recordPayment(
            Long accountId,
            Long libraryId,
            OfflinePaymentRequest request
    ) {
        assertLibraryAccess(accountId, libraryId);

        if (!studentRepository.existsById(request.studentId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Student not found."
            );
        }

        StudentMembership membership = null;

        if (request.membershipId() != null) {
            membership = membershipRepository
                    .findByIdAndLibraryId(request.membershipId(), libraryId)
                    .filter(item -> Objects.equals(
                            item.getStudentId(), request.studentId()
                    ))
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Membership does not belong to this student and library."
                    ));
        }

        PaymentRecord payment = new PaymentRecord();
        payment.setLibraryId(libraryId);
        payment.setStudentId(request.studentId());
        payment.setMembershipId(request.membershipId());
        payment.setRecordedBy(accountId);
        payment.setAmount(request.amount());
        payment.setPaidAt(request.paidAt());
        payment.setPaymentMethod(request.paymentMethod());
        payment.setStatus(request.status());
        payment.setNote(
                request.note() == null || request.note().isBlank()
                        ? null : request.note().trim()
        );

        PaymentRecord savedPayment = paymentRepository.save(payment);

        // Update membership after payment verification
        if (membership != null) {
            LocalDate today = LocalDate.now();

            boolean hasPaidPayment =
                    paymentRepository.existsByMembershipIdAndStatus(
                            membership.getId(), "PAID"
                    );

            if (membership.getValidUntil().isBefore(today)) {
                membership.setStatus("EXPIRED");
            } else if (hasPaidPayment) {
                membership.setStatus(
                        membership.getValidFrom().isAfter(today)
                                ? "PENDING" : "ACTIVE"
                );
            } else {
                membership.setStatus("PENDING");
            }
        }

        return toResponse(savedPayment);
    }

    private void assertLibraryAccess(Long accountId, Long libraryId) {
        PlatformAccount account = accountRepository.findById(accountId)
                .filter(PlatformAccount::isActive)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Account is inactive."
                ));

        Library library;

        if (account.getRole() == PlatformRole.OWNER) {
            library = libraryRepository.findByIdAndOwnerAccountId(
                            libraryId, accountId
                    )
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.FORBIDDEN,
                            "Library is not assigned to this owner."
                    ));

        } else if (account.getRole() == PlatformRole.STAFF
                && Objects.equals(account.getLibraryId(), libraryId)) {

            library = libraryRepository.findById(libraryId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Library not found."
                    ));

        } else {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Account cannot access this library."
            );
        }

        if (!"APPROVED".equals(library.getApprovalStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Library is not approved."
            );
        }
    }

    private static MembershipResponse toResponse(StudentMembership membership) {
        LocalDate today = LocalDate.now();

        String status = membership.getStatus();

        if (!"CANCELLED".equals(status)
                && membership.getValidUntil().isBefore(today)) {
            status = "EXPIRED";
        }

        return new MembershipResponse(
                membership.getId(),
                membership.getStudentId(),
                membership.getLibraryId(),
                membership.getPlanId(),
                membership.getValidFrom(),
                membership.getValidUntil(),
                status
        );
    }

    private static PaymentRecordResponse toResponse(PaymentRecord payment) {
        return new PaymentRecordResponse(
                payment.getId(),
                payment.getLibraryId(),
                payment.getStudentId(),
                payment.getMembershipId(),
                payment.getRecordedBy(),
                payment.getAmount(),
                payment.getPaidAt(),
                payment.getPaymentMethod(),
                payment.getStatus(),
                payment.getNote()
        );
    }
}
