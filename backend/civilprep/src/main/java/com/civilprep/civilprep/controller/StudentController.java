
package com.civilprep.civilprep.controller;

import com.civilprep.civilprep.dto.StudentRegistrationRequest;
import com.civilprep.civilprep.dto.StudentRegistrationResponse;
import com.civilprep.civilprep.dto.StudentLoginResponse;
import com.civilprep.civilprep.dto.StudentProfileResponse;
import com.civilprep.civilprep.dto.StudentProfileUpdateRequest;
import com.civilprep.civilprep.dto.StudentChangePasswordRequest;
import com.civilprep.civilprep.security.StudentPrincipal;
import com.civilprep.civilprep.service.StudentService;
import com.civilprep.civilprep.security.SecuritySessionService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService studentService;
    private final AuthenticationManager studentAuthenticationManager;
    private final SecuritySessionService securitySessionService;

    public StudentController(
            StudentService studentService,
            @Qualifier("studentAuthenticationManager")
            AuthenticationManager studentAuthenticationManager,
            SecuritySessionService securitySessionService
    ) {
        this.studentService = studentService;
        this.studentAuthenticationManager = studentAuthenticationManager;
        this.securitySessionService = securitySessionService;
    }

    @PostMapping("/register")
    public ResponseEntity<StudentRegistrationResponse> registerStudent(
            @Valid @RequestBody StudentRegistrationRequest request
    ) {
        StudentRegistrationResponse response =
                studentService.registerStudent(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<StudentLoginResponse> loginStudent(
            @RequestBody @Valid com.civilprep.civilprep.dto.StudentLoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        Authentication authentication =
                studentAuthenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                request.getEmail(),
                                request.getPassword()
                        )
                );

        securitySessionService.establishSession(
                authentication,
                httpRequest,
                httpResponse
        );

        StudentPrincipal student =
                (StudentPrincipal) authentication.getPrincipal();

        return ResponseEntity.ok(
                new StudentLoginResponse(
                        student.id(),
                        student.fullName(),
                        student.email()
                )
        );
    }

    @GetMapping("/me")
    public ResponseEntity<StudentProfileResponse> getMyProfile(
            @AuthenticationPrincipal StudentPrincipal student
    ) {
        return ResponseEntity.ok(
                studentService.getStudentProfile(student.id())
        );
    }

    @PutMapping("/me")
    public ResponseEntity<StudentProfileResponse> updateMyProfile(
            @AuthenticationPrincipal StudentPrincipal student,
            @Valid @RequestBody StudentProfileUpdateRequest request
    ) {
        return ResponseEntity.ok(
                studentService.updateStudentProfile(student.id(), request)
        );
    }

    @PostMapping("/change-password")
    public ResponseEntity<Void> changePassword(
            @AuthenticationPrincipal StudentPrincipal student,
            @Valid @RequestBody StudentChangePasswordRequest request
    ) {
        studentService.changePassword(student.id(), request);
        return ResponseEntity.noContent().build();
    }
}
