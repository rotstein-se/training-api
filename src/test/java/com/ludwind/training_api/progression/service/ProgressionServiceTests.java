package com.ludwind.training_api.progression.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.ludwind.training_api.progression.dto.EstimatedOneRepMaxResponse;
import com.ludwind.training_api.progression.dto.ProgressionSuggestionResponse;
import com.ludwind.training_api.routine.entity.Routine;
import com.ludwind.training_api.routine.entity.RoutineExercise;
import com.ludwind.training_api.routine.entity.SetTechnique;
import com.ludwind.training_api.routine.repository.RoutineRepository;
import com.ludwind.training_api.training.entity.Training;
import com.ludwind.training_api.training.entity.TrainingSet;
import com.ludwind.training_api.training.repository.TrainingSetRepository;

class ProgressionServiceTests {
    private static final Long EXERCISE_ID = 101L;
    private static final Long ROUTINE_ID = 5L;

    private TrainingSetRepository trainingSetRepository;
    private RoutineRepository routineRepository;
    private ProgressionService progressionService;

    @BeforeEach
    void setUp() {
        trainingSetRepository = mock(TrainingSetRepository.class);
        routineRepository = mock(RoutineRepository.class);
        progressionService = new ProgressionService(trainingSetRepository, routineRepository);
    }

    @Test
    void estimatesOneRepMaxUsingBestEpleySet() {
        when(trainingSetRepository.findByWgerExerciseId(EXERCISE_ID))
                .thenReturn(List.of(trainingSet(EXERCISE_ID, 100.0, 3, 1, 10L)));

        EstimatedOneRepMaxResponse response = progressionService.getEstimatedOneRepMax(EXERCISE_ID);

        assertEquals(110.0, response.estimatedOneRepMax());
        assertEquals(100.0, response.loadKg());
        assertEquals(3, response.reps());
    }

    @Test
    void returnsNotFoundWhenThereIsNoHistoryForOneRepMax() {
        when(trainingSetRepository.findByWgerExerciseId(EXERCISE_ID)).thenReturn(List.of());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> progressionService.getEstimatedOneRepMax(EXERCISE_ID));

        assertEquals(404, exception.getStatusCode().value());
    }

    @Test
    void suggestsLoadIncreaseWhenEverySetMeetsTargetReps() {
        when(trainingSetRepository.findByWgerExerciseIdOrderByTrainingDateDesc(EXERCISE_ID))
                .thenReturn(List.of(
                        trainingSet(EXERCISE_ID, 95.0, 9, 1, 20L),
                        trainingSet(EXERCISE_ID, 100.0, 10, 2, 20L),
                        trainingSet(EXERCISE_ID, 95.0, 8, 1, 10L)));
        when(routineRepository.findById(ROUTINE_ID)).thenReturn(Optional.of(routine(EXERCISE_ID, 8)));

        ProgressionSuggestionResponse response = progressionService.getSuggestion(EXERCISE_ID, ROUTINE_ID);

        assertEquals(100.0, response.lastLoadKg());
        assertEquals(102.5, response.suggestedLoadKg());
        assertEquals(8, response.targetReps());
    }

    @Test
    void repeatsLoadWhenAnySetMissesTargetReps() {
        when(trainingSetRepository.findByWgerExerciseIdOrderByTrainingDateDesc(EXERCISE_ID))
                .thenReturn(List.of(
                        trainingSet(EXERCISE_ID, 100.0, 7, 1, 20L),
                        trainingSet(EXERCISE_ID, 100.0, 10, 2, 20L)));
        when(routineRepository.findById(ROUTINE_ID)).thenReturn(Optional.of(routine(EXERCISE_ID, 8)));

        ProgressionSuggestionResponse response = progressionService.getSuggestion(EXERCISE_ID, ROUTINE_ID);

        assertEquals(100.0, response.suggestedLoadKg());
    }

    @Test
    void returnsNotFoundWhenSuggestionHasNoExerciseHistory() {
        when(trainingSetRepository.findByWgerExerciseIdOrderByTrainingDateDesc(EXERCISE_ID))
                .thenReturn(List.of());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> progressionService.getSuggestion(EXERCISE_ID, ROUTINE_ID));

        assertEquals(404, exception.getStatusCode().value());
    }

    @Test
    void returnsNotFoundWhenSuggestionRoutineDoesNotExist() {
        when(trainingSetRepository.findByWgerExerciseIdOrderByTrainingDateDesc(EXERCISE_ID))
                .thenReturn(List.of(trainingSet(EXERCISE_ID, 100.0, 9, 1, 20L)));
        when(routineRepository.findById(ROUTINE_ID)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> progressionService.getSuggestion(EXERCISE_ID, ROUTINE_ID));

        assertEquals(404, exception.getStatusCode().value());
    }

    @Test
    void returnsNotFoundWhenExerciseIsNotInSuggestionRoutine() {
        when(trainingSetRepository.findByWgerExerciseIdOrderByTrainingDateDesc(EXERCISE_ID))
                .thenReturn(List.of(trainingSet(EXERCISE_ID, 100.0, 9, 1, 20L)));
        when(routineRepository.findById(ROUTINE_ID)).thenReturn(Optional.of(routine(999L, 8)));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> progressionService.getSuggestion(EXERCISE_ID, ROUTINE_ID));

        assertEquals(404, exception.getStatusCode().value());
    }

    @Test
    void holdsLoadWhenLoggedTechniqueDoesNotMatchPrescription() {
        TrainingSet set = trainingSet(EXERCISE_ID, 100.0, 10, 1, 20L);
        set.setTechnique(SetTechnique.DROP_SET);
        when(trainingSetRepository
                .findByWgerExerciseIdAndTrainingOwnerIdOrderByTrainingDateDesc(EXERCISE_ID, 42L))
                .thenReturn(List.of(set));
        Routine routine = routine(EXERCISE_ID, 8);
        routine.getExercises().getFirst().setTechnique(SetTechnique.STRAIGHT_SETS);
        when(routineRepository.findByIdAndOwnerId(ROUTINE_ID, 42L))
                .thenReturn(Optional.of(routine));

        ProgressionSuggestionResponse response =
                progressionService.getSuggestion(EXERCISE_ID, ROUTINE_ID, 42L);

        assertEquals(100.0, response.suggestedLoadKg());
        assertEquals(false, response.techniqueMatched());
        assertEquals("HOLD_LOAD", response.progressionMode());
    }

    @Test
    void holdsSafetySensitiveTechniqueInsteadOfIncreasingLoad() {
        TrainingSet set = trainingSet(EXERCISE_ID, 100.0, 8, 1, 20L);
        set.setTechnique(SetTechnique.FORCED_REPS);
        when(trainingSetRepository
                .findByWgerExerciseIdAndTrainingOwnerIdOrderByTrainingDateDesc(EXERCISE_ID, 42L))
                .thenReturn(List.of(set));
        Routine routine = routine(EXERCISE_ID, 8);
        routine.getExercises().getFirst().setTechnique(SetTechnique.FORCED_REPS);
        when(routineRepository.findByIdAndOwnerId(ROUTINE_ID, 42L))
                .thenReturn(Optional.of(routine));

        ProgressionSuggestionResponse response =
                progressionService.getSuggestion(EXERCISE_ID, ROUTINE_ID, 42L);

        assertEquals(100.0, response.suggestedLoadKg());
        assertEquals(SetTechnique.FORCED_REPS, response.prescribedTechnique());
        assertEquals("SAFETY_HOLD", response.progressionMode());
    }

    @Test
    void excludesAdvancedSetsFromEstimatedOneRepMax() {
        TrainingSet straight = trainingSet(EXERCISE_ID, 100.0, 5, 1, 20L);
        straight.setTechnique(SetTechnique.STRAIGHT_SETS);
        TrainingSet advanced = trainingSet(EXERCISE_ID, 200.0, 5, 2, 20L);
        advanced.setTechnique(SetTechnique.DROP_SET);
        when(trainingSetRepository.findByWgerExerciseIdAndTrainingOwnerId(EXERCISE_ID, 42L))
                .thenReturn(List.of(straight, advanced));

        EstimatedOneRepMaxResponse response =
                progressionService.getEstimatedOneRepMax(EXERCISE_ID, 42L);

        assertEquals(116.7, response.estimatedOneRepMax());
        assertEquals(100.0, response.loadKg());
    }

    private static Routine routine(Long exerciseId, int targetReps) {
        RoutineExercise exercise = new RoutineExercise();
        exercise.setWgerExerciseId(exerciseId);
        exercise.setReps(targetReps);

        Routine routine = new Routine();
        routine.setExercises(List.of(exercise));
        return routine;
    }

    private static TrainingSet trainingSet(
            Long exerciseId, double loadKg, int reps, int setNumber, Long trainingId) {
        Training training = new Training();
        training.setId(trainingId);
        training.setDate(LocalDate.of(2026, 12, 1));

        TrainingSet set = new TrainingSet();
        set.setWgerExerciseId(exerciseId);
        set.setLoadKg(loadKg);
        set.setReps(reps);
        set.setSetNumber(setNumber);
        set.setTraining(training);
        return set;
    }
}
