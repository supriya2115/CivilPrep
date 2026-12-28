package com.civilprep.civilprep.service;
import com.civilprep.civilprep.dto.AdminStudentResponse;
import com.civilprep.civilprep.dto.StudentProfileResponse;
import com.civilprep.civilprep.dto.StudentLoginRequest;
import com.civilprep.civilprep.dto.StudentLoginResponse;
import com.civilprep.civilprep.dto.StudentRegistrationRequest;
import com.civilprep.civilprep.dto.StudentRegistrationResponse;
import com.civilprep.civilprep.entity.Student;
import com.civilprep.civilprep.exception.EmailAlreadyExistsException;
import com.civilprep.civilprep.exception.InvalidCredentialsException;
import com.civilprep.civilprep.repository.StudentRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.civilprep.civilprep.dto.StudentProfileUpdateRequest;

import java.util.Locale;
import com.civilprep.civilprep.dto.StudentChangePasswordRequest;
import java.util.List;

@Service
public class StudentService {

    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;

    public StudentService(
            StudentRepository studentRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.studentRepository = studentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public StudentRegistrationResponse registerStudent(StudentRegistrationRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);

        if (studentRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new EmailAlreadyExistsException(
                    "A student account with this email already exists."
            );
        }

        Student student = new Student();
        student.setFullName(request.getFullName().trim());
        student.setEmail(normalizedEmail);
        student.setCity(request.getCity().trim());
        student.setExam(request.getExam().trim());
        student.setPhoneNumber(request.getPhoneNumber().trim());
        student.setPassword(passwordEncoder.encode(request.getPassword()));

        Student savedStudent = studentRepository.save(student);

        return new StudentRegistrationResponse(
                savedStudent.getId(),
                savedStudent.getFullName(),
                savedStudent.getEmail(),
                savedStudent.getPhoneNumber(),
                savedStudent.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public StudentLoginResponse loginStudent(StudentLoginRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);

        Student student = studentRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new InvalidCredentialsException(
                        "Invalid email or password."
                ));

        if (!passwordEncoder.matches(request.getPassword(), student.getPassword())) {
            throw new InvalidCredentialsException("Invalid email or password.");
        }

        return new StudentLoginResponse(
                student.getId(),
                student.getFullName(),
                student.getEmail()
        );
    }
        @Transactional(readOnly = true)
    public StudentProfileResponse getStudentProfile(Long id) {

        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Student not found."));

        return new StudentProfileResponse(
                student.getId(),
                student.getFullName(),
                student.getEmail(),
                student.getCity(),
                student.getExam(),
                student.getPhoneNumber(),
                student.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<AdminStudentResponse> getAllStudentsForAdmin() {
        return studentRepository.findAll().stream()
                .map(student -> new AdminStudentResponse(
                        student.getId(),
                        student.getFullName(),
                        student.getEmail(),
                        student.getPhoneNumber(),
                        student.getCity(),
                        student.getExam(),
                        student.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
public StudentProfileResponse updateStudentProfile(
        Long id,
        StudentProfileUpdateRequest request
) {
    Student student = studentRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Student not found."));

    student.setFullName(request.getFullName().trim());
    student.setPhoneNumber(request.getPhoneNumber().trim());
    student.setCity(request.getCity().trim());
    student.setExam(request.getExam().trim());

    Student updatedStudent = studentRepository.save(student);

    return new StudentProfileResponse(
            updatedStudent.getId(),
            updatedStudent.getFullName(),
            updatedStudent.getEmail(),
            updatedStudent.getCity(),
            updatedStudent.getExam(),
            updatedStudent.getPhoneNumber(),
            updatedStudent.getCreatedAt()
    );

}
@Transactional
public void changePassword(
        Long id,
        StudentChangePasswordRequest request
) {
    Student student = studentRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Student not found."));

    if (!passwordEncoder.matches(
            request.getCurrentPassword(),
            student.getPassword()
    )) {
        throw new InvalidCredentialsException(
                "Current password is incorrect."
        );
    }

    student.setPassword(
            passwordEncoder.encode(request.getNewPassword())
    );

    studentRepository.save(student);
}
}
