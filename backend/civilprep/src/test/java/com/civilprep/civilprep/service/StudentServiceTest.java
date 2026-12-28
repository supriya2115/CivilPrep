package com.civilprep.civilprep.service;

import com.civilprep.civilprep.dto.StudentLoginRequest;
import com.civilprep.civilprep.dto.StudentRegistrationRequest;
import com.civilprep.civilprep.entity.Student;
import com.civilprep.civilprep.exception.EmailAlreadyExistsException;
import com.civilprep.civilprep.exception.InvalidCredentialsException;
import com.civilprep.civilprep.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StudentServiceTest {

    private StudentRepository studentRepository;
    private PasswordEncoder passwordEncoder;
    private StudentService studentService;

    @BeforeEach
    void setUp() {
        studentRepository = mock(StudentRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        studentService = new StudentService(studentRepository, passwordEncoder);
    }

    @Test
    void registrationStoresOnlyBcryptPasswordHash() {
        StudentRegistrationRequest request = new StudentRegistrationRequest();
        request.setFullName("Student Name");
        request.setEmail(" Student@Example.com ");
        request.setCity("Pune");
        request.setExam("UPSC");
        request.setPhoneNumber("9876543210");
        request.setPassword("example-password");

        when(studentRepository.existsByEmailIgnoreCase("student@example.com"))
                .thenReturn(false);
        when(studentRepository.save(any(Student.class))).thenAnswer(invocation -> {
            Student student = invocation.getArgument(0);
            student.setId(1L);
            return student;
        });

        studentService.registerStudent(request);

        org.mockito.ArgumentCaptor<Student> savedStudent =
                org.mockito.ArgumentCaptor.forClass(Student.class);
        org.mockito.Mockito.verify(studentRepository).save(savedStudent.capture());

        assertNotEquals("example-password", savedStudent.getValue().getPassword());
        assertTrue(passwordEncoder.matches(
                "example-password",
                savedStudent.getValue().getPassword()
        ));
        assertEquals("student@example.com", savedStudent.getValue().getEmail());
        assertEquals("Pune", savedStudent.getValue().getCity());
    }

    @Test
    void newlyRegisteredStudentCanImmediatelyLogIn() {
        StudentRegistrationRequest registration = new StudentRegistrationRequest();
        registration.setFullName("New Student");
        registration.setEmail(" NewStudent@Example.com ");
        registration.setCity("Pune");
        registration.setExam("MPSC");
        registration.setPhoneNumber("+91 98765 43210");
        registration.setPassword("new-student-password");

        AtomicReference<Student> savedStudent = new AtomicReference<>();
        when(studentRepository.existsByEmailIgnoreCase("newstudent@example.com"))
                .thenReturn(false);
        when(studentRepository.save(any(Student.class))).thenAnswer(invocation -> {
            Student student = invocation.getArgument(0);
            student.setId(9L);
            savedStudent.set(student);
            return student;
        });
        when(studentRepository.findByEmailIgnoreCase("newstudent@example.com"))
                .thenAnswer(invocation -> Optional.ofNullable(savedStudent.get()));

        studentService.registerStudent(registration);

        StudentLoginRequest login = new StudentLoginRequest();
        login.setEmail("newstudent@example.com");
        login.setPassword("new-student-password");

        assertEquals(9L, studentService.loginStudent(login).getId());
    }

    @Test
    void registrationRejectsDuplicateEmailWithoutSaving() {
        StudentRegistrationRequest request = new StudentRegistrationRequest();
        request.setFullName("Student Name");
        request.setEmail(" Student@Example.com ");
        request.setCity("Pune");
        request.setExam("UPSC");
        request.setPhoneNumber("9876543210");
        request.setPassword("example-password");
        when(studentRepository.existsByEmailIgnoreCase("student@example.com"))
                .thenReturn(true);

        assertThrows(
                EmailAlreadyExistsException.class,
                () -> studentService.registerStudent(request)
        );
        verify(studentRepository, never()).save(any(Student.class));
    }

    @Test
    void loginAcceptsBcryptPasswordAndNormalizesEmail() {
        Student student = new Student();
        student.setId(5L);
        student.setFullName("Student Name");
        student.setEmail("student@example.com");
        student.setPassword(passwordEncoder.encode("example-password"));
        when(studentRepository.findByEmailIgnoreCase("student@example.com"))
                .thenReturn(Optional.of(student));

        StudentLoginRequest request = new StudentLoginRequest();
        request.setEmail(" Student@Example.com ");
        request.setPassword("example-password");

        assertEquals(
                "student@example.com",
                studentService.loginStudent(request).getEmail()
        );
    }

    @Test
    void loginRejectsLegacyNonBcryptPasswordWithoutRewritingIt() {
        String legacyValue = "x".repeat(60);
        Student student = new Student();
        student.setEmail("student@example.com");
        student.setPassword(legacyValue);
        when(studentRepository.findByEmailIgnoreCase("student@example.com"))
                .thenReturn(Optional.of(student));

        StudentLoginRequest request = new StudentLoginRequest();
        request.setEmail("student@example.com");
        request.setPassword("unknown-password");

        assertThrows(
                InvalidCredentialsException.class,
                () -> studentService.loginStudent(request)
        );
        assertEquals(legacyValue, student.getPassword());
    }
}
