package com.ludwind.training_api.routine.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.ludwind.training_api.routine.dto.RoutineExerciseRequest;
import com.ludwind.training_api.routine.dto.RoutineRequest;
import com.ludwind.training_api.routine.dto.SetPrescriptionSegmentRequest;
import com.ludwind.training_api.routine.entity.SetTechnique;
import com.ludwind.training_api.routine.mapper.RoutineMapper;
import com.ludwind.training_api.routine.repository.RoutineRepository;

class RoutinePrescriptionTests {
    @Test
    void acceptsValidPrescriptionShapesForEveryCatalogTechnique() {
        RoutineRepository repository = mock(RoutineRepository.class);
        when(repository.save(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> invocation.getArgument(0));
        RoutineService service = new RoutineService(repository, new RoutineMapper());

        for (SetTechnique technique : SetTechnique.values()) {
            List<RoutineExerciseRequest> exercises = validCatalogPrescription(technique);
            assertDoesNotThrow(
                    () -> service.createRoutine(request(exercises), 12L),
                    () -> "Unexpected rejection for " + technique);
        }
    }

    @Test
    void rejectsNonDescendingPyramidPrescription() {
        RoutineRepository repository = mock(RoutineRepository.class);
        RoutineService service = new RoutineService(repository, new RoutineMapper());
        RoutineExerciseRequest exercise = exercise(SetTechnique.PYRAMID_ASCENDING, 3);
        exercise.setSegments(List.of(
                segment(1, 1, 10, 70.0, 90),
                segment(2, 1, 12, 80.0, 90),
                segment(3, 1, 8, 90.0, 90)));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createRoutine(request(exercise), 12L));

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(repository);
    }

    @Test
    void rejectsDropSetOutsideTheCatalogLoadReductionRange() {
        RoutineRepository repository = mock(RoutineRepository.class);
        RoutineService service = new RoutineService(repository, new RoutineMapper());
        RoutineExerciseRequest exercise = exercise(SetTechnique.DROP_SET, 3);
        exercise.setSegments(List.of(
                segment(1, 1, 10, 100.0, 0),
                segment(2, 1, 5, 90.0, 0)));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createRoutine(request(exercise), 12L));

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(repository);
    }

    @Test
    void rejectsMalformedTechniqueParameters() {
        RoutineRepository repository = mock(RoutineRepository.class);
        RoutineService service = new RoutineService(repository, new RoutineMapper());
        RoutineExerciseRequest exercise = exercise(SetTechnique.TEMPO, 3);
        exercise.setTechniqueParams("{not-json}");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createRoutine(request(exercise), 12L));

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(repository);
    }

    @Test
    void rejectsBloodFlowRestrictionLoadOutsideItsPrescriptionRange() {
        RoutineRepository repository = mock(RoutineRepository.class);
        RoutineService service = new RoutineService(repository, new RoutineMapper());
        RoutineExerciseRequest exercise = exercise(SetTechnique.BLOOD_FLOW_RESTRICTION, 3);
        exercise.setTechniqueParams("{\"loadPercent\":50}");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createRoutine(request(exercise), 12L));

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(repository);
    }

    @Test
    void requiresTwoOrderedMembersForAntagonistSuperset() {
        RoutineRepository repository = mock(RoutineRepository.class);
        RoutineMapper mapper = mock(RoutineMapper.class);
        RoutineService service = new RoutineService(repository, mapper);

        RoutineExerciseRequest exercise = exercise(SetTechnique.SUPERSET_ANTAGONIST, 3);
        exercise.setGroupId("pair-a");
        exercise.setGroupOrder(1);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createRoutine(request(exercise), 12L));

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(repository, mapper);
    }

    @Test
    void rejectsDuplicateExerciseOrderWithinPairingGroup() {
        RoutineRepository repository = mock(RoutineRepository.class);
        RoutineMapper mapper = mock(RoutineMapper.class);
        RoutineService service = new RoutineService(repository, mapper);

        RoutineExerciseRequest first = exercise(SetTechnique.SUPERSET_SAME_MUSCLE, 3);
        first.setGroupId("pair-a");
        first.setGroupOrder(1);
        RoutineExerciseRequest second = exercise(SetTechnique.SUPERSET_SAME_MUSCLE, 3);
        second.setGroupId("pair-a");
        second.setGroupOrder(1);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createRoutine(request(first, second), 12L));

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(repository, mapper);
    }

    @Test
    void mapsPrescriptionSegmentsToRoutineEntityAndResponse() {
        RoutineExerciseRequest exercise = exercise(SetTechnique.PYRAMID_ASCENDING, 3);
        exercise.setSegments(List.of(
                segment(1, 1, 12),
                segment(2, 1, 10),
                segment(3, 1, 8)));
        RoutineMapper mapper = new RoutineMapper();

        var entity = mapper.toEntity(request(exercise));
        var mappedExercise = entity.getExercises().getFirst();
        var response = mapper.toResponse(entity);

        assertEquals(3, mappedExercise.getSegments().size());
        assertEquals(mappedExercise, mappedExercise.getSegments().getFirst().getRoutineExercise());
        assertNotNull(response.getExercises().getFirst().getSegments());
        assertEquals(3, response.getExercises().getFirst().getSegments().size());
    }

    @Test
    void requiresSegmentsForPyramidTechnique() {
        RoutineRepository repository = mock(RoutineRepository.class);
        RoutineMapper mapper = mock(RoutineMapper.class);
        RoutineService service = new RoutineService(repository, mapper);

        RoutineExerciseRequest exercise = exercise(SetTechnique.PYRAMID_ASCENDING, 3);
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createRoutine(request(exercise), 12L));

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(repository, mapper);
    }

    @Test
    void requiresPyramidSegmentsToCoverThePrescribedWorkingSets() {
        RoutineRepository repository = mock(RoutineRepository.class);
        RoutineMapper mapper = mock(RoutineMapper.class);
        RoutineService service = new RoutineService(repository, mapper);

        RoutineExerciseRequest exercise = exercise(SetTechnique.PYRAMID_ASCENDING, 3);
        exercise.setSegments(List.of(
                segment(1, 1, 12),
                segment(2, 1, 10)));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createRoutine(request(exercise), 12L));

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(repository, mapper);
    }

    private RoutineExerciseRequest exercise(SetTechnique technique, int sets) {
        RoutineExerciseRequest request = new RoutineExerciseRequest(
                100L, "Bench press", sets, 10, 90, "Chest", 2);
        request.setTechnique(technique);
        return request;
    }

    private SetPrescriptionSegmentRequest segment(int order, int sets, int reps) {
        return new SetPrescriptionSegmentRequest(order, sets, reps, 70.0, 2, 90);
    }

    private SetPrescriptionSegmentRequest segment(
            int order, int sets, int reps, Double loadPercent, int restSeconds) {
        return new SetPrescriptionSegmentRequest(
                order, sets, reps, loadPercent, 2, restSeconds);
    }

    private List<RoutineExerciseRequest> validCatalogPrescription(SetTechnique technique) {
        RoutineExerciseRequest exercise = exercise(technique, 3);
        switch (technique) {
            case PYRAMID_ASCENDING -> exercise.setSegments(List.of(
                    segment(1, 1, 12, 70.0, 90),
                    segment(2, 1, 10, 80.0, 90),
                    segment(3, 1, 8, 90.0, 90)));
            case PYRAMID_DESCENDING -> exercise.setSegments(List.of(
                    segment(1, 1, 8, 90.0, 90),
                    segment(2, 1, 10, 80.0, 90),
                    segment(3, 1, 12, 70.0, 90)));
            case REVERSE_PYRAMID -> exercise.setSegments(List.of(
                    segment(1, 1, 10, 100.0, 90),
                    segment(2, 1, 12, 90.0, 90),
                    segment(3, 1, 14, 80.0, 90)));
            case DROP_SET -> {
                exercise.setTechniqueParams("{\"drops\":1,\"dropPercent\":20}");
                exercise.setSegments(List.of(
                        segment(1, 1, 10, 100.0, 0),
                        segment(2, 1, 6, 80.0, 0)));
            }
            case MECHANICAL_DROP_SET -> {
                exercise.setTechniqueParams(
                        "{\"variationNames\":[\"standard\",\"easier\"]}");
                exercise.setSegments(List.of(
                        segment(1, 1, 10, 100.0, 0),
                        segment(2, 1, 8, 100.0, 0)));
            }
            case REST_PAUSE -> {
                exercise.setTechniqueParams("{\"pauseSeconds\":15,\"miniSets\":2}");
                exercise.setSegments(List.of(
                        segment(1, 1, 10, 100.0, 90),
                        segment(2, 1, 4, 100.0, 15),
                        segment(3, 1, 4, 100.0, 15)));
            }
            case MYO_REPS -> {
                exercise.setTechniqueParams("{\"activationReps\":15,\"miniSetReps\":5}");
                exercise.setSegments(List.of(
                        segment(1, 1, 15, 100.0, 90),
                        segment(2, 1, 5, 100.0, 10),
                        segment(3, 1, 5, 100.0, 10)));
            }
            case CLUSTER_SET -> {
                exercise.setTechniqueParams("{\"intraClusterRestSeconds\":20}");
                exercise.setSegments(List.of(
                        segment(1, 1, 3, 100.0, 20),
                        segment(2, 1, 3, 100.0, 20),
                        segment(3, 1, 4, 100.0, 90)));
            }
            case WIDOWMAKER -> {
                exercise.setSets(1);
                exercise.setReps(20);
                exercise.setTechniqueParams(
                        "{\"targetReps\":20,\"breathingPauses\":2}");
                exercise.setSegments(List.of(segment(1, 1, 20, null, 90)));
            }
            case FST_7 -> {
                exercise.setSets(7);
                exercise.setTechniqueParams("{\"restSeconds\":30}");
                exercise.setSegments(List.of(segment(1, 7, 10, null, 30)));
            }
            case GERMAN_VOLUME -> {
                exercise.setSets(10);
                exercise.setReps(10);
                exercise.setTechniqueParams("{\"restSeconds\":90}");
                exercise.setSegments(List.of(segment(1, 10, 10, null, 90)));
            }
            case SUPERSET_ANTAGONIST, SUPERSET_SAME_MUSCLE,
                    PRE_EXHAUSTION, POST_EXHAUSTION -> {
                return grouped(technique, 2);
            }
            case TRI_SET -> {
                return grouped(technique, 3);
            }
            case GIANT_SET -> {
                return grouped(technique, 4);
            }
            case CIRCUIT -> {
                return grouped(technique, 2);
            }
            case STRAIGHT_SETS, LENGTHENED_PARTIALS, ONE_AND_HALF_REPS,
                    TEMPO, NEGATIVES, FORCED_REPS, CHEAT_REPS, PAUSED_REPS,
                    EMOM, AMRAP, BLOOD_FLOW_RESTRICTION -> {
                // These techniques are represented by their type and log metadata, not typed segments.
                switch (technique) {
                    case STRAIGHT_SETS -> {
                    }
                    case TEMPO -> exercise.setTechniqueParams(
                            "{\"eccentricSeconds\":3,\"pauseSeconds\":1,\"concentricSeconds\":2}");
                    case NEGATIVES -> exercise.setTechniqueParams(
                            "{\"eccentricSeconds\":5,\"assistedConcentric\":true}");
                    case FORCED_REPS -> exercise.setTechniqueParams(
                            "{\"assistedReps\":2,\"spotterPresent\":true}");
                    case CHEAT_REPS -> exercise.setTechniqueParams(
                            "{\"cheatReps\":2,\"controlled\":true}");
                    case PAUSED_REPS -> exercise.setTechniqueParams(
                            "{\"pauseSeconds\":2,\"pausePosition\":\"BOTTOM\"}");
                    case EMOM -> exercise.setTechniqueParams(
                            "{\"intervalSeconds\":60,\"durationMinutes\":10,\"repsPerInterval\":5}");
                    case AMRAP -> exercise.setTechniqueParams("{\"timeCapSeconds\":60}");
                    case BLOOD_FLOW_RESTRICTION -> exercise.setTechniqueParams(
                            "{\"loadPercent\":25,\"reps\":20,\"safetyReviewed\":true}");
                    case LENGTHENED_PARTIALS -> exercise.setTechniqueParams(
                            "{\"partialReps\":5,\"position\":\"STRETCHED\"}");
                    case ONE_AND_HALF_REPS -> exercise.setTechniqueParams(
                            "{\"halfRepPosition\":\"BOTTOM\"}");
                    default -> throw new IllegalStateException("Unexpected technique: " + technique);
                }
            }
        }
        return List.of(exercise);
    }

    private List<RoutineExerciseRequest> grouped(SetTechnique technique, int members) {
        java.util.ArrayList<RoutineExerciseRequest> exercises = new java.util.ArrayList<>();
        for (int index = 0; index < members; index++) {
            RoutineExerciseRequest exercise = exercise(technique, 3);
            exercise.setGroupId("catalog-group");
            exercise.setGroupOrder(index + 1);
            exercises.add(exercise);
        }
        return exercises;
    }

    private RoutineRequest request(RoutineExerciseRequest exercise) {
        return request(List.of(exercise));
    }

    private RoutineRequest request(RoutineExerciseRequest... exercises) {
        return request(List.of(exercises));
    }

    private RoutineRequest request(List<RoutineExerciseRequest> exercises) {
        return new RoutineRequest(
                "Routine", "Test routine", 3600, java.util.Set.of(java.time.DayOfWeek.MONDAY),
                exercises);
    }
}
