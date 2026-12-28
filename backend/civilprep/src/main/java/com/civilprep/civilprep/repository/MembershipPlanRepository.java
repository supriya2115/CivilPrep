package com.civilprep.civilprep.repository;

import com.civilprep.civilprep.entity.MembershipPlan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MembershipPlanRepository extends JpaRepository<MembershipPlan, Long> {

    List<MembershipPlan> findAllByLibraryIdOrderByName(Long libraryId);

    List<MembershipPlan> findAllByLibraryIdAndActiveTrueOrderByName(Long libraryId);

    Optional<MembershipPlan> findByIdAndLibraryId(Long id, Long libraryId);

    boolean existsByLibraryIdAndNameIgnoreCase(Long libraryId, String name);
}
