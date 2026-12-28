package com.civilprep.civilprep.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StudyTaskRequestValidationTest {

    private static jakarta.validation.ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidatorFactory() {
        validatorFactory.close();
    }

    @Test
    void acceptsAValidTaskRequest() {
        StudyTaskRequest request = validRequest();

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void rejectsBlankOrOverlongTitles() {
        StudyTaskRequest blank = validRequest();
        blank.setTitle("   ");

        StudyTaskRequest overlong = validRequest();
        overlong.setTitle("x".repeat(101));

        assertFalse(validator.validate(blank).isEmpty());
        assertFalse(validator.validate(overlong).isEmpty());
    }

    @Test
    void rejectsMissingDateAndHoursOutsideTheSupportedRange() {
        StudyTaskRequest missingDate = validRequest();
        missingDate.setDate(null);

        StudyTaskRequest tooFewHours = validRequest();
        tooFewHours.setHours(new BigDecimal("0.20"));

        StudyTaskRequest tooManyHours = validRequest();
        tooManyHours.setHours(new BigDecimal("12.25"));

        assertFalse(validator.validate(missingDate).isEmpty());
        assertFalse(validator.validate(tooFewHours).isEmpty());
        assertFalse(validator.validate(tooManyHours).isEmpty());
    }

    @Test
    void requiresAnExplicitCompletionValue() {
        StudyTaskCompletionRequest request = new StudyTaskCompletionRequest();

        assertFalse(validator.validate(request).isEmpty());

        request.setCompleted(false);
        assertTrue(validator.validate(request).isEmpty());
    }

    private StudyTaskRequest validRequest() {
        StudyTaskRequest request = new StudyTaskRequest();
        request.setTitle("Review constitutional law");
        request.setDate(LocalDate.now());
        request.setHours(new BigDecimal("1.25"));
        return request;
    }
}
