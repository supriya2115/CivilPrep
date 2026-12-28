package com.civilprep.civilprep.service;

import com.civilprep.civilprep.dto.LibrarySeatRequest;
import com.civilprep.civilprep.dto.LibrarySeatResponse;
import com.civilprep.civilprep.entity.Library;
import com.civilprep.civilprep.entity.LibrarySeat;
import com.civilprep.civilprep.entity.PlatformAccount;
import com.civilprep.civilprep.entity.PlatformRole;
import com.civilprep.civilprep.entity.SeatType;
import com.civilprep.civilprep.repository.LibraryRepository;
import com.civilprep.civilprep.repository.LibrarySeatRepository;
import com.civilprep.civilprep.repository.PlatformAccountRepository;
import com.civilprep.civilprep.repository.SeatBookingRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class LibrarySeatService {

    private final LibrarySeatRepository seatRepository;
    private final LibraryRepository libraryRepository;
    private final SeatBookingRepository bookingRepository;
    private final PlatformAccountRepository accountRepository;

    public LibrarySeatService(
            LibrarySeatRepository seatRepository,
            LibraryRepository libraryRepository,
            SeatBookingRepository bookingRepository,
            PlatformAccountRepository accountRepository
    ) {
        this.seatRepository = seatRepository;
        this.libraryRepository = libraryRepository;
        this.bookingRepository = bookingRepository;
        this.accountRepository = accountRepository;
    }

    @Transactional(readOnly = true)
    public List<LibrarySeatResponse> getAvailability(
            Long libraryId,
            LocalDate bookingDate,
            String timeSlot
    ) {
        libraryRepository.findDiscoverableById(libraryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Approved library not found."
                ));
        Set<String> bookedSeats = bookingRepository
                .findByLibraryIdAndBookingDateAndTimeSlotAndStatus(
                        libraryId,
                        bookingDate,
                        timeSlot,
                        "CONFIRMED"
                )
                .stream()
                .map(booking -> booking.getSeatNumber().toUpperCase(Locale.ROOT))
                .collect(Collectors.toSet());

        return seatRepository.findAllByLibraryIdAndActiveTrueOrderBySeatNumber(libraryId)
                .stream()
                .map(seat -> toResponse(
                        seat,
                        !bookedSeats.contains(seat.getSeatNumber().toUpperCase(Locale.ROOT))
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LibrarySeatResponse> getSeatsForOwner(Long ownerId, Long libraryId) {
        ownedLibrary(ownerId, libraryId);
        return listSeats(libraryId);
    }

    @Transactional(readOnly = true)
    public List<LibrarySeatResponse> getSeatsForAdmin(Long libraryId) {
        requireLibrary(libraryId);
        return seatRepository.findAllByLibraryIdOrderBySeatNumber(libraryId)
                .stream()
                .map(seat -> toResponse(seat, seat.isActive()))
                .toList();
    }

    @Transactional
    public LibrarySeatResponse addSeatForOwner(
            Long ownerId,
            Long libraryId,
            LibrarySeatRequest request
    ) {
        Library library = ownedLibrary(ownerId, libraryId);
        requireApproved(library);
        return addSeat(libraryId, request);
    }

    @Transactional
    public LibrarySeatResponse addSeatForAdmin(Long libraryId, LibrarySeatRequest request) {
        requireLibrary(libraryId);
        return addSeat(libraryId, request);
    }

    @Transactional
    public void setSeatActiveForOwner(Long ownerId, Long seatId, boolean active) {
        LibrarySeat seat = requireSeat(seatId);
        requireApproved(ownedLibrary(ownerId, seat.getLibraryId()));
        updateSeatActive(seat, active);
    }

    @Transactional
    public void setSeatActiveForAdmin(Long seatId, boolean active) {
        updateSeatActive(requireSeat(seatId), active);
    }

    @Transactional
    public void setSeatActiveForStaff(Long staffId, Long seatId, boolean active) {
        PlatformAccount staff = accountRepository.findById(staffId)
                .filter(account -> account.getRole() == PlatformRole.STAFF && account.isActive())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Active staff account required."
                ));
        LibrarySeat seat = requireSeat(seatId);
        if (!seat.getLibraryId().equals(staff.getLibraryId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Seat not found."
            );
        }
        requireApproved(requireLibrary(staff.getLibraryId()));
        updateSeatActive(seat, active);
    }

    @Transactional(readOnly = true)
    public LibrarySeat getActiveSeatForBooking(Long libraryId, String seatNumber) {
        return seatRepository.findByLibraryIdAndSeatNumberAndActiveTrue(
                        libraryId,
                        seatNumber.trim()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This seat is not active in the selected library."
                ));
    }

    private List<LibrarySeatResponse> listSeats(Long libraryId) {
        return seatRepository.findAllByLibraryIdOrderBySeatNumber(libraryId)
                .stream()
                .map(seat -> toResponse(seat, seat.isActive()))
                .toList();
    }

    private LibrarySeatResponse addSeat(Long libraryId, LibrarySeatRequest request) {
        String seatNumber = request.getSeatNumber().trim().toUpperCase(Locale.ROOT);
        if (seatRepository.existsByLibraryIdAndSeatNumberIgnoreCase(libraryId, seatNumber)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A seat with this number already exists in the library."
            );
        }

        LibrarySeat seat = new LibrarySeat();
        seat.setLibraryId(libraryId);
        seat.setSeatNumber(seatNumber);
        seat.setSeatType(SeatType.valueOf(request.getSeatType().toUpperCase(Locale.ROOT)));
        seat.setActive(true);
        return toResponse(seatRepository.save(seat), true);
    }

    private void updateSeatActive(LibrarySeat seat, boolean active) {
        if (seat.isActive() == active) {
            return;
        }
        if (!active && bookingRepository
                .existsByLibraryIdAndSeatNumberAndStatusAndBookingDateGreaterThanEqual(
                        seat.getLibraryId(),
                        seat.getSeatNumber(),
                        "CONFIRMED",
                        LocalDate.now()
                )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Seat has a confirmed booking today or later and cannot be deactivated."
            );
        }
        seat.setActive(active);
        seatRepository.save(seat);
    }

    private Library ownedLibrary(Long ownerId, Long libraryId) {
        return libraryRepository.findByIdAndOwnerAccountId(libraryId, ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Library not found."
                ));
    }

    private Library requireLibrary(Long libraryId) {
        return libraryRepository.findById(libraryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Library not found."
                ));
    }

    private LibrarySeat requireSeat(Long seatId) {
        return seatRepository.findById(seatId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Seat not found."
                ));
    }

    private static void requireApproved(Library library) {
        if (library.getApprovalStatus() != null
                && !"APPROVED".equals(library.getApprovalStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Seat inventory can only be managed after library approval."
            );
        }
    }

    private static LibrarySeatResponse toResponse(LibrarySeat seat, boolean available) {
        return new LibrarySeatResponse(
                seat.getId(),
                seat.getSeatNumber(),
                seat.getSeatType().name(),
                seat.isActive(),
                available
        );
    }
}
