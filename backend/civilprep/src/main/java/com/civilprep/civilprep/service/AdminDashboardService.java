package com.civilprep.civilprep.service;

import com.civilprep.civilprep.dto.AdminDashboardStatsResponse;
import com.civilprep.civilprep.entity.PlatformRole;
import com.civilprep.civilprep.repository.LibraryRepository;
import com.civilprep.civilprep.repository.PlatformAccountRepository;
import com.civilprep.civilprep.repository.SeatBookingRepository;
import com.civilprep.civilprep.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminDashboardService {

    private final StudentRepository studentRepository;
    private final PlatformAccountRepository accountRepository;
    private final LibraryRepository libraryRepository;
    private final SeatBookingRepository bookingRepository;

    public AdminDashboardService(
            StudentRepository studentRepository,
            PlatformAccountRepository accountRepository,
            LibraryRepository libraryRepository,
            SeatBookingRepository bookingRepository
    ) {
        this.studentRepository = studentRepository;
        this.accountRepository = accountRepository;
        this.libraryRepository = libraryRepository;
        this.bookingRepository = bookingRepository;
    }

    @Transactional(readOnly = true)
    public AdminDashboardStatsResponse getStats() {
        return new AdminDashboardStatsResponse(
                studentRepository.count(),
                accountRepository.countByRole(PlatformRole.ADMIN),
                libraryRepository.count(),
                libraryRepository.countByApprovalStatus("PENDING"),
                bookingRepository.count()
        );
    }
}
