package com.ludwind.training_api.analytics.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.ludwind.training_api.routine.entity.Routine;
import com.ludwind.training_api.routine.entity.SetTechnique;
import com.ludwind.training_api.routine.repository.RoutineRepository;
import com.ludwind.training_api.training.entity.Training;
import com.ludwind.training_api.training.entity.TrainingSet;
import com.ludwind.training_api.training.repository.TrainingRepository;

class TrainingAnalyticsServiceTests {
    @Test
    void reportsAdherenceAndPlateauFromComparableSessions() {
        TrainingRepository trainingRepository = mock(TrainingRepository.class);
        RoutineRepository routineRepository = mock(RoutineRepository.class);
        TrainingAnalyticsService service = new TrainingAnalyticsService(
                trainingRepository, routineRepository);

        LocalDate today = LocalDate.now();
        Routine routine = new Routine();
        routine.setId(7L);
        routine.setDays(Set.of(today.getDayOfWeek()));
        when(routineRepository.findAllByOwnerId(42L)).thenReturn(List.of(routine));

        List<Training> sessions = new ArrayList<>();
        for (int weeksAgo = 0; weeksAgo < 3; weeksAgo++) {
            LocalDate date = today.minusWeeks(weeksAgo);
            Training training = new Training();
            training.setId((long) weeksAgo + 1);
            training.setOwnerId(42L);
            training.setRoutineId(7L);
            training.setDate(date);
            training.setReadinessScore(4);
            training.setFatigueScore(2);
            training.setSets(new ArrayList<>());

            TrainingSet set = new TrainingSet();
            set.setTraining(training);
            set.setWgerExerciseId(99L);
            set.setName("Bench press");
            set.setSetNumber(1);
            set.setLoadKg(60);
            set.setReps(10);
            set.setTechnique(SetTechnique.STRAIGHT_SETS);
            training.getSets().add(set);
            sessions.add(training);
        }
        when(trainingRepository.findAllByOwnerId(42L)).thenReturn(sessions);

        var response = service.overview(42L, 28);

        assertEquals(3, response.completedSessions());
        assertEquals(4, response.scheduledSessions());
        assertEquals(75.0, response.adherencePercent());
        assertEquals(1, response.exerciseTrends().size());
        assertTrue(response.exerciseTrends().getFirst().plateau());
    }

    @Test
    void ignoresExerciseTechniquesThatCannotBeComparedForE1rm() {
        TrainingRepository trainingRepository = mock(TrainingRepository.class);
        RoutineRepository routineRepository = mock(RoutineRepository.class);
        TrainingAnalyticsService service = new TrainingAnalyticsService(
                trainingRepository, routineRepository);

        LocalDate today = LocalDate.now();
        Training training = new Training();
        training.setId(1L);
        training.setOwnerId(42L);
        training.setDate(today);
        training.setSets(new ArrayList<>());
        TrainingSet set = new TrainingSet();
        set.setTraining(training);
        set.setWgerExerciseId(99L);
        set.setName("Drop set");
        set.setLoadKg(50);
        set.setReps(12);
        set.setTechnique(SetTechnique.DROP_SET);
        training.getSets().add(set);
        when(trainingRepository.findAllByOwnerId(42L)).thenReturn(List.of(training));
        when(routineRepository.findAllByOwnerId(42L)).thenReturn(List.of());

        var response = service.overview(42L, 28);

        assertTrue(response.exerciseTrends().isEmpty());
    }

    @Test
    void supportsCustomTrendWindowAndSegmentsByRoutineAndTechnique() {
        TrainingRepository trainingRepository = mock(TrainingRepository.class);
        RoutineRepository routineRepository = mock(RoutineRepository.class);
        TrainingAnalyticsService service = new TrainingAnalyticsService(
                trainingRepository, routineRepository);

        LocalDate today = LocalDate.now();
        Routine routine = new Routine();
        routine.setId(7L);
        routine.setName("Push");
        routine.setDays(Set.of(today.getDayOfWeek()));
        when(routineRepository.findAllByOwnerId(42L)).thenReturn(List.of(routine));

        Training first = new Training();
        first.setId(1L);
        first.setOwnerId(42L);
        first.setRoutineId(7L);
        first.setDate(today.minusDays(10));
        first.setSets(new ArrayList<>());
        TrainingSet firstSet = new TrainingSet();
        firstSet.setTraining(first);
        firstSet.setWgerExerciseId(99L);
        firstSet.setName("Bench");
        firstSet.setSetNumber(1);
        firstSet.setLoadKg(60);
        firstSet.setReps(10);
        firstSet.setTechnique(SetTechnique.STRAIGHT_SETS);
        first.getSets().add(firstSet);

        Training latest = new Training();
        latest.setId(2L);
        latest.setOwnerId(42L);
        latest.setRoutineId(7L);
        latest.setDate(today);
        latest.setSets(new ArrayList<>());
        TrainingSet latestSet = new TrainingSet();
        latestSet.setTraining(latest);
        latestSet.setWgerExerciseId(99L);
        latestSet.setName("Bench");
        latestSet.setSetNumber(1);
        latestSet.setLoadKg(70);
        latestSet.setReps(8);
        latestSet.setTechnique(SetTechnique.STRAIGHT_SETS);
        latest.getSets().add(latestSet);

        when(trainingRepository.findAllByOwnerId(42L)).thenReturn(List.of(first, latest));

        var response = service.overview(42L, 28, 30, 3);

        assertEquals(30, response.trendDays());
        assertEquals(3, response.comparableSessionLimit());
        assertEquals(1, response.segments().size());
        assertEquals(7L, response.segments().getFirst().routineId());
        assertEquals(SetTechnique.STRAIGHT_SETS, response.segments().getFirst().technique());
        assertEquals(2, response.segments().getFirst().sessionCount());
    }
}
