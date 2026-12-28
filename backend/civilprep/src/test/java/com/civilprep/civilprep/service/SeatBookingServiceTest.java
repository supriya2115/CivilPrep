
package com.civilprep.civilprep.service;

import com.civilprep.civilprep.dto.SeatBookingRequest;
import com.civilprep.civilprep.dto.SeatBookingResponse;
import com.civilprep.civilprep.entity.Library;
import com.civilprep.civilprep.entity.LibrarySeat;
import com.civilprep.civilprep.entity.SeatBooking;
import com.civilprep.civilprep.entity.Student;
import com.civilprep.civilprep.repository.LibraryRepository;
import com.civilprep.civilprep.repository.SeatBookingRepository;
import com.civilprep.civilprep.repository.StudentMembershipRepository;
import com.civilprep.civilprep.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class SeatBookingServiceTest {

    private SeatBookingRepository bookingRepository;
    private StudentRepository studentRepository;
    private LibraryRepository libraryRepository;
    private LibrarySeatService librarySeatService;
    private StudentMembershipRepository membershipRepository;
    private SeatBookingService bookingService;

    @BeforeEach
    void setUp() {
        bookingRepository = mock(SeatBookingRepository.class);
        studentRepository = mock(StudentRepository.class);
        libraryRepository = mock(LibraryRepository.class);
        librarySeatService = mock(LibrarySeatService.class);
        membershipRepository = mock(StudentMembershipRepository.class);

        bookingService = new SeatBookingService(
                bookingRepository,
                studentRepository,
                libraryRepository,
                librarySeatService,
                membershipRepository
        );
    }

    @Test
    void cancellationMarksOnlyTheOwningStudentsBookingCancelled() {
        SeatBooking booking = new SeatBooking();
        booking.setStatus("CONFIRMED");
        booking.setBookingDate(LocalDate.now().plusDays(1));

        when(bookingRepository.findByIdAndStudentId(12L, 7L))
                .thenReturn(Optional.of(booking));

        bookingService.cancelBooking(7L, 12L);

        assertEquals("CANCELLED", booking.getStatus());
        verify(bookingRepository).save(booking);
    }

    @Test
    void cancellationDoesNotChangeABookingOwnedByAnotherStudent() {
        when(bookingRepository.findByIdAndStudentId(12L, 7L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.cancelBooking(7L, 12L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(bookingRepository, never()).save(any(SeatBooking.class));
    }

    @Test
    void cancellationReturnsConflictForPastBookings() {
        SeatBooking booking = new SeatBooking();
        booking.setStatus("CONFIRMED");
        booking.setBookingDate(LocalDate.now().minusDays(1));

        when(bookingRepository.findByIdAndStudentId(12L, 7L))
                .thenReturn(Optional.of(booking));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.cancelBooking(7L, 12L)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(bookingRepository, never()).save(any(SeatBooking.class));
    }

    @Test
    void aCancelledSeatCanBeBookedAgainWithoutViolatingTheUniqueSeatConstraint() {
        Student student = new Student();
        student.setId(7L);

        Library library = new Library();
        library.setId(9L);
        library.setLibraryName("CivilPrep Library");

        LocalDate bookingDate = LocalDate.now().plusDays(1);

        // Student has an active and paid membership
        when(membershipRepository.hasActivePaidMembership(
                7L, 9L, bookingDate
        )).thenReturn(true);

        SeatBooking cancelledBooking = new SeatBooking();
        cancelledBooking.setStatus("CANCELLED");

        when(bookingRepository.existsByLibraryIdAndBookingDateAndTimeSlotAndSeatNumberAndStatus(
                9L, bookingDate, "Morning", "A01", "CONFIRMED"
        )).thenReturn(false);

        when(bookingRepository.findByLibraryIdAndBookingDateAndTimeSlotAndSeatNumber(
                9L, bookingDate, "Morning", "A01"
        )).thenReturn(Optional.of(cancelledBooking));

        when(studentRepository.findById(7L))
                .thenReturn(Optional.of(student));

        when(libraryRepository.findDiscoverableById(9L))
                .thenReturn(Optional.of(library));

        LibrarySeat seat = new LibrarySeat();
        seat.setLibraryId(9L);
        seat.setSeatNumber("A01");

        when(librarySeatService.getActiveSeatForBooking(9L, "A01"))
                .thenReturn(seat);

        when(bookingRepository.save(cancelledBooking))
                .thenReturn(cancelledBooking);

        SeatBookingRequest request = new SeatBookingRequest();
        request.setLibraryId(9L);
        request.setBookingDate(bookingDate);
        request.setTimeSlot("Morning");
        request.setSeatNumber("A01");

        SeatBookingResponse response =
                bookingService.createBooking(7L, request);

        assertEquals("CONFIRMED", response.getStatus());
        assertEquals(student, cancelledBooking.getStudent());

        verify(membershipRepository).hasActivePaidMembership(
                7L, 9L, bookingDate
        );
        verify(bookingRepository).save(cancelledBooking);
    }
}
