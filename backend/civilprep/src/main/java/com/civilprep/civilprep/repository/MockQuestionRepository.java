package com.civilprep.civilprep.repository;

import com.civilprep.civilprep.entity.MockQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MockQuestionRepository extends JpaRepository<MockQuestion, Long> {

    List<MockQuestion> findAllByMockTestIdOrderByDisplayOrderAsc(Long mockTestId);

    long countByMockTestId(Long mockTestId);
}
