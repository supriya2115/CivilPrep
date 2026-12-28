package com.civilprep.civilprep.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
        name = "mock_test_attempt_answers",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_mock_attempt_question",
                columnNames = {"attempt_id", "question_id"}
        )
)
public class MockTestAttemptAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attempt_id", nullable = false)
    private MockTestAttempt attempt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private MockQuestion question;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "selected_option_id")
    private MockQuestionOption selectedOption;

    @Column(name = "is_correct", nullable = false)
    private boolean correct;

    public Long getId() {
        return id;
    }

    public MockTestAttempt getAttempt() {
        return attempt;
    }

    public void setAttempt(MockTestAttempt attempt) {
        this.attempt = attempt;
    }

    public MockQuestion getQuestion() {
        return question;
    }

    public void setQuestion(MockQuestion question) {
        this.question = question;
    }

    public MockQuestionOption getSelectedOption() {
        return selectedOption;
    }

    public void setSelectedOption(MockQuestionOption selectedOption) {
        this.selectedOption = selectedOption;
    }

    public boolean isCorrect() {
        return correct;
    }

    public void setCorrect(boolean correct) {
        this.correct = correct;
    }
}
