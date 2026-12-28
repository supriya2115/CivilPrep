package com.civilprep.civilprep.service;

import com.civilprep.civilprep.entity.PasswordResetToken;
import com.civilprep.civilprep.entity.Student;
import com.civilprep.civilprep.exception.InvalidCredentialsException;
import com.civilprep.civilprep.repository.PasswordResetTokenRepository;
import com.civilprep.civilprep.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PasswordRecoveryServiceTest {

    private StudentRepository studentRepository;
    private PasswordResetTokenRepository tokenRepository;
    private PasswordEncoder passwordEncoder;
    private JavaMailSender mailSender;
    private PasswordRecoveryService recoveryService;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        studentRepository = mock(StudentRepository.class);
        tokenRepository = mock(PasswordResetTokenRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        mailSender = mock(JavaMailSender.class);
        ObjectProvider<JavaMailSender> mailSenderProvider = mock(ObjectProvider.class);
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        recoveryService = new PasswordRecoveryService(
                studentRepository,
                tokenRepository,
                passwordEncoder,
                mailSenderProvider,
                "http://localhost:5501/reset-password.html",
                "noreply@civilprep.example"
        );
    }

    @Test
    void requestSendsOneTimeTokenButPersistsOnlyItsHash() {
        Student student = student(1L);
        when(studentRepository.findByEmailIgnoreCase("student@example.com"))
                .thenReturn(Optional.of(student));
        when(tokenRepository.existsByStudentIdAndCreatedAtAfter(eq(1L), any()))
                .thenReturn(false);
        when(tokenRepository.save(any(PasswordResetToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        recoveryService.requestPasswordReset(" Student@Example.com ");

        org.mockito.ArgumentCaptor<PasswordResetToken> savedToken =
                org.mockito.ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokenRepository).save(savedToken.capture());
        assertTrue(savedToken.getValue().getTokenHash().matches("[a-f0-9]{64}"));
        assertNotEquals("student@example.com", savedToken.getValue().getTokenHash());

        org.mockito.ArgumentCaptor<SimpleMailMessage> email =
                org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(email.capture());
        Matcher tokenMatcher = Pattern.compile("[?&]token=([A-Za-z0-9_-]+)")
                .matcher(email.getValue().getText());
        assertTrue(tokenMatcher.find());
        assertNotEquals(tokenMatcher.group(1), savedToken.getValue().getTokenHash());
    }

    @Test
    void requestForUnknownEmailDoesNotSendEmail() {
        when(studentRepository.findByEmailIgnoreCase("unknown@example.com"))
                .thenReturn(Optional.empty());

        recoveryService.requestPasswordReset("unknown@example.com");

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
        verify(tokenRepository, never()).save(any(PasswordResetToken.class));
    }

    @Test
    void validTokenChangesPasswordAndMarksOutstandingTokensUsed() {
        Student student = student(1L);
        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setStudent(student);
        resetToken.setTokenHash("stored-token-hash");
        PasswordResetToken outstandingToken = new PasswordResetToken();
        outstandingToken.setStudent(student);
        when(tokenRepository.findByTokenHashAndUsedAtIsNullAndExpiresAtAfter(
                anyString(),
                any()
        )).thenReturn(Optional.of(resetToken));
        when(tokenRepository.findAllByStudentIdAndUsedAtIsNull(1L))
                .thenReturn(List.of(resetToken, outstandingToken));

        recoveryService.completePasswordReset("presented-token", "new-password");

        assertNotEquals("new-password", student.getPassword());
        assertTrue(passwordEncoder.matches("new-password", student.getPassword()));
        assertTrue(resetToken.getUsedAt() != null);
        assertTrue(outstandingToken.getUsedAt() != null);
        verify(tokenRepository).saveAll(List.of(resetToken, outstandingToken));
    }

    @Test
    void expiredOrAlreadyUsedTokenIsRejectedWithoutChangingPassword() {
        Student student = student(1L);
        when(tokenRepository.findByTokenHashAndUsedAtIsNullAndExpiresAtAfter(
                anyString(),
                any()
        )).thenReturn(Optional.empty());

        assertThrows(
                InvalidCredentialsException.class,
                () -> recoveryService.completePasswordReset("expired-token", "new-password")
        );

        assertEquals(null, student.getPassword());
        verify(studentRepository, never()).save(any(Student.class));
    }

    private Student student(Long id) {
        Student student = new Student();
        student.setId(id);
        student.setFullName("Student Name");
        student.setEmail("student@example.com");
        return student;
    }
}
