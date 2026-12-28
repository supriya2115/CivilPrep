
package com.civilprep.civilprep.service;

import com.civilprep.civilprep.entity.PlatformAccount;
import com.civilprep.civilprep.entity.PlatformRole;
import com.civilprep.civilprep.repository.PlatformAccountRepository;
import com.civilprep.civilprep.repository.StudentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Component
@ConditionalOnProperty(name = "civilprep.super-admin.enabled", havingValue = "true")
public class SuperAdminAccountProvisioner implements ApplicationRunner {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(SuperAdminAccountProvisioner.class);

    private final PlatformAccountRepository accountRepository;
    private final StudentRepository studentRepository;
    private final String email;
    private final String password;

    public SuperAdminAccountProvisioner(
            PlatformAccountRepository accountRepository,
            StudentRepository studentRepository,
            @Value("${civilprep.super-admin.email:}") String email,
            @Value("${civilprep.super-admin.password:}") String password
    ) {
        this.accountRepository = accountRepository;
        this.studentRepository = studentRepository;
        this.email = email.trim().toLowerCase(Locale.ROOT);
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {

        if (email.isBlank() || password == null || password.length() < 12) {
            throw new IllegalStateException(
                    "Super Admin requires an email and a password of at least 12 characters."
            );
        }

        if (accountRepository.existsByEmailIgnoreCase(email)) {
            LOGGER.info("Super Admin already exists; existing account was not changed.");
            return;
        }

        if (studentRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalStateException(
                    "Super Admin email is already used by a student."
            );
        }

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        PlatformAccount account = new PlatformAccount();
        account.setEmail(email);
        account.setPasswordHash(encoder.encode(password));
        account.setFullName("Super Admin");
        account.setRole(PlatformRole.SUPER_ADMIN);
        account.setActive(true);

        accountRepository.save(account);

        LOGGER.info("Created the configured Super Admin account.");
    }
}
