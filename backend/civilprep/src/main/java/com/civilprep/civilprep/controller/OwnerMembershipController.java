package com.civilprep.civilprep.controller;

import com.civilprep.civilprep.dto.AccountActivationRequest;
import com.civilprep.civilprep.dto.MembershipCreateRequest;
import com.civilprep.civilprep.dto.MembershipPlanRequest;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/owner/libraries/{libraryId}")
public class OwnerMembershipController {

    private final MembershipPaymentService membershipPaymentService;

    public OwnerMembershipController(MembershipPaymentService membershipPaymentService) {
        this.membershipPaymentService = membershipPaymentService;
    }

    @GetMapping("/plans")
    public List<MembershipPlan> getPlans(
            @AuthenticationPrincipal PlatformAccountPrincipal owner,
            @PathVariable Long libraryId
    ) {
        return membershipPaymentService.getPlans(owner.id(), libraryId);
    }

    @PostMapping("/plans")
    public ResponseEntity<MembershipPlan> createPlan(
            @AuthenticationPrincipal PlatformAccountPrincipal owner,
            @PathVariable Long libraryId,
            @Valid @RequestBody MembershipPlanRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(membershipPaymentService.createPlan(owner.id(), libraryId, request));
    }

    @PatchMapping("/plans/{planId}/active")
    public ResponseEntity<Void> setPlanActive(
            @AuthenticationPrincipal PlatformAccountPrincipal owner,
            @PathVariable Long planId,
            @Valid @RequestBody AccountActivationRequest request
    ) {
        membershipPaymentService.setPlanActive(owner.id(), planId, request.getActive());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/memberships")
    public List<MembershipResponse> getMemberships(
            @AuthenticationPrincipal PlatformAccountPrincipal owner,
            @PathVariable Long libraryId
    ) {
        return membershipPaymentService.getMemberships(owner.id(), libraryId);
    }

    @PostMapping("/memberships")
    public ResponseEntity<MembershipResponse> createMembership(
            @AuthenticationPrincipal PlatformAccountPrincipal owner,
            @PathVariable Long libraryId,
            @Valid @RequestBody MembershipCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                membershipPaymentService.createMembership(owner.id(), libraryId, request)
        );
    }

    @GetMapping("/payments")
    public List<PaymentRecordResponse> getPayments(
            @AuthenticationPrincipal PlatformAccountPrincipal owner,
            @PathVariable Long libraryId
    ) {
        return membershipPaymentService.getPayments(owner.id(), libraryId);
    }

    @PostMapping("/payments")
    public ResponseEntity<PaymentRecordResponse> recordPayment(
            @AuthenticationPrincipal PlatformAccountPrincipal owner,
            @PathVariable Long libraryId,
            @Valid @RequestBody OfflinePaymentRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                membershipPaymentService.recordPayment(owner.id(), libraryId, request)
        );
    }
}
