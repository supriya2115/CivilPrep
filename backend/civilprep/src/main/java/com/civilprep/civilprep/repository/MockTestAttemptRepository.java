package com.civilprep.civilprep.repository;

import com.civilprep.civilprep.entity.MockTestAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MockTestAttemptRepository extends JpaRepository<MockTestAttempt, Long> {

    List<MockTestAttempt> findAllByStudentIdOrderBySubmittedAtDescIdDesc(Long studentId);

    Optional<MockTestAttempt> findByIdAndStudentId(Long id, Long studentId);
}
