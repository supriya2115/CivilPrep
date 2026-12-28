package com.civilprep.civilprep.controller;

import com.civilprep.civilprep.dto.MockQuestionResponse;
import com.civilprep.civilprep.dto.MockTestAttemptRequest;
import com.civilprep.civilprep.dto.MockTestAttemptResponse;
import com.civilprep.civilprep.dto.MockTestResponse;
import com.civilprep.civilprep.security.StudentPrincipal;
import com.civilprep.civilprep.service.MockTestService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/mock-tests")
public class MockTestController {

    private final MockTestService mockTestService;

    public MockTestController(MockTestService mockTestService) {
        this.mockTestService = mockTestService;
    }

    @GetMapping
    public ResponseEntity<List<MockTestResponse>> getTests() {
        return ResponseEntity.ok(mockTestService.getAvailableTests());
    }

    @GetMapping("/{testId}/questions")
    public ResponseEntity<List<MockQuestionResponse>> getQuestions(
            @PathVariable Long testId
    ) {
        return ResponseEntity.ok(mockTestService.getQuestions(testId));
    }

    @PostMapping("/{testId}/attempts")
    public ResponseEntity<MockTestAttemptResponse> submitAttempt(
            @AuthenticationPrincipal StudentPrincipal student,
            @PathVariable Long testId,
            @Valid @RequestBody MockTestAttemptRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(mockTestService.submitAttempt(student.id(), testId, request));
    }
}
