package com.civilprep.civilprep.service;

import com.civilprep.civilprep.entity.Library;
import com.civilprep.civilprep.entity.LibrarySeat;
import com.civilprep.civilprep.entity.SeatBooking;
import com.civilprep.civilprep.repository.LibraryRepository;
import com.civilprep.civilprep.repository.LibrarySeatRepository;
import com.civilprep.civilprep.repository.PlatformAccountRepository;
import com.civilprep.civilprep.repository.SeatBookingRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

@ExtendWith(MockitoExtension.class)
class LibrarySeatServiceTest {

    @Mock
    private LibrarySeatRepository seatRepository;

    @Mock
    private LibraryRepository libraryRepository;

    @Mock
    private SeatBookingRepository bookingRepository;

    @Mock
    private PlatformAccountRepository accountRepository;

    @Test
    void availabilityComesFromConfiguredSeatsAndBookings() {
        Library library = new Library();
        library.setId(8L);
        LibrarySeat seat1 = seat(8L, "A1");
        LibrarySeat seat2 = seat(8L, "A2");
        SeatBooking booking = new SeatBooking();
        booking.setSeatNumber("A1");
        when(libraryRepository.findDiscoverableById(8L)).thenReturn(Optional.of(library));
        when(bookingRepository.findByLibraryIdAndBookingDateAndTimeSlotAndStatus(
                8L, LocalDate.now(), "Morning", "CONFIRMED"
        )).thenReturn(List.of(booking));
        when(seatRepository.findAllByLibraryIdAndActiveTrueOrderBySeatNumber(8L))
                .thenReturn(List.of(seat1, seat2));

        var result = new LibrarySeatService(
                seatRepository,
                libraryRepository,
                bookingRepository,
                accountRepository
        ).getAvailability(8L, LocalDate.now(), "Morning");

        assertEquals(2, result.size());
        assertFalse(result.get(0).available());
        assertTrue(result.get(1).available());
    }

    @Test
    void ownerCannotDeactivateSeatInAnotherLibrary() {
        LibrarySeat seat = seat(99L, "B1");
        when(seatRepository.findById(3L)).thenReturn(Optional.of(seat));
        when(libraryRepository.findByIdAndOwnerAccountId(99L, 7L))
                .thenReturn(Optional.empty());

        LibrarySeatService service = new LibrarySeatService(
                seatRepository,
                libraryRepository,
                bookingRepository,
                accountRepository
        );

        assertThrows(ResponseStatusException.class,
                () -> service.setSeatActiveForOwner(7L, 3L, false));
        verify(seatRepository, never()).save(any(LibrarySeat.class));
    }

    @Test
    void seatWithFutureConfirmedBookingCannotBeDeactivated() {
        LibrarySeat seat = seat(99L, "B1");
        when(seatRepository.findById(3L)).thenReturn(Optional.of(seat));
        when(bookingRepository.existsByLibraryIdAndSeatNumberAndStatusAndBookingDateGreaterThanEqual(
                99L, "B1", "CONFIRMED", LocalDate.now()
        )).thenReturn(true);

        LibrarySeatService service = new LibrarySeatService(
                seatRepository,
                libraryRepository,
                bookingRepository,
                accountRepository
        );

        assertThrows(ResponseStatusException.class,
                () -> service.setSeatActiveForAdmin(3L, false));
        assertTrue(seat.isActive());
        verify(seatRepository, never()).save(any(LibrarySeat.class));
    }

    private static LibrarySeat seat(Long libraryId, String seatNumber) {
        LibrarySeat seat = new LibrarySeat();
        seat.setLibraryId(libraryId);
        seat.setSeatNumber(seatNumber);
        seat.setActive(true);
        return seat;
    }
}
