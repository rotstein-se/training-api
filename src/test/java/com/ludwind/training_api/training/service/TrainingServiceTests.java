package com.ludwind.training_api.training.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.ludwind.training_api.routine.repository.RoutineRepository;
import com.ludwind.training_api.training.dto.TrainingPatchRequest;
import com.ludwind.training_api.training.dto.TrainingRequest;
import com.ludwind.training_api.training.entity.Training;
import com.ludwind.training_api.training.mapper.TrainingMapper;
import com.ludwind.training_api.training.repository.TrainingRepository;
import com.ludwind.training_api.routine.entity.Routine;
import com.ludwind.training_api.routine.entity.RoutineExercise;
import com.ludwind.training_api.routine.entity.SetPrescriptionSegment;
import com.ludwind.training_api.routine.entity.SetTechnique;
import com.ludwind.training_api.training.dto.TrainingSetRequest;
import java.util.List;

class TrainingServiceTests {
    private TrainingRepository trainingRepository;
    private TrainingMapper trainingMapper;
    private RoutineRepository routineRepository;
    private TrainingService trainingService;

    @BeforeEach
    void setUp() {
        trainingRepository = mock(TrainingRepository.class);
        trainingMapper = mock(TrainingMapper.class);
        routineRepository = mock(RoutineRepository.class);
        trainingService = new TrainingService(trainingRepository, trainingMapper, routineRepository);
    }

    @Test
    void rejectsCreationWithUnknownRoutine() {
        when(routineRepository.existsById(99L)).thenReturn(false);
        TrainingRequest request = new TrainingRequest();
        request.setRoutineId(99L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> trainingService.createTraining(request));

        assertEquals(404, exception.getStatusCode().value());
        verifyNoInteractions(trainingMapper, trainingRepository);
    }

    @Test
    void rejectsPatchWithUnknownRoutine() {
        when(trainingRepository.findById(1L)).thenReturn(Optional.of(new Training()));
        when(routineRepository.existsById(99L)).thenReturn(false);
        TrainingPatchRequest request = new TrainingPatchRequest();
        request.setRoutineId(99L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> trainingService.patchTraining(1L, request));

        assertEquals(404, exception.getStatusCode().value());
        verifyNoInteractions(trainingMapper);
    }

    @Test
    void requiresMatchingSegmentOrderWhenLoggingSegmentedRoutineExercise() {
        RoutineExercise exercise = new RoutineExercise();
        exercise.setWgerExerciseId(55L);
        exercise.setTechnique(SetTechnique.DROP_SET);
        SetPrescriptionSegment segment = new SetPrescriptionSegment();
        segment.setSegmentOrder(2);
        exercise.setSegments(List.of(segment));
        Routine routine = new Routine();
        routine.setExercises(List.of(exercise));

        when(routineRepository.existsByIdAndOwnerId(9L, 3L)).thenReturn(true);
        when(routineRepository.findByIdAndOwnerId(9L, 3L)).thenReturn(Optional.of(routine));

        TrainingRequest request = new TrainingRequest();
        request.setRoutineId(9L);
        TrainingSetRequest set = new TrainingSetRequest();
        set.setWgerExerciseId(55L);
        set.setTechnique(SetTechnique.DROP_SET);
        set.setSegmentOrder(1);
        request.setSets(List.of(set));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> trainingService.createTraining(request, 3L));

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(trainingMapper, trainingRepository);
    }

    @Test
    void requiresRoutineGroupOrderWhenLoggingPairedExercise() {
        RoutineExercise exercise = new RoutineExercise();
        exercise.setWgerExerciseId(55L);
        exercise.setTechnique(SetTechnique.SUPERSET_SAME_MUSCLE);
        exercise.setGroupId("pair-a");
        exercise.setGroupOrder(2);
        Routine routine = new Routine();
        routine.setExercises(List.of(exercise));
        when(routineRepository.existsByIdAndOwnerId(9L, 3L)).thenReturn(true);
        when(routineRepository.findByIdAndOwnerId(9L, 3L)).thenReturn(Optional.of(routine));

        TrainingRequest request = new TrainingRequest();
        request.setRoutineId(9L);
        TrainingSetRequest set = new TrainingSetRequest();
        set.setWgerExerciseId(55L);
        set.setTechnique(SetTechnique.SUPERSET_SAME_MUSCLE);
        request.setSets(List.of(set));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> trainingService.createTraining(request, 3L));

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(trainingMapper, trainingRepository);
    }

    @Test
    void rejectsPerformedTechniqueParametersThatDifferFromRoutine() {
        RoutineExercise exercise = new RoutineExercise();
        exercise.setWgerExerciseId(55L);
        exercise.setTechnique(SetTechnique.TEMPO);
        exercise.setTechniqueParams(
                "{\"eccentricSeconds\":3,\"pauseSeconds\":1,\"concentricSeconds\":2}");
        Routine routine = new Routine();
        routine.setExercises(List.of(exercise));
        when(routineRepository.existsByIdAndOwnerId(9L, 3L)).thenReturn(true);
        when(routineRepository.findByIdAndOwnerId(9L, 3L)).thenReturn(Optional.of(routine));

        TrainingRequest request = new TrainingRequest();
        request.setRoutineId(9L);
        TrainingSetRequest set = new TrainingSetRequest();
        set.setWgerExerciseId(55L);
        set.setTechnique(SetTechnique.TEMPO);
        set.setTechniqueParams(
                "{\"eccentricSeconds\":3,\"pauseSeconds\":2,\"concentricSeconds\":2}");
        request.setSets(List.of(set));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> trainingService.createTraining(request, 3L));

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(trainingMapper, trainingRepository);
    }

    @Test
    void validatesTechniqueParametersEvenWithoutRoutineLink() {
        TrainingRequest request = new TrainingRequest();
        TrainingSetRequest set = new TrainingSetRequest();
        set.setTechnique(SetTechnique.FORCED_REPS);
        set.setTechniqueParams("{\"assistedReps\":2,\"spotterPresent\":false}");
        request.setSets(List.of(set));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> trainingService.createTraining(request));

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(trainingMapper, trainingRepository);
    }
}
