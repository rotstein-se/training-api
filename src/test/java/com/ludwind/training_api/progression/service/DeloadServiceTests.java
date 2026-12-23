package com.ludwind.training_api.progression.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.ludwind.training_api.progression.dto.DeloadRecommendationResponse;
import com.ludwind.training_api.routine.repository.RoutineRepository;
import com.ludwind.training_api.training.entity.Training;
import com.ludwind.training_api.training.entity.TrainingSet;
import com.ludwind.training_api.training.repository.TrainingRepository;

class DeloadServiceTests {
    private static final Long ROUTINE_ID = 5L;

    private TrainingRepository trainingRepository;
    private RoutineRepository routineRepository;
    private DeloadService deloadService;

    @BeforeEach
    void setUp() {
        trainingRepository = mock(TrainingRepository.class);
        routineRepository = mock(RoutineRepository.class);
        deloadService = new DeloadService(trainingRepository, routineRepository);
        when(routineRepository.existsById(ROUTINE_ID)).thenReturn(true);
    }

    @Test
    void recommendsDeloadWhenFatigueAndPerformanceDeclinePersist() {
        when(trainingRepository.findTop3ByRoutineIdAndDeloadFalseOrderByDateDescIdDesc(ROUTINE_ID))
                .thenReturn(List.of(
                        session(30L, 3, 5, 70.0),
                        session(20L, 2, 4, 75.0),
                        session(10L, 4, 2, 75.0)));

        DeloadRecommendationResponse response = deloadService.getRecommendation(ROUTINE_ID);

        assertTrue(response.recommended());
        assertEquals(3, response.sessionsAnalyzed());
        assertEquals(7, response.suggestedDurationDays());
        assertEquals(40, response.volumeReductionPercent());
        assertEquals(4, response.targetRir());
        assertTrue(response.reason().contains("declined"));
    }

    @Test
    void doesNotRecommendDeloadWithInsufficientSessions() {
        when(trainingRepository.findTop3ByRoutineIdAndDeloadFalseOrderByDateDescIdDesc(ROUTINE_ID))
                .thenReturn(List.of(session(30L, 1, 1, 70.0), session(20L, 1, 1, 75.0)));

        DeloadRecommendationResponse response = deloadService.getRecommendation(ROUTINE_ID);

        assertFalse(response.recommended());
        assertEquals(2, response.sessionsAnalyzed());
        assertTrue(response.reason().contains("three logged sessions"));
    }

    @Test
    void doesNotRecommendDeloadWithoutPersistentFatigueSignals() {
        when(trainingRepository.findTop3ByRoutineIdAndDeloadFalseOrderByDateDescIdDesc(ROUTINE_ID))
                .thenReturn(List.of(
                        session(30L, 4, 1, 70.0),
                        session(20L, 4, 2, 75.0),
                        session(10L, 4, 2, 75.0)));

        DeloadRecommendationResponse response = deloadService.getRecommendation(ROUTINE_ID);

        assertFalse(response.recommended());
        assertTrue(response.reason().contains("do not show persistent fatigue"));
    }

    @Test
    void doesNotRecommendDeloadWhenPerformanceIsStable() {
        when(trainingRepository.findTop3ByRoutineIdAndDeloadFalseOrderByDateDescIdDesc(ROUTINE_ID))
                .thenReturn(List.of(
                        session(30L, 2, 4, 75.0),
                        session(20L, 2, 4, 75.0),
                        session(10L, 4, 2, 75.0)));

        DeloadRecommendationResponse response = deloadService.getRecommendation(ROUTINE_ID);

        assertFalse(response.recommended());
        assertTrue(response.reason().contains("not declined enough"));
    }

    @Test
    void returnsNotFoundForUnknownRoutine() {
        when(routineRepository.existsById(ROUTINE_ID)).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> deloadService.getRecommendation(ROUTINE_ID));

        assertEquals(404, exception.getStatusCode().value());
    }

    private static Training session(Long id, int readiness, int fatigue, double loadKg) {
        Training training = new Training();
        training.setId(id);
        training.setRoutineId(ROUTINE_ID);
        training.setDate(LocalDate.of(2026, 12, 1).plusDays(id));
        training.setReadinessScore(readiness);
        training.setFatigueScore(fatigue);
        training.setSets(List.of(
                set(101L, loadKg, 10, training),
                set(202L, loadKg, 10, training)));
        return training;
    }

    private static TrainingSet set(Long exerciseId, double loadKg, int reps, Training training) {
        TrainingSet set = new TrainingSet();
        set.setWgerExerciseId(exerciseId);
        set.setLoadKg(loadKg);
        set.setReps(reps);
        set.setTraining(training);
        return set;
    }
}
