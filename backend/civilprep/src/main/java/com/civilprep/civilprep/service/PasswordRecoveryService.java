package com.civilprep.civilprep.service;

import com.civilprep.civilprep.entity.PasswordResetToken;
import com.civilprep.civilprep.entity.Student;
import com.civilprep.civilprep.exception.InvalidCredentialsException;
import com.civilprep.civilprep.exception.PasswordRecoveryUnavailableException;
import com.civilprep.civilprep.repository.PasswordResetTokenRepository;
import com.civilprep.civilprep.repository.StudentRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.List;
import java.util.Optional;

@Service
public class PasswordRecoveryService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int TOKEN_LIFETIME_MINUTES = 30;
    private static final int REQUEST_COOLDOWN_MINUTES = 15;

    private final StudentRepository studentRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String resetBaseUrl;
    private final String senderAddress;

    public PasswordRecoveryService(
            StudentRepository studentRepository,
            PasswordResetTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${civilprep.password-reset.base-url}") String resetBaseUrl,
            @Value("${civilprep.password-reset.from:}") String senderAddress
    ) {
        this.studentRepository = studentRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailSenderProvider = mailSenderProvider;
        this.resetBaseUrl = resetBaseUrl;
        this.senderAddress = senderAddress;
    }

    @Transactional
    public void requestPasswordReset(String email) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null || senderAddress.isBlank()) {
            throw new PasswordRecoveryUnavailableException(
                    "Password recovery is unavailable until SMTP sender settings are configured."
            );
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        Optional<Student> studentResult =
                studentRepository.findByEmailIgnoreCase(normalizedEmail);
        if (studentResult.isEmpty()) {
            return;
        }

        Student student = studentResult.get();
        LocalDateTime now = LocalDateTime.now();
        if (tokenRepository.existsByStudentIdAndCreatedAtAfter(
                student.getId(),
                now.minusMinutes(REQUEST_COOLDOWN_MINUTES)
        )) {
            return;
        }

        String rawToken = createToken();
        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setStudent(student);
        resetToken.setTokenHash(hashToken(rawToken));
        resetToken.setExpiresAt(now.plusMinutes(TOKEN_LIFETIME_MINUTES));
        tokenRepository.save(resetToken);

        String separator = resetBaseUrl.contains("?") ? "&" : "?";
        String resetUrl = resetBaseUrl + separator + "token="
                + URLEncoder.encode(rawToken, StandardCharsets.UTF_8);
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(senderAddress);
        message.setTo(student.getEmail());
        message.setSubject("CivilPrep password reset");
        message.setText(
                "Use this one-time link to reset your CivilPrep password. "
                        + "It expires in 30 minutes:\n\n"
                        + resetUrl
                        + "\n\nIf you did not request this, ignore this email."
        );
        mailSender.send(message);
    }

    @Transactional
    public void completePasswordReset(String rawToken, String newPassword) {
        LocalDateTime now = LocalDateTime.now();
        PasswordResetToken resetToken = tokenRepository
                .findByTokenHashAndUsedAtIsNullAndExpiresAtAfter(
                        hashToken(rawToken),
                        now
                )
                .orElseThrow(() -> new InvalidCredentialsException(
                        "Reset link is invalid or expired."
                ));

        Student student = resetToken.getStudent();
        student.setPassword(passwordEncoder.encode(newPassword));
        studentRepository.save(student);

        List<PasswordResetToken> outstandingTokens =
                tokenRepository.findAllByStudentIdAndUsedAtIsNull(student.getId());
        outstandingTokens.forEach(token -> token.setUsedAt(now));
        tokenRepository.saveAll(outstandingTokens);
    }

    private String createToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }
}
