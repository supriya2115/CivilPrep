package com.civilprep.civilprep.service;

import com.civilprep.civilprep.dto.MembershipCreateRequest;
import com.civilprep.civilprep.dto.MembershipPlanRequest;
import com.civilprep.civilprep.dto.OfflinePaymentRequest;
import com.civilprep.civilprep.TestDatabaseConfiguration;
import com.civilprep.civilprep.entity.Library;
import com.civilprep.civilprep.entity.PlatformAccount;
import com.civilprep.civilprep.entity.PlatformRole;
import com.civilprep.civilprep.entity.Student;
import com.civilprep.civilprep.repository.LibraryRepository;
import com.civilprep.civilprep.repository.PaymentRecordRepository;
import com.civilprep.civilprep.repository.PlatformAccountRepository;
import com.civilprep.civilprep.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = "civilprep.mock-test.seed-enabled=false")
@EnabledIfEnvironmentVariable(
        named = "CIVILPREP_TEST_DB_URL",
        matches = "jdbc:mysql://(?:localhost|127\\.0\\.0\\.1):3306/civilprep_test_[A-Za-z0-9_]+"
)
@Transactional
@Rollback
class MembershipPaymentPersistenceTest {

    @DynamicPropertySource
    static void configureTestDatabase(DynamicPropertyRegistry registry) {
        TestDatabaseConfiguration.register(registry);
    }

    @Autowired
    private MembershipPaymentService membershipPaymentService;

    @Autowired
    private PlatformAccountRepository accountRepository;

    @Autowired
    private LibraryRepository libraryRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private PaymentRecordRepository paymentRepository;

    @Test
    void persistsMembershipAndCashAndUpiPaymentsOnlyForAssignedLibrary() {
        PlatformAccount owner = createOwner();
        Library library = createLibrary(owner, "APPROVED");
        Library otherLibrary = createLibrary(createOwner(), "APPROVED");
        Student student = createStudent();

        var plan = membershipPaymentService.createPlan(
                owner.getId(),
                library.getId(),
                new MembershipPlanRequest("Monthly", 30, new BigDecimal("125.00"))
        );
        LocalDate validFrom = LocalDate.now();
        var membership = membershipPaymentService.createMembership(
                owner.getId(),
                library.getId(),
                new MembershipCreateRequest(student.getId(), plan.getId(), validFrom)
        );

        assertEquals(validFrom.plusDays(29), membership.validUntil());
        assertEquals("ACTIVE", membership.status());
        assertThrows(
                ResponseStatusException.class,
                () -> membershipPaymentService.getPayments(owner.getId(), otherLibrary.getId())
        );

        LocalDateTime paidAt = LocalDateTime.now().withNano(0);
        for (String method : new String[] {"CASH", "UPI"}) {
            membershipPaymentService.recordPayment(
                    owner.getId(),
                    library.getId(),
                    new OfflinePaymentRequest(
                            student.getId(),
                            membership.id(),
                            new BigDecimal("125.00"),
                            paidAt,
                            method,
                            "PAID",
                            null
                    )
            );
        }

        var storedPayments = paymentRepository.findAllByLibraryIdOrderByPaidAtDesc(library.getId());
        assertEquals(2, storedPayments.size());
        assertTrue(storedPayments.stream().allMatch(payment ->
                payment.getStudentId().equals(student.getId())
                        && payment.getMembershipId().equals(membership.id())));
        assertTrue(storedPayments.stream().map(payment -> payment.getPaymentMethod())
                .collect(java.util.stream.Collectors.toSet()).containsAll(java.util.Set.of("CASH", "UPI")));
    }

    private PlatformAccount createOwner() {
        PlatformAccount owner = new PlatformAccount();
        owner.setEmail(UUID.randomUUID() + "@civilprep-test.invalid");
        owner.setFullName("Validation Owner");
        owner.setPasswordHash(new BCryptPasswordEncoder().encode(UUID.randomUUID().toString()));
        owner.setRole(PlatformRole.OWNER);
        owner.setActive(true);
        return accountRepository.save(owner);
    }

    private Library createLibrary(PlatformAccount owner, String approvalStatus) {
        Library library = new Library();
        library.setLibraryName("Validation Library " + UUID.randomUUID());
        library.setAddress("1 Test Road");
        library.setCity("Pune");
        library.setState("Maharashtra");
        library.setOwnerAccountId(owner.getId());
        library.setApprovalStatus(approvalStatus);
        return libraryRepository.save(library);
    }

    private Student createStudent() {
        Student student = new Student();
        student.setFullName("Validation Student");
        student.setEmail(UUID.randomUUID() + "@civilprep-test.invalid");
        student.setPhoneNumber("9999999999");
        student.setPassword(new BCryptPasswordEncoder().encode(UUID.randomUUID().toString()));
        return studentRepository.save(student);
    }
}
