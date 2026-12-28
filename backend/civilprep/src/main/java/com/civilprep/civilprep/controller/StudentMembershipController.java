
package com.civilprep.civilprep.controller;

import com.civilprep.civilprep.dto.MembershipResponse;
import com.civilprep.civilprep.dto.StudentMembershipRequest;
import com.civilprep.civilprep.entity.MembershipPlan;
import com.civilprep.civilprep.security.StudentPrincipal;
import com.civilprep.civilprep.service.StudentMembershipService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/students/memberships")
public class StudentMembershipController {

    private final StudentMembershipService membershipService;

    public StudentMembershipController(
            StudentMembershipService membershipService
    ) {
        this.membershipService = membershipService;
    }

    // View active plans of a library
    @GetMapping("/libraries/{libraryId}/plans")
    public List<MembershipPlan> getAvailablePlans(
            @PathVariable Long libraryId,
            @AuthenticationPrincipal StudentPrincipal student
    ) {
        return membershipService.getAvailablePlans(libraryId);
    }

    // Request a membership
    @PostMapping("/libraries/{libraryId}/request")
    public ResponseEntity<MembershipResponse> requestMembership(
            @PathVariable Long libraryId,
            @AuthenticationPrincipal StudentPrincipal student,
            @Valid @RequestBody StudentMembershipRequest request
    ) {
        MembershipResponse response =
                membershipService.requestMembership(
                        student.id(),
                        libraryId,
                        request
                );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // View logged-in student's memberships
    @GetMapping("/mine")
    public List<MembershipResponse> getMyMemberships(
            @AuthenticationPrincipal StudentPrincipal student
    ) {
        return membershipService.getMyMemberships(student.id());
    }
}
