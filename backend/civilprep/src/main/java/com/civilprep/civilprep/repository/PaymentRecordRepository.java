package com.civilprep.civilprep.repository;

import com.civilprep.civilprep.entity.PaymentRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRecordRepository extends JpaRepository<PaymentRecord, Long> {

    // Get all payments of a library
    List<PaymentRecord> findAllByLibraryIdOrderByPaidAtDesc(Long libraryId);

    // Check whether membership has a PAID payment
    boolean existsByMembershipIdAndStatus(
            Long membershipId,
            String status
    );

    // Get latest payment for a membership with given status
    Optional<PaymentRecord> findFirstByMembershipIdAndStatusOrderByPaidAtDesc(
            Long membershipId,
            String status
    );
}