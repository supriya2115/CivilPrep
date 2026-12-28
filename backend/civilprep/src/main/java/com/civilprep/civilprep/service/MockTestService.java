package com.civilprep.civilprep.service;

import com.civilprep.civilprep.dto.MockAttemptAnswerReviewResponse;
import com.civilprep.civilprep.dto.MockAttemptOptionReviewResponse;
import com.civilprep.civilprep.dto.MockQuestionOptionResponse;
import com.civilprep.civilprep.dto.MockQuestionResponse;
import com.civilprep.civilprep.dto.MockTestAnswerRequest;
import com.civilprep.civilprep.dto.MockTestAttemptDetailResponse;
import com.civilprep.civilprep.dto.MockTestAttemptRequest;
import com.civilprep.civilprep.dto.MockTestAttemptResponse;
import com.civilprep.civilprep.dto.MockTestResponse;
import com.civilprep.civilprep.entity.MockQuestion;
import com.civilprep.civilprep.entity.MockQuestionOption;
import com.civilprep.civilprep.entity.MockTest;
import com.civilprep.civilprep.entity.MockTestAttempt;
import com.civilprep.civilprep.entity.MockTestAttemptAnswer;
import com.civilprep.civilprep.entity.Student;
import com.civilprep.civilprep.repository.MockQuestionOptionRepository;
import com.civilprep.civilprep.repository.MockQuestionRepository;
import com.civilprep.civilprep.repository.MockTestAttemptAnswerRepository;
import com.civilprep.civilprep.repository.MockTestAttemptRepository;
import com.civilprep.civilprep.repository.MockTestRepository;
import com.civilprep.civilprep.repository.StudentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class MockTestService {

    private final MockTestRepository mockTestRepository;
    private final MockQuestionRepository mockQuestionRepository;
    private final MockQuestionOptionRepository optionRepository;
    private final MockTestAttemptRepository attemptRepository;
    private final MockTestAttemptAnswerRepository attemptAnswerRepository;
    private final StudentRepository studentRepository;

    public MockTestService(
            MockTestRepository mockTestRepository,
            MockQuestionRepository mockQuestionRepository,
            MockQuestionOptionRepository optionRepository,
            MockTestAttemptRepository attemptRepository,
            MockTestAttemptAnswerRepository attemptAnswerRepository,
            StudentRepository studentRepository
    ) {
        this.mockTestRepository = mockTestRepository;
        this.mockQuestionRepository = mockQuestionRepository;
        this.optionRepository = optionRepository;
        this.attemptRepository = attemptRepository;
        this.attemptAnswerRepository = attemptAnswerRepository;
        this.studentRepository = studentRepository;
    }

    @Transactional(readOnly = true)
    public List<MockTestResponse> getAvailableTests() {
        return mockTestRepository.findAllByActiveTrueOrderByIdAsc()
                .stream()
                .map(test -> new MockTestResponse(
                        test.getId(),
                        test.getSlug(),
                        test.getTitle(),
                        test.getTimeLimitMinutes(),
                        Math.toIntExact(mockQuestionRepository.countByMockTestId(test.getId()))
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MockQuestionResponse> getQuestions(Long testId) {
        MockTest test = findActiveTest(testId);
        return mockQuestionRepository.findAllByMockTestIdOrderByDisplayOrderAsc(test.getId())
                .stream()
                .map(this::toQuestionResponse)
                .toList();
    }

    @Transactional
    public MockTestAttemptResponse submitAttempt(
            Long studentId,
            Long testId,
            MockTestAttemptRequest request
    ) {
        MockTest test = findActiveTest(testId);
        List<MockQuestion> questions =
                mockQuestionRepository.findAllByMockTestIdOrderByDisplayOrderAsc(test.getId());
        if (questions.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This test has no questions.");
        }

        Map<Long, MockQuestion> questionsById = new HashMap<>();
        for (MockQuestion question : questions) {
            questionsById.put(question.getId(), question);
        }

        Map<Long, Long> selectedOptionsByQuestion = validateAnswers(
                request,
                questionsById
        );

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Student not found."
                ));

        List<MockTestAttemptAnswer> attemptAnswers = new ArrayList<>();
        int correctCount = 0;
        int wrongCount = 0;
        int unansweredCount = 0;

        for (MockQuestion question : questions) {
            List<MockQuestionOption> options =
                    optionRepository.findAllByQuestionIdOrderByDisplayOrderAsc(question.getId());
            Long selectedOptionId = selectedOptionsByQuestion.get(question.getId());
            MockQuestionOption selectedOption = null;
            boolean correct = false;

            if (selectedOptionId == null) {
                unansweredCount++;
            } else {
                selectedOption = options.stream()
                        .filter(option -> option.getId().equals(selectedOptionId))
                        .findFirst()
                        .orElseThrow(() -> badAnswer(
                                "The selected option does not belong to its question."
                        ));
                correct = selectedOption.isCorrect();
                if (correct) {
                    correctCount++;
                } else {
                    wrongCount++;
                }
            }

            MockTestAttemptAnswer answer = new MockTestAttemptAnswer();
            answer.setQuestion(question);
            answer.setSelectedOption(selectedOption);
            answer.setCorrect(correct);
            attemptAnswers.add(answer);
        }

        int total = questions.size();
        MockTestAttempt attempt = new MockTestAttempt();
        attempt.setStudent(student);
        attempt.setMockTest(test);
        attempt.setTotalQuestions(total);
        attempt.setCorrectAnswers(correctCount);
        attempt.setWrongAnswers(wrongCount);
        attempt.setUnanswered(unansweredCount);
        attempt.setScore(correctCount);
        attempt.setPercentage((int) Math.round(correctCount * 100.0 / total));

        MockTestAttempt savedAttempt = attemptRepository.save(attempt);
        for (MockTestAttemptAnswer answer : attemptAnswers) {
            answer.setAttempt(savedAttempt);
        }
        attemptAnswerRepository.saveAll(attemptAnswers);

        return MockTestAttemptResponse.from(savedAttempt);
    }

    @Transactional(readOnly = true)
    public List<MockTestAttemptResponse> getStudentAttempts(Long studentId) {
        return attemptRepository.findAllByStudentIdOrderBySubmittedAtDescIdDesc(studentId)
                .stream()
                .map(MockTestAttemptResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public MockTestAttemptDetailResponse getAttempt(Long studentId, Long attemptId) {
        MockTestAttempt attempt = attemptRepository.findByIdAndStudentId(attemptId, studentId)
                .orElseThrow(() -> attemptNotFound());

        List<MockTestAttemptAnswer> savedAnswers =
                attemptAnswerRepository.findAllByAttemptIdOrderByQuestionDisplayOrderAsc(
                        attempt.getId()
                );
        Map<Long, MockTestAttemptAnswer> answersByQuestion = new HashMap<>();
        for (MockTestAttemptAnswer answer : savedAnswers) {
            answersByQuestion.put(answer.getQuestion().getId(), answer);
        }

        List<MockAttemptAnswerReviewResponse> review = new ArrayList<>();
        for (MockQuestion question : mockQuestionRepository
                .findAllByMockTestIdOrderByDisplayOrderAsc(attempt.getMockTest().getId())) {
            MockTestAttemptAnswer answer = answersByQuestion.get(question.getId());
            List<MockAttemptOptionReviewResponse> options =
                    optionRepository.findAllByQuestionIdOrderByDisplayOrderAsc(question.getId())
                            .stream()
                            .map(option -> new MockAttemptOptionReviewResponse(
                                    option.getId(),
                                    option.getText(),
                                    answer != null
                                            && answer.getSelectedOption() != null
                                            && answer.getSelectedOption().getId().equals(option.getId()),
                                    option.isCorrect()
                            ))
                            .toList();

            review.add(new MockAttemptAnswerReviewResponse(
                    question.getId(),
                    question.getText(),
                    options,
                    answer == null || answer.getSelectedOption() == null
            ));
        }

        return MockTestAttemptDetailResponse.from(attempt, review);
    }

    private Map<Long, Long> validateAnswers(
            MockTestAttemptRequest request,
            Map<Long, MockQuestion> questionsById
    ) {
        if (request == null || request.answers() == null) {
            throw badAnswer("Answers are required.");
        }

        Map<Long, Long> selections = new HashMap<>();
        Set<Long> receivedQuestions = new HashSet<>();

        for (MockTestAnswerRequest answer : request.answers()) {
            if (answer == null || answer.questionId() == null) {
                throw badAnswer("Each answer must include a question ID.");
            }
            if (!questionsById.containsKey(answer.questionId())) {
                throw badAnswer("An answer references a question outside this test.");
            }
            if (!receivedQuestions.add(answer.questionId())) {
                throw badAnswer("A question can only be answered once.");
            }
            if (answer.selectedOptionId() != null) {
                boolean optionBelongsToQuestion = optionRepository
                        .findByIdAndQuestionId(
                                answer.selectedOptionId(),
                                answer.questionId()
                        )
                        .isPresent();
                if (!optionBelongsToQuestion) {
                    throw badAnswer("The selected option does not belong to its question.");
                }
            }
            selections.put(answer.questionId(), answer.selectedOptionId());
        }

        return selections;
    }

    private MockQuestionResponse toQuestionResponse(MockQuestion question) {
        List<MockQuestionOptionResponse> options =
                optionRepository.findAllByQuestionIdOrderByDisplayOrderAsc(question.getId())
                        .stream()
                        .map(option -> new MockQuestionOptionResponse(
                                option.getId(),
                                option.getText()
                        ))
                        .toList();

        return new MockQuestionResponse(question.getId(), question.getText(), options);
    }

    private MockTest findActiveTest(Long testId) {
        return mockTestRepository.findByIdAndActiveTrue(testId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Mock test not found."
                ));
    }

    private ResponseStatusException badAnswer(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseStatusException attemptNotFound() {
        return new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Mock test attempt not found."
        );
    }
}
