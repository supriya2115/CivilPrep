package com.civilprep.civilprep.service;

import com.civilprep.civilprep.entity.MockTest;
import com.civilprep.civilprep.repository.MockQuestionOptionRepository;
import com.civilprep.civilprep.repository.MockQuestionRepository;
import com.civilprep.civilprep.repository.MockTestRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MockTestSeederTest {

    @Test
    void doesNotSeedDuplicateTestsOrQuestionsWhenTheSampleTestAlreadyExists()
            throws Exception {
        MockTestRepository testRepository = mock(MockTestRepository.class);
        MockQuestionRepository questionRepository = mock(MockQuestionRepository.class);
        MockQuestionOptionRepository optionRepository =
                mock(MockQuestionOptionRepository.class);
        MockTest existingTest = new MockTest();
        when(testRepository.findBySlug("indian-polity-sample"))
                .thenReturn(Optional.of(existingTest));

        MockTestSeeder seeder = new MockTestSeeder(
                testRepository,
                questionRepository,
                optionRepository
        );
        seeder.run(null);

        verify(testRepository, never()).save(existingTest);
        verify(questionRepository, never()).save(org.mockito.ArgumentMatchers.any());
        verify(optionRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }
}
