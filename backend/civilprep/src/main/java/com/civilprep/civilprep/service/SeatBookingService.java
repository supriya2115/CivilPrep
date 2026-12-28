
package com.civilprep.civilprep.service;

import com.civilprep.civilprep.dto.SeatBookingRequest;
import com.civilprep.civilprep.dto.SeatBookingResponse;
import com.civilprep.civilprep.dto.AdminBookingResponse;
import com.civilprep.civilprep.entity.Library;
import com.civilprep.civilprep.entity.SeatBooking;
import com.civilprep.civilprep.entity.Student;
import com.civilprep.civilprep.repository.LibraryRepository;
import com.civilprep.civilprep.repository.SeatBookingRepository;
import com.civilprep.civilprep.repository.StudentMembershipRepository;
import com.civilprep.civilprep.repository.StudentRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class SeatBookingService {

    private final SeatBookingRepository seatBookingRepository;
    private final StudentRepository studentRepository;
    private final LibraryRepository libraryRepository;
    private final LibrarySeatService librarySeatService;
    private final StudentMembershipRepository membershipRepository;

    public SeatBookingService(
            SeatBookingRepository seatBookingRepository,
            StudentRepository studentRepository,
            LibraryRepository libraryRepository,
            LibrarySeatService librarySeatService,
            StudentMembershipRepository membershipRepository) {

        this.seatBookingRepository = seatBookingRepository;
        this.studentRepository = studentRepository;
        this.libraryRepository = libraryRepository;
        this.librarySeatService = librarySeatService;
        this.membershipRepository = membershipRepository;
    }

    @Transactional
    public SeatBookingResponse createBooking(
            Long studentId,
            SeatBookingRequest request) {

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Student not found."
                ));

        Library library = libraryRepository
                .findDiscoverableById(request.getLibraryId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Approved library not found."
                ));

        // Check active and paid membership for this library
        boolean hasMembership =
                membershipRepository.hasActivePaidMembership(
                        studentId,
                        library.getId(),
                        request.getBookingDate()
                );

        if (!hasMembership) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Active paid membership is required to book a seat in this library."
            );
        }

        var seat = librarySeatService.getActiveSeatForBooking(
                library.getId(),
                request.getSeatNumber()
        );

        boolean alreadyBooked =
                seatBookingRepository
                        .existsByLibraryIdAndBookingDateAndTimeSlotAndSeatNumberAndStatus(
                                request.getLibraryId(),
                                request.getBookingDate(),
                                request.getTimeSlot(),
                                request.getSeatNumber(),
                                "CONFIRMED"
                        );

        if (alreadyBooked) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This seat is already booked for the selected date and time."
            );
        }

        Optional<SeatBooking> existingBooking =
                seatBookingRepository
                        .findByLibraryIdAndBookingDateAndTimeSlotAndSeatNumber(
                                request.getLibraryId(),
                                request.getBookingDate(),
                                request.getTimeSlot(),
                                request.getSeatNumber()
                        );

        if (existingBooking.isPresent()
                && !"CANCELLED".equals(existingBooking.get().getStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This seat cannot be booked for the selected date and time."
            );
        }

        SeatBooking booking =
                existingBooking.orElseGet(SeatBooking::new);

        booking.setStudent(student);
        booking.setLibrary(library);
        booking.setLibrarySeat(seat);
        booking.setSeatNumber(request.getSeatNumber());
        booking.setBookingDate(request.getBookingDate());
        booking.setTimeSlot(request.getTimeSlot());
        booking.setStatus("CONFIRMED");

        SeatBooking savedBooking =
                seatBookingRepository.save(booking);

        return new SeatBookingResponse(
                savedBooking.getId(),
                student.getId(),
                library.getId(),
                library.getLibraryName(),
                savedBooking.getSeatNumber(),
                savedBooking.getBookingDate(),
                savedBooking.getTimeSlot(),
                savedBooking.getStatus(),
                "Seat booked successfully!"
        );
    }

    public List<String> getBookedSeats(
            Long libraryId,
            LocalDate bookingDate,
            String timeSlot) {

        return seatBookingRepository
                .findByLibraryIdAndBookingDateAndTimeSlotAndStatus(
                        libraryId,
                        bookingDate,
                        timeSlot,
                        "CONFIRMED"
                )
                .stream()
                .map(SeatBooking::getSeatNumber)
                .collect(Collectors.toList());
    }

    public List<SeatBookingResponse> getStudentBookings(Long studentId) {

        return seatBookingRepository.findByStudentId(studentId)
                .stream()
                .map(booking -> new SeatBookingResponse(
                        booking.getId(),
                        booking.getStudent().getId(),
                        booking.getLibrary().getId(),
                        booking.getLibrary().getLibraryName(),
                        booking.getSeatNumber(),
                        booking.getBookingDate(),
                        booking.getTimeSlot(),
                        booking.getStatus(),
                        "Booking details fetched successfully."
                ))
                .collect(Collectors.toList());
    }

    public List<AdminBookingResponse> getAllBookingsForAdmin() {

        return mapAdminBookings(seatBookingRepository.findAll(
                Sort.by(Sort.Direction.DESC, "bookingDate")
                        .and(Sort.by(Sort.Direction.DESC, "createdAt"))
        ));
    }

    public List<AdminBookingResponse> getLibraryBookings(Long libraryId) {

        return mapAdminBookings(
                seatBookingRepository
                        .findAllByLibraryIdOrderByBookingDateDescCreatedAtDesc(libraryId)
        );
    }

    private List<AdminBookingResponse> mapAdminBookings(
            List<SeatBooking> bookings) {

        return bookings.stream()
                .map(booking -> new AdminBookingResponse(
                        booking.getId(),
                        booking.getStudent().getId(),
                        booking.getStudent().getFullName(),
                        booking.getStudent().getEmail(),
                        booking.getLibrary().getLibraryName(),
                        booking.getSeatNumber(),
                        booking.getBookingDate(),
                        booking.getTimeSlot(),
                        booking.getStatus()
                ))
                .toList();
    }

    @Transactional
    public void cancelBookingAsAdmin(Long bookingId) {

        SeatBooking booking = seatBookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Booking not found."
                ));

        if (!"CONFIRMED".equals(booking.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only confirmed bookings can be cancelled."
            );
        }

        booking.setStatus("CANCELLED");
        seatBookingRepository.save(booking);
    }

    @Transactional
    public void cancelBookingAsLibraryStaff(
            Long libraryId,
            Long bookingId) {

        SeatBooking booking = seatBookingRepository
                .findByIdAndLibraryId(bookingId, libraryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Booking not found."
                ));

        if (!"CONFIRMED".equals(booking.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only confirmed bookings can be cancelled."
            );
        }

        booking.setStatus("CANCELLED");
        seatBookingRepository.save(booking);
    }

    @Transactional
    public void cancelBooking(Long studentId, Long bookingId) {

        SeatBooking booking = seatBookingRepository
                .findByIdAndStudentId(bookingId, studentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Booking not found."
                ));

        if (!"CONFIRMED".equals(booking.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only confirmed bookings can be cancelled."
            );
        }

        if (booking.getBookingDate().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Past bookings cannot be cancelled."
            );
        }

        booking.setStatus("CANCELLED");
        seatBookingRepository.save(booking);
    }
}
