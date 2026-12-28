
package com.civilprep.civilprep.service;

import com.civilprep.civilprep.dto.MembershipResponse;
import com.civilprep.civilprep.dto.StudentMembershipRequest;
import com.civilprep.civilprep.entity.Library;
import com.civilprep.civilprep.entity.MembershipPlan;
import com.civilprep.civilprep.entity.StudentMembership;
import com.civilprep.civilprep.repository.LibraryRepository;
import com.civilprep.civilprep.repository.MembershipPlanRepository;
import com.civilprep.civilprep.repository.StudentMembershipRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
public class StudentMembershipService {

    private final LibraryRepository libraryRepository;
    private final MembershipPlanRepository planRepository;
    private final StudentMembershipRepository membershipRepository;

    public StudentMembershipService(
            LibraryRepository libraryRepository,
            MembershipPlanRepository planRepository,
            StudentMembershipRepository membershipRepository
    ) {
        this.libraryRepository = libraryRepository;
        this.planRepository = planRepository;
        this.membershipRepository = membershipRepository;
    }

    // Student can view active plans of an approved library
    @Transactional(readOnly = true)
    public List<MembershipPlan> getAvailablePlans(Long libraryId) {

        Library library = libraryRepository.findDiscoverableById(libraryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Approved library not found."
                ));

        return planRepository
                .findAllByLibraryIdAndActiveTrueOrderByName(library.getId());
    }

    // Student requests a membership
    @Transactional
    public MembershipResponse requestMembership(
            Long studentId,
            Long libraryId,
            StudentMembershipRequest request
    ) {

        Library library = libraryRepository.findDiscoverableById(libraryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Approved library not found."
                ));

        MembershipPlan plan = planRepository
                .findByIdAndLibraryId(request.planId(), library.getId())
                .filter(MembershipPlan::isActive)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Active membership plan not found."
                ));

        LocalDate validFrom = LocalDate.now();

        LocalDate validUntil = validFrom.plusDays(
                plan.getDurationDays() - 1L
        );

        StudentMembership membership = new StudentMembership();
        membership.setStudentId(studentId);
        membership.setLibraryId(library.getId());
        membership.setPlanId(plan.getId());
        membership.setValidFrom(validFrom);
        membership.setValidUntil(validUntil);
        membership.setStatus("PENDING");

        StudentMembership saved = membershipRepository.save(membership);

        return new MembershipResponse(
                saved.getId(),
                saved.getStudentId(),
                saved.getLibraryId(),
                saved.getPlanId(),
                saved.getValidFrom(),
                saved.getValidUntil(),
                saved.getStatus()
        );
    }

    // Student can view only their own memberships
    @Transactional(readOnly = true)
    public List<MembershipResponse> getMyMemberships(Long studentId) {

        LocalDate today = LocalDate.now();

        return membershipRepository
                .findAllByStudentIdOrderByCreatedAtDesc(studentId)
                .stream()
                .map(membership -> {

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
                })
                .toList();
    }
}
