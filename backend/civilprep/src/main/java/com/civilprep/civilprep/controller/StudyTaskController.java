package com.civilprep.civilprep.controller;

import com.civilprep.civilprep.dto.StudyTaskCompletionRequest;
import com.civilprep.civilprep.dto.StudyTaskRequest;
import com.civilprep.civilprep.dto.StudyTaskResponse;
import com.civilprep.civilprep.security.StudentPrincipal;
import com.civilprep.civilprep.service.StudyTaskService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/study-tasks")
public class StudyTaskController {

    private final StudyTaskService studyTaskService;

    public StudyTaskController(StudyTaskService studyTaskService) {
        this.studyTaskService = studyTaskService;
    }

    @GetMapping
    public ResponseEntity<List<StudyTaskResponse>> getTasks(
            @AuthenticationPrincipal StudentPrincipal student
    ) {
        return ResponseEntity.ok(studyTaskService.getTasks(student.id()));
    }

    @PostMapping
    public ResponseEntity<StudyTaskResponse> createTask(
            @AuthenticationPrincipal StudentPrincipal student,
            @Valid @RequestBody StudyTaskRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(studyTaskService.createTask(student.id(), request));
    }

    @PatchMapping("/{id}/completion")
    public ResponseEntity<StudyTaskResponse> updateCompletion(
            @AuthenticationPrincipal StudentPrincipal student,
            @PathVariable Long id,
            @Valid @RequestBody StudyTaskCompletionRequest request
    ) {
        return ResponseEntity.ok(
                studyTaskService.updateCompletion(student.id(), id, request)
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(
            @AuthenticationPrincipal StudentPrincipal student,
            @PathVariable Long id
    ) {
        studyTaskService.deleteTask(student.id(), id);
        return ResponseEntity.noContent().build();
    }
}
