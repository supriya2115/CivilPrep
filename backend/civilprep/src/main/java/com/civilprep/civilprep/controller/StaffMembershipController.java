package com.civilprep.civilprep.controller;

import com.civilprep.civilprep.dto.MembershipCreateRequest;
import com.civilprep.civilprep.dto.MembershipResponse;
import com.civilprep.civilprep.dto.OfflinePaymentRequest;
import com.civilprep.civilprep.dto.PaymentRecordResponse;
import com.civilprep.civilprep.entity.MembershipPlan;
import com.civilprep.civilprep.security.PlatformAccountPrincipal;
import com.civilprep.civilprep.service.MembershipPaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/staff")
public class StaffMembershipController {

    private final MembershipPaymentService membershipPaymentService;

    public StaffMembershipController(MembershipPaymentService membershipPaymentService) {
        this.membershipPaymentService = membershipPaymentService;
    }

    @GetMapping("/plans")
    public List<MembershipPlan> getPlans(
            @AuthenticationPrincipal PlatformAccountPrincipal staff
    ) {
        return membershipPaymentService.getPlans(staff.id(), staff.libraryId());
    }

    @GetMapping("/memberships")
    public List<MembershipResponse> getMemberships(
            @AuthenticationPrincipal PlatformAccountPrincipal staff
    ) {
        return membershipPaymentService.getMemberships(staff.id(), staff.libraryId());
    }

    @PostMapping("/memberships")
    public ResponseEntity<MembershipResponse> createMembership(
            @AuthenticationPrincipal PlatformAccountPrincipal staff,
            @Valid @RequestBody MembershipCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                membershipPaymentService.createMembership(staff.id(), staff.libraryId(), request)
        );
    }

    @GetMapping("/payments")
    public List<PaymentRecordResponse> getPayments(
            @AuthenticationPrincipal PlatformAccountPrincipal staff
    ) {
        return membershipPaymentService.getPayments(staff.id(), staff.libraryId());
    }

    @PostMapping("/payments")
    public ResponseEntity<PaymentRecordResponse> recordPayment(
            @AuthenticationPrincipal PlatformAccountPrincipal staff,
            @Valid @RequestBody OfflinePaymentRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                membershipPaymentService.recordPayment(staff.id(), staff.libraryId(), request)
        );
    }
}
