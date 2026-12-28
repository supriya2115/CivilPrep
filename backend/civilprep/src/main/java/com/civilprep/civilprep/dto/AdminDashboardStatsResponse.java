package com.civilprep.civilprep.dto;

public record AdminDashboardStatsResponse(
        long totalStudents,
        long totalAdmins,
        long totalLibraries,
        long pendingLibraries,
        long totalBookings
) {
}
