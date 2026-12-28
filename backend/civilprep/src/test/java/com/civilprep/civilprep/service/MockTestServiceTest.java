package com.civilprep.civilprep.service;

import com.civilprep.civilprep.dto.MockQuestionResponse;
import com.civilprep.civilprep.dto.MockTestAnswerRequest;
import com.civilprep.civilprep.dto.MockTestAttemptRequest;
import com.civilprep.civilprep.dto.MockTestAttemptResponse;
import com.civilprep.civilprep.entity.MockQuestion;
import com.civilprep.civilprep.entity.MockQuestionOption;
import com.civilprep.civilprep.entity.MockTest;
import com.civilprep.civilprep.entity.MockTestAttempt;
import com.civilprep.civilprep.entity.Student;
import com.civilprep.civilprep.repository.MockQuestionOptionRepository;
import com.civilprep.civilprep.repository.MockQuestionRepository;
import com.civilprep.civilprep.repository.MockTestAttemptAnswerRepository;
import com.civilprep.civilprep.repository.MockTestAttemptRepository;
import com.civilprep.civilprep.repository.MockTestRepository;
import com.civilprep.civilprep.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MockTestServiceTest {

    private MockTestRepository mockTestRepository;
    private MockQuestionRepository questionRepository;
    private MockQuestionOptionRepository optionRepository;
    private MockTestAttemptRepository attemptRepository;
    private MockTestAttemptAnswerRepository attemptAnswerRepository;
    private StudentRepository studentRepository;
    private MockTestService mockTestService;
    private MockTest test;
    private Student student;
    private List<MockQuestion> questions;
    private List<List<MockQuestionOption>> optionsByQuestion;

    @BeforeEach
    void setUp() {
        mockTestRepository = mock(MockTestRepository.class);
        questionRepository = mock(MockQuestionRepository.class);
        optionRepository = mock(MockQuestionOptionRepository.class);
        attemptRepository = mock(MockTestAttemptRepository.class);
        attemptAnswerRepository = mock(MockTestAttemptAnswerRepository.class);
        studentRepository = mock(StudentRepository.class);
        mockTestService = new MockTestService(
                mockTestRepository,
                questionRepository,
                optionRepository,
                attemptRepository,
                attemptAnswerRepository,
                studentRepository
        );

        test = new MockTest();
        test.setId(3L);
        test.setSlug("indian-polity-sample");
        test.setTitle("Indian Polity · Sample set");
        test.setTimeLimitMinutes(10);
        test.setActive(true);

        student = new Student();
        student.setId(7L);

        questions = new ArrayList<>();
        optionsByQuestion = new ArrayList<>();
        for (int questionIndex = 0; questionIndex < 5; questionIndex++) {
            MockQuestion question = new MockQuestion();
            question.setId((long) (questionIndex + 1));
            question.setMockTest(test);
            question.setText("Question " + (questionIndex + 1));
            question.setDisplayOrder(questionIndex + 1);
            questions.add(question);

            List<MockQuestionOption> options = new ArrayList<>();
            for (int optionIndex = 0; optionIndex < 2; optionIndex++) {
                MockQuestionOption option = new MockQuestionOption();
                option.setId((long) ((questionIndex + 1) * 10 + optionIndex + 1));
                option.setQuestion(question);
                option.setText("Option " + (optionIndex + 1));
                option.setDisplayOrder(optionIndex + 1);
                option.setCorrect(optionIndex == 0);
                options.add(option);
            }
            optionsByQuestion.add(options);
        }

        when(mockTestRepository.findByIdAndActiveTrue(3L)).thenReturn(Optional.of(test));
        when(questionRepository.findAllByMockTestIdOrderByDisplayOrderAsc(3L))
                .thenReturn(questions);
        when(optionRepository.findAllByQuestionIdOrderByDisplayOrderAsc(any()))
                .thenAnswer(invocation -> optionsByQuestion.get(
                        ((Long) invocation.getArgument(0)).intValue() - 1
                ));
        when(optionRepository.findByIdAndQuestionId(any(), any()))
                .thenAnswer(invocation -> {
                    Long optionId = invocation.getArgument(0);
                    Long questionId = invocation.getArgument(1);
                    return optionsByQuestion.get(questionId.intValue() - 1).stream()
                            .filter(option -> option.getId().equals(optionId))
                            .findFirst();
                });
    }

    @Test
    void scoresCorrectWrongAndUnansweredResponsesOnTheServer() {
        when(studentRepository.findById(7L)).thenReturn(Optional.of(student));
        when(attemptRepository.save(any(MockTestAttempt.class)))
                .thenAnswer(invocation -> {
                    MockTestAttempt attempt = invocation.getArgument(0);
                    attempt.setId(25L);
                    return attempt;
                });

        MockTestAttemptResponse result = mockTestService.submitAttempt(
                7L,
                3L,
                new MockTestAttemptRequest(List.of(
                        answer(1L, 11L),
                        answer(2L, 22L),
                        answer(3L, null),
                        answer(4L, 41L),
                        answer(5L, null)
                ))
        );

        assertEquals(5, result.totalQuestions());
        assertEquals(2, result.correctAnswers());
        assertEquals(1, result.wrongAnswers());
        assertEquals(2, result.unanswered());
        assertEquals(2, result.score());
        assertEquals(40, result.percentage());
        verify(attemptAnswerRepository).saveAll(any());
    }

    @Test
    void omittedAnswersCountAsUnanswered() {
        when(studentRepository.findById(7L)).thenReturn(Optional.of(student));
        when(attemptRepository.save(any(MockTestAttempt.class)))
                .thenAnswer(invocation -> {
                    MockTestAttempt attempt = invocation.getArgument(0);
                    attempt.setId(26L);
                    return attempt;
                });

        MockTestAttemptResponse result = mockTestService.submitAttempt(
                7L,
                3L,
                new MockTestAttemptRequest(List.of(answer(1L, 11L)))
        );

        assertEquals(1, result.correctAnswers());
        assertEquals(0, result.wrongAnswers());
        assertEquals(4, result.unanswered());
    }

    @Test
    void rejectsDuplicateQuestionAnswers() {
        MockTestAttemptRequest request = new MockTestAttemptRequest(List.of(
                answer(1L, 11L),
                answer(1L, 12L)
        ));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> mockTestService.submitAttempt(7L, 3L, request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(studentRepository, never()).findById(7L);
        verify(attemptRepository, never()).save(any(MockTestAttempt.class));
    }

    @Test
    void rejectsOptionsThatDoNotBelongToTheirQuestion() {
        MockTestAttemptRequest request = new MockTestAttemptRequest(
                List.of(answer(1L, 21L))
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> mockTestService.submitAttempt(7L, 3L, request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(attemptRepository, never()).save(any(MockTestAttempt.class));
    }

    @Test
    void questionFetchResponseTypesDoNotExposeCorrectAnswerFields() {
        List<MockQuestionResponse> result = mockTestService.getQuestions(3L);
        List<String> questionFields = Arrays.stream(
                MockQuestionResponse.class.getRecordComponents()
        ).map(component -> component.getName()).toList();
        List<String> optionFields = Arrays.stream(
                result.get(0).options().get(0).getClass().getRecordComponents()
        ).map(component -> component.getName()).toList();

        assertEquals(5, result.size());
        assertEquals(2, result.get(0).options().size());
        assertFalse(questionFields.contains("answer"));
        assertFalse(questionFields.contains("correct"));
        assertFalse(optionFields.contains("correct"));
        assertFalse(optionFields.contains("isCorrect"));
    }

    @Test
    void attemptDetailsAreOnlyRetrievedForTheOwningStudent() {
        when(attemptRepository.findByIdAndStudentId(25L, 7L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> mockTestService.getAttempt(7L, 25L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(attemptAnswerRepository, never())
                .findAllByAttemptIdOrderByQuestionDisplayOrderAsc(25L);
    }

    private MockTestAnswerRequest answer(Long questionId, Long selectedOptionId) {
        return new MockTestAnswerRequest(questionId, selectedOptionId);
    }
}
