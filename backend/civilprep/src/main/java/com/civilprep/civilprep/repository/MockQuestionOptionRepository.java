package com.civilprep.civilprep.repository;

import com.civilprep.civilprep.entity.MockQuestionOption;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MockQuestionOptionRepository extends JpaRepository<MockQuestionOption, Long> {

    List<MockQuestionOption> findAllByQuestionIdOrderByDisplayOrderAsc(Long questionId);

    Optional<MockQuestionOption> findByIdAndQuestionId(Long id, Long questionId);
}
