
package com.civilprep.civilprep.repository;
import java.util.List;
import com.civilprep.civilprep.entity.SeatBooking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface SeatBookingRepository
        extends JpaRepository<SeatBooking, Long> {

    boolean existsByLibraryIdAndBookingDateAndTimeSlotAndSeatNumberAndStatus(
            Long libraryId,
            LocalDate bookingDate,
            String timeSlot,
            String seatNumber,
            String status
    );

    Optional<SeatBooking> findByLibraryIdAndBookingDateAndTimeSlotAndSeatNumber(
            Long libraryId,
            LocalDate bookingDate,
            String timeSlot,
            String seatNumber
    );
    List<SeatBooking> findByLibraryIdAndBookingDateAndTimeSlotAndStatus(
        Long libraryId,
        LocalDate bookingDate,
        String timeSlot,
        String status
);
List<SeatBooking> findByStudentId(Long studentId);

    Optional<SeatBooking> findByIdAndStudentId(Long id, Long studentId);

    List<SeatBooking> findAllByLibraryIdOrderByBookingDateDescCreatedAtDesc(Long libraryId);

    Optional<SeatBooking> findByIdAndLibraryId(Long id, Long libraryId);

    boolean existsByLibraryIdAndSeatNumberAndStatusAndBookingDateGreaterThanEqual(
            Long libraryId,
            String seatNumber,
            String status,
            LocalDate bookingDate
    );
}

