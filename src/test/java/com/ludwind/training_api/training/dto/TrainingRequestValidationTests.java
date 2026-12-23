package com.ludwind.training_api.training.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class TrainingRequestValidationTests {
    private static final ValidatorFactory VALIDATOR_FACTORY = Validation.buildDefaultValidatorFactory();
    private static final Validator VALIDATOR = VALIDATOR_FACTORY.getValidator();

    @AfterAll
    static void closeValidatorFactory() {
        VALIDATOR_FACTORY.close();
    }

    @Test
    void readinessAndFatigueScoresMustBeBetweenOneAndFive() {
        TrainingRequest request = new TrainingRequest();
        request.setDate(LocalDate.of(2026, 12, 20));
        request.setSets(List.of());
        request.setReadinessScore(0);
        request.setFatigueScore(6);

        Set<String> invalidProperties = VALIDATOR.validate(request).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(java.util.stream.Collectors.toSet());

        assertEquals(Set.of("readinessScore", "fatigueScore"), invalidProperties);
    }

    @Test
    void nullReadinessAndFatigueScoresAreAllowed() {
        TrainingRequest request = new TrainingRequest();
        request.setDate(LocalDate.of(2026, 12, 20));
        request.setSets(List.of());

        assertEquals(0, VALIDATOR.validate(request).size());
    }
}
