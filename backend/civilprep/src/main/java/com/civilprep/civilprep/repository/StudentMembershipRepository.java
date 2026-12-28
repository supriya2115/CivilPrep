
package com.civilprep.civilprep.repository;

import com.civilprep.civilprep.entity.StudentMembership;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface StudentMembershipRepository extends JpaRepository<StudentMembership, Long> {

    List<StudentMembership> findAllByLibraryIdOrderByValidUntilDesc(Long libraryId);

    Optional<StudentMembership> findByIdAndLibraryId(Long id, Long libraryId);

    // Student's own memberships
    List<StudentMembership> findAllByStudentIdOrderByCreatedAtDesc(Long studentId);

    @Query("""
            SELECT CASE WHEN COUNT(m) > 0 THEN true ELSE false END
            FROM StudentMembership m
            WHERE m.studentId = :studentId
            AND m.libraryId = :libraryId
            AND m.status = 'ACTIVE'
            AND m.validFrom <= :today
            AND m.validUntil >= :today
            AND EXISTS (
                SELECT p.id
                FROM PaymentRecord p
                WHERE p.membershipId = m.id
                AND p.status = 'PAID'
            )
            """)
    boolean hasActivePaidMembership(
            @Param("studentId") Long studentId,
            @Param("libraryId") Long libraryId,
            @Param("today") LocalDate today
    );
}