package com.civilprep.civilprep.service;

import com.civilprep.civilprep.entity.MockQuestion;
import com.civilprep.civilprep.entity.MockQuestionOption;
import com.civilprep.civilprep.entity.MockTest;
import com.civilprep.civilprep.repository.MockQuestionOptionRepository;
import com.civilprep.civilprep.repository.MockQuestionRepository;
import com.civilprep.civilprep.repository.MockTestRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@ConditionalOnProperty(
        name = "civilprep.mock-test.seed-enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class MockTestSeeder implements ApplicationRunner {

    private static final String TEST_SLUG = "indian-polity-sample";

    private static final List<SampleQuestion> QUESTIONS = List.of(
            new SampleQuestion(
                    "Which part of the Indian Constitution deals with Fundamental Rights?",
                    List.of("Part I", "Part II", "Part III", "Part IV"),
                    2
            ),
            new SampleQuestion(
                    "The Directive Principles of State Policy are included in which part?",
                    List.of("Part III", "Part IV", "Part V", "Part VI"),
                    1
            ),
            new SampleQuestion(
                    "A Money Bill is defined under which Article of the Constitution?",
                    List.of("Article 108", "Article 110", "Article 123", "Article 356"),
                    1
            ),
            new SampleQuestion(
                    "Who appoints the Chief Election Commissioner of India?",
                    List.of(
                            "The President of India",
                            "The Prime Minister",
                            "The Chief Justice of India",
                            "The Lok Sabha"
                    ),
                    0
            ),
            new SampleQuestion(
                    "Which schedule contains the list of recognized languages?",
                    List.of(
                            "Sixth Schedule",
                            "Seventh Schedule",
                            "Eighth Schedule",
                            "Ninth Schedule"
                    ),
                    2
            )
    );

    private final MockTestRepository mockTestRepository;
    private final MockQuestionRepository mockQuestionRepository;
    private final MockQuestionOptionRepository optionRepository;

    public MockTestSeeder(
            MockTestRepository mockTestRepository,
            MockQuestionRepository mockQuestionRepository,
            MockQuestionOptionRepository optionRepository
    ) {
        this.mockTestRepository = mockTestRepository;
        this.mockQuestionRepository = mockQuestionRepository;
        this.optionRepository = optionRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        if (mockTestRepository.findBySlug(TEST_SLUG).isPresent()) {
            return;
        }

        MockTest test = new MockTest();
        test.setSlug(TEST_SLUG);
        test.setTitle("Indian Polity · Sample set");
        test.setTimeLimitMinutes(10);
        test.setActive(true);
        MockTest savedTest = mockTestRepository.save(test);

        for (int questionIndex = 0; questionIndex < QUESTIONS.size(); questionIndex++) {
            SampleQuestion seed = QUESTIONS.get(questionIndex);
            MockQuestion question = new MockQuestion();
            question.setMockTest(savedTest);
            question.setText(seed.text());
            question.setDisplayOrder(questionIndex + 1);
            MockQuestion savedQuestion = mockQuestionRepository.save(question);

            for (int optionIndex = 0; optionIndex < seed.options().size(); optionIndex++) {
                MockQuestionOption option = new MockQuestionOption();
                option.setQuestion(savedQuestion);
                option.setText(seed.options().get(optionIndex));
                option.setDisplayOrder(optionIndex + 1);
                option.setCorrect(optionIndex == seed.correctOptionIndex());
                optionRepository.save(option);
            }
        }
    }

    private record SampleQuestion(String text, List<String> options, int correctOptionIndex) {
    }
}
