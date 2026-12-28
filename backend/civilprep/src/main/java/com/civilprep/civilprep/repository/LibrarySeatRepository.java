package com.civilprep.civilprep.repository;

import com.civilprep.civilprep.entity.LibrarySeat;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LibrarySeatRepository extends JpaRepository<LibrarySeat, Long> {

    List<LibrarySeat> findAllByLibraryIdOrderBySeatNumber(Long libraryId);

    List<LibrarySeat> findAllByLibraryIdAndActiveTrueOrderBySeatNumber(Long libraryId);

    Optional<LibrarySeat> findByLibraryIdAndSeatNumberAndActiveTrue(
            Long libraryId,
            String seatNumber
    );

    Optional<LibrarySeat> findByIdAndLibraryId(Long id, Long libraryId);

    boolean existsByLibraryIdAndSeatNumberIgnoreCase(Long libraryId, String seatNumber);
}
