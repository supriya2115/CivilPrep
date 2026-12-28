package com.civilprep.civilprep.controller;

import com.civilprep.civilprep.dto.MockTestAttemptDetailResponse;
import com.civilprep.civilprep.dto.MockTestAttemptResponse;
import com.civilprep.civilprep.security.StudentPrincipal;
import com.civilprep.civilprep.service.MockTestService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/mock-test-attempts")
public class MockTestAttemptController {

    private final MockTestService mockTestService;

    public MockTestAttemptController(MockTestService mockTestService) {
        this.mockTestService = mockTestService;
    }

    @GetMapping("/mine")
    public ResponseEntity<List<MockTestAttemptResponse>> getMyAttempts(
            @AuthenticationPrincipal StudentPrincipal student
    ) {
        return ResponseEntity.ok(mockTestService.getStudentAttempts(student.id()));
    }

    @GetMapping("/{attemptId}")
    public ResponseEntity<MockTestAttemptDetailResponse> getAttempt(
            @AuthenticationPrincipal StudentPrincipal student,
            @PathVariable Long attemptId
    ) {
        return ResponseEntity.ok(
                mockTestService.getAttempt(student.id(), attemptId)
        );
    }
}
