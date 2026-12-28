package com.civilprep.civilprep.repository;

import com.civilprep.civilprep.entity.MockTestAttemptAnswer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MockTestAttemptAnswerRepository
        extends JpaRepository<MockTestAttemptAnswer, Long> {

    List<MockTestAttemptAnswer> findAllByAttemptIdOrderByQuestionDisplayOrderAsc(
            Long attemptId
    );
}
