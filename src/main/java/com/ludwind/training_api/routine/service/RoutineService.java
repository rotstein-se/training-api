package com.ludwind.training_api.routine.service;

import java.util.List;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.ludwind.training_api.routine.dto.RoutinePatchRequest;
import com.ludwind.training_api.routine.dto.RoutineRequest;
import com.ludwind.training_api.routine.dto.RoutineResponse;
import com.ludwind.training_api.routine.entity.Routine;
import com.ludwind.training_api.routine.entity.RoutineExercise;
import com.ludwind.training_api.routine.entity.SetTechnique;
import com.ludwind.training_api.routine.dto.RoutineExerciseRequest;
import com.ludwind.training_api.routine.mapper.RoutineMapper;
import com.ludwind.training_api.routine.repository.RoutineRepository;

@Service
public class RoutineService {
    private final RoutineRepository routineRepository;
    private final RoutineMapper routineMapper;

    public RoutineService(RoutineRepository routineRepository, RoutineMapper routineMapper) {
        this.routineRepository = routineRepository;
        this.routineMapper = routineMapper;
    }

    public RoutineResponse createRoutine(RoutineRequest request) {
        validatePrescriptions(request.getExercises());
        Routine routine = routineMapper.toEntity(request);
        Routine savedRoutine = routineRepository.save(routine);
        return routineMapper.toResponse(savedRoutine);
    }

    public RoutineResponse createRoutine(RoutineRequest request, Long ownerId) {
        validatePrescriptions(request.getExercises());
        Routine routine = routineMapper.toEntity(request);
        routine.setOwnerId(ownerId);
        return routineMapper.toResponse(routineRepository.save(routine));
    }

    public List<RoutineResponse> getAllRoutines() {
        return routineRepository.findAll()
                .stream()
                .map(routineMapper::toResponse)
                .toList();
    }

    public List<RoutineResponse> getAllRoutines(Long ownerId) {
        return routineRepository.findAllByOwnerId(ownerId).stream()
                .map(routineMapper::toResponse)
                .toList();
    }

    public RoutineResponse getRoutine(Long id) {
        Routine routine = routineRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Routine not found: " + id));
        return routineMapper.toResponse(routine);
    }

    public RoutineResponse getRoutine(Long id, Long ownerId) {
        Routine routine = routineRepository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Routine not found: " + id));
        return routineMapper.toResponse(routine);
    }

    public void deleteRoutine(Long id) {
        if (!routineRepository.existsById(id)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Routine not found: " + id);
        }
        routineRepository.deleteById(id);
    }

    public void deleteRoutine(Long id, Long ownerId) {
        if (!routineRepository.existsByIdAndOwnerId(id, ownerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Routine not found: " + id);
        }
        routineRepository.deleteById(id);
    }

    public RoutineResponse patchRoutine(Long id, RoutinePatchRequest request) {
        Routine routine = routineRepository.findById(id).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Routine not found: " + id));
        if (request.getExercises() != null) {
            validatePrescriptions(request.getExercises());
        }

        if (request.getName() != null)
            routine.setName(request.getName());
        if (request.getDescription() != null)
            routine.setDescription(request.getDescription());
        if (request.getEstimatedTime() != null)
            routine.setEstimatedTime(request.getEstimatedTime());
        if (request.getDays() != null)
            routine.setDays(request.getDays());

        if (request.getExercises() != null) {
            routine.getExercises().clear();
            request.getExercises().forEach(exerciseRequest -> {
                RoutineExercise exercise = routineMapper.toEntity(exerciseRequest);
                exercise.setRoutine(routine);
                routine.getExercises().add(exercise);
            });
        }

        return routineMapper.toResponse(routineRepository.save(routine));
    }

    public RoutineResponse patchRoutine(Long id, RoutinePatchRequest request, Long ownerId) {
        Routine routine = routineRepository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Routine not found: " + id));
        if (request.getExercises() != null) {
            validatePrescriptions(request.getExercises());
        }

        if (request.getName() != null)
            routine.setName(request.getName());
        if (request.getDescription() != null)
            routine.setDescription(request.getDescription());
        if (request.getEstimatedTime() != null)
            routine.setEstimatedTime(request.getEstimatedTime());
        if (request.getDays() != null)
            routine.setDays(request.getDays());

        if (request.getExercises() != null) {
            routine.getExercises().clear();
            request.getExercises().forEach(exerciseRequest -> {
                RoutineExercise exercise = routineMapper.toEntity(exerciseRequest);
                exercise.setRoutine(routine);
                routine.getExercises().add(exercise);
            });
        }
        return routineMapper.toResponse(routineRepository.save(routine));
    }

    private void validatePrescriptions(List<RoutineExerciseRequest> exercises) {
        if (exercises == null) return;
        for (RoutineExerciseRequest exercise : exercises) {
            SetTechnique technique = exercise.getTechnique() == null
                    ? SetTechnique.STRAIGHT_SETS : exercise.getTechnique();
            List<com.ludwind.training_api.routine.dto.SetPrescriptionSegmentRequest> segments =
                    exercise.getSegments() == null ? List.of() : exercise.getSegments();
            TechniqueParameterValidator.validatePrescription(
                    technique, exercise.getTechniqueParams(), segments);
            if (!segments.isEmpty()) {
                List<Integer> orders = segments.stream()
                        .map(com.ludwind.training_api.routine.dto.SetPrescriptionSegmentRequest::getSegmentOrder)
                        .sorted()
                        .toList();
                for (int index = 0; index < orders.size(); index++) {
                    if (orders.get(index) != index + 1) {
                        throw new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "Segment orders must be unique and sequential from 1");
                    }
                }
            }

            int totalSegmentSets = segments.stream()
                    .mapToInt(com.ludwind.training_api.routine.dto.SetPrescriptionSegmentRequest::getSetCount)
                    .sum();
            validateTechniqueSegments(technique, exercise, segments, totalSegmentSets);
            if (segments.isEmpty()) continue;

            if (switch (technique) {
                case PYRAMID_ASCENDING, PYRAMID_DESCENDING, REVERSE_PYRAMID -> true;
                default -> false;
            } && totalSegmentSets != exercise.getSets()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Pyramid segment set counts must equal the exercise set count");
            }
            if (technique == SetTechnique.DROP_SET && segments.size() < 2) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "DROP_SET requires at least two segments");
            }
            if ((technique == SetTechnique.REST_PAUSE
                    || technique == SetTechnique.MYO_REPS
                    || technique == SetTechnique.CLUSTER_SET)
                    && segments.size() < 2) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, technique + " requires at least two segments");
            }
            if (technique == SetTechnique.FST_7
                    && (segments.size() != 1
                            || totalSegmentSets != 7
                            || segments.getFirst().getReps() < 8
                            || segments.getFirst().getReps() > 12)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "FST_7 requires one segment of 7 sets at 8-12 reps");
            }
            if (technique == SetTechnique.GERMAN_VOLUME
                    && (segments.size() != 1
                            || totalSegmentSets != 10
                            || segments.getFirst().getReps() != 10)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "GERMAN_VOLUME requires one segment of 10x10");
            }
            if (technique == SetTechnique.WIDOWMAKER
                    && (segments.size() != 1
                            || totalSegmentSets != 1
                            || segments.getFirst().getReps() != 20)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "WIDOWMAKER requires one 20-rep segment");
            }
        }
        validateExerciseGroups(exercises);
    }

    private void validateTechniqueSegments(
            SetTechnique technique,
            RoutineExerciseRequest exercise,
            List<com.ludwind.training_api.routine.dto.SetPrescriptionSegmentRequest> segments,
            int totalSegmentSets) {
        boolean requiresSegments = switch (technique) {
            case PYRAMID_ASCENDING, PYRAMID_DESCENDING, REVERSE_PYRAMID,
                    DROP_SET, MECHANICAL_DROP_SET, REST_PAUSE, MYO_REPS, CLUSTER_SET,
                    WIDOWMAKER, FST_7, GERMAN_VOLUME -> true;
            case STRAIGHT_SETS, SUPERSET_ANTAGONIST, SUPERSET_SAME_MUSCLE,
                    TRI_SET, GIANT_SET, PRE_EXHAUSTION, POST_EXHAUSTION,
                    CIRCUIT, LENGTHENED_PARTIALS, ONE_AND_HALF_REPS, TEMPO,
                    NEGATIVES, FORCED_REPS, CHEAT_REPS, PAUSED_REPS,
                    EMOM, AMRAP, BLOOD_FLOW_RESTRICTION -> false;
        };
        if (segments.isEmpty()) {
            if (requiresSegments) {
                throw invalidTechnique(technique,
                        "requires explicit set prescription segments");
            }
            return;
        }
        if (!requiresSegments) {
            throw invalidTechnique(technique,
                    "does not accept set prescription segments");
        }

        switch (technique) {
            case PYRAMID_ASCENDING, PYRAMID_DESCENDING, REVERSE_PYRAMID -> {
                if (segments.size() < 2) {
                    throw invalidTechnique(technique, "requires at least two segments");
                }
                for (int index = 1; index < segments.size(); index++) {
                    var previous = segments.get(index - 1);
                    var current = segments.get(index);
                    boolean repsProgress = switch (technique) {
                        case PYRAMID_ASCENDING -> current.getReps() < previous.getReps();
                        case PYRAMID_DESCENDING, REVERSE_PYRAMID ->
                                current.getReps() > previous.getReps();
                        default -> true;
                    };
                    boolean loadProgress = loadProgresses(technique,
                            previous.getLoadPercent(), current.getLoadPercent());
                    if (!repsProgress || !loadProgress) {
                        throw invalidTechnique(technique,
                                "segment reps/load must follow the prescribed pyramid direction");
                    }
                }
            }
            case DROP_SET -> {
                if (segments.size() < 2 || segments.size() > 4
                        || segments.stream().anyMatch(segment ->
                                segment.getSetCount() != 1 || segment.getLoadPercent() == null)) {
                    throw invalidTechnique(technique,
                            "requires 2-4 single-set segments with load percentages (top set plus 1-3 drops)");
                }
                for (int index = 1; index < segments.size(); index++) {
                    Double previous = segments.get(index - 1).getLoadPercent();
                    Double current = segments.get(index).getLoadPercent();
                    if (previous != null && current != null
                            && (current > previous * 0.8 || current < previous * 0.7)) {
                        throw invalidTechnique(technique,
                                "each drop must reduce load by 20-30 percent");
                    }
                }
            }
            case MECHANICAL_DROP_SET -> {
                if (segments.size() < 2 || segments.stream()
                        .anyMatch(segment -> segment.getSetCount() != 1)) {
                    throw invalidTechnique(technique,
                            "requires at least two single-set variation segments");
                }
            }
            case REST_PAUSE -> {
                if (segments.size() < 2 || segments.stream()
                        .anyMatch(segment -> segment.getSetCount() != 1)) {
                    throw invalidTechnique(technique,
                            "requires at least two single-set segments");
                }
                if (segments.stream().skip(1)
                        .anyMatch(segment -> segment.getRestSeconds() < 10
                                || segment.getRestSeconds() > 20)) {
                    throw invalidTechnique(technique,
                            "mini-set pauses must be between 10 and 20 seconds");
                }
            }
            case MYO_REPS -> {
                if (segments.size() < 2
                        || segments.getFirst().getReps() < 12
                        || segments.getFirst().getReps() > 20
                        || segments.stream().skip(1).anyMatch(segment ->
                                segment.getSetCount() != 1
                                        || segment.getReps() < 3
                                        || segment.getReps() > 5
                                        || segment.getRestSeconds() < 5
                                        || segment.getRestSeconds() > 15)) {
                    throw invalidTechnique(technique,
                            "requires a 12-20 rep activation set and 3-5 rep mini-sets with 5-15 second pauses");
                }
            }
            case CLUSTER_SET -> {
                if (segments.size() < 2 || totalSegmentSets != exercise.getSets()
                        || segments.stream().limit(segments.size() - 1L)
                                .anyMatch(segment -> segment.getRestSeconds() < 15
                                        || segment.getRestSeconds() > 30)) {
                    throw invalidTechnique(technique,
                            "requires at least two clusters covering the prescribed sets, with 15-30 second intra-cluster rests");
                }
            }
            case STRAIGHT_SETS, SUPERSET_ANTAGONIST, SUPERSET_SAME_MUSCLE,
                    TRI_SET, GIANT_SET, PRE_EXHAUSTION, POST_EXHAUSTION,
                    CIRCUIT, LENGTHENED_PARTIALS, ONE_AND_HALF_REPS, TEMPO,
                    NEGATIVES, FORCED_REPS, CHEAT_REPS, PAUSED_REPS,
                    EMOM, AMRAP, BLOOD_FLOW_RESTRICTION ->
                    throw invalidTechnique(technique,
                            "does not accept set prescription segments");
            case WIDOWMAKER, FST_7, GERMAN_VOLUME -> {
                // Their fixed segment shapes are checked above.
            }
        }
    }

    private boolean loadProgresses(SetTechnique technique, Double previous, Double current) {
        if (previous == null || current == null) return true;
        return switch (technique) {
            case PYRAMID_ASCENDING -> current > previous;
            case PYRAMID_DESCENDING, REVERSE_PYRAMID -> current < previous;
            default -> true;
        };
    }

    private ResponseStatusException invalidTechnique(SetTechnique technique, String detail) {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST, technique + " " + detail);
    }

    private void validateExerciseGroups(List<RoutineExerciseRequest> exercises) {
        Map<String, List<RoutineExerciseRequest>> grouped = new HashMap<>();
        for (RoutineExerciseRequest exercise : exercises) {
            SetTechnique technique = exercise.getTechnique() == null
                    ? SetTechnique.STRAIGHT_SETS : exercise.getTechnique();
            boolean pairedTechnique = isPairedTechnique(technique);
            boolean hasGroupId = exercise.getGroupId() != null && !exercise.getGroupId().isBlank();
            boolean hasGroupOrder = exercise.getGroupOrder() != null;

            if (hasGroupId != hasGroupOrder) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "groupId and groupOrder must be supplied together");
            }
            if (pairedTechnique && !hasGroupId) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        technique + " requires groupId and groupOrder on every member");
            }
            if (hasGroupId && !pairedTechnique) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "groupId is only valid for a paired exercise technique");
            }
            if (hasGroupId) {
                grouped.computeIfAbsent(exercise.getGroupId(), ignored -> new ArrayList<>())
                        .add(exercise);
            }
        }

        for (Map.Entry<String, List<RoutineExerciseRequest>> entry : grouped.entrySet()) {
            List<RoutineExerciseRequest> members = entry.getValue();
            SetTechnique technique = normalizeTechnique(members.getFirst().getTechnique());
            if (members.stream().anyMatch(member ->
                    normalizeTechnique(member.getTechnique()) != technique)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "All members of group " + entry.getKey() + " must use the same technique");
            }

            List<Integer> orders = members.stream()
                    .map(RoutineExerciseRequest::getGroupOrder)
                    .sorted()
                    .toList();
            for (int index = 0; index < orders.size(); index++) {
                if (orders.get(index) != index + 1) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "groupOrder values must be unique and sequential from 1");
                }
            }

            int memberCount = members.size();
            boolean validSize = switch (technique) {
                case SUPERSET_ANTAGONIST, SUPERSET_SAME_MUSCLE,
                        PRE_EXHAUSTION, POST_EXHAUSTION -> memberCount == 2;
                case TRI_SET -> memberCount == 3;
                case GIANT_SET -> memberCount >= 4 && memberCount <= 6;
                case CIRCUIT -> memberCount >= 2 && memberCount <= 6;
                default -> false;
            };
            if (!validSize) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid member count for " + technique + ": " + memberCount);
            }
        }
    }

    private boolean isPairedTechnique(SetTechnique technique) {
        return switch (technique) {
            case SUPERSET_ANTAGONIST, SUPERSET_SAME_MUSCLE, TRI_SET,
                    GIANT_SET, PRE_EXHAUSTION, POST_EXHAUSTION, CIRCUIT -> true;
            default -> false;
        };
    }

    private SetTechnique normalizeTechnique(SetTechnique technique) {
        return technique == null ? SetTechnique.STRAIGHT_SETS : technique;
    }
}
